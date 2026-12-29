package com.awe.controller;

import com.awe.common.exception.AweException;
import com.awe.domain.entity.identity.Role;
import com.awe.domain.entity.identity.Tenant;
import com.awe.domain.entity.identity.User;
import com.awe.dto.DtoModels.*;
import com.awe.repository.*;
import com.awe.security.JwtService;
import com.awe.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final TenantRepository tenantRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final UserRoleRepository userRoleRepo;
    private final JwtService jwtService;
    private final boolean devAuthEnabled;

    public AuthController(TenantRepository tenantRepo, UserRepository userRepo, RoleRepository roleRepo,
                          UserRoleRepository userRoleRepo, JwtService jwtService,
                          @Value("${awe.dev-auth.enabled:true}") boolean devAuthEnabled) {
        this.tenantRepo = tenantRepo;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.userRoleRepo = userRoleRepo;
        this.jwtService = jwtService;
        this.devAuthEnabled = devAuthEnabled;
    }

    @PostMapping("/dev-token")
    public ResponseEntity<DevTokenResponse> devToken(@RequestBody DevTokenRequest req) {
        if (!devAuthEnabled) throw AweException.forbidden("Development token issuance is disabled.");
        if (req.tenantCode() == null || req.tenantCode().isBlank() || req.subjectRef() == null || req.subjectRef().isBlank())
            throw AweException.badRequest("tenantCode and subjectRef are required.");

        Tenant tenant = tenantRepo.findByTenantCodeIgnoreCaseAndIsActiveTrue(req.tenantCode().trim())
            .orElseThrow(() -> AweException.notFound("Active Tenant", req.tenantCode()));

        // Establish tenant RLS context for user/role lookup
        TenantContext.setTenantOnly(tenant.getId());
        try {
            User user = userRepo.findByTenantIdAndSubjectRef(tenant.getId(), req.subjectRef().trim())
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> AweException.notFound("Active User", req.subjectRef()));

            Map<Long, String> roleMap = new HashMap<>();
            roleRepo.findByTenantId(tenant.getId()).stream()
                .filter(r -> Boolean.TRUE.equals(r.getIsActive()))
                .forEach(r -> roleMap.put(r.getId(), r.getRoleCode()));
            List<String> roles = userRoleRepo.findByTenantIdAndUserId(tenant.getId(), user.getId()).stream()
                .map(ur -> roleMap.get(ur.getRoleId())).filter(Objects::nonNull).toList();

            String token = jwtService.generateToken(tenant.getId(), tenant.getTenantCode(), user.getId(),
                user.getSubjectRef(), user.getDisplayName(), user.getEmail(), roles);
            AuthUserDto authUser = new AuthUserDto(user.getId(), tenant.getId(), tenant.getTenantCode(),
                user.getSubjectRef(), user.getDisplayName(), user.getEmail(), roles);
            return ResponseEntity.ok(new DevTokenResponse(token, "Bearer", authUser));
        } finally {
            TenantContext.clear();
        }
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserDto> me() {
        Long tid = TenantContext.getTenantId();
        Long uid = TenantContext.getUserId();
        Tenant t = tenantRepo.findById(tid).orElseThrow(() -> AweException.notFound("Tenant", tid));
        User u = userRepo.findByTenantIdAndId(tid, uid).orElseThrow(() -> AweException.notFound("User", uid));
        return ResponseEntity.ok(new AuthUserDto(u.getId(), t.getId(), t.getTenantCode(),
            u.getSubjectRef(), u.getDisplayName(), u.getEmail(), TenantContext.getRoles()));
    }
}
