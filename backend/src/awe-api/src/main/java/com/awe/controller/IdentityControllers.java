package com.awe.controller;

import com.awe.dto.DtoModels.*;
import com.awe.service.IdentityService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class IdentityControllers {
    private final IdentityService identity;

    public IdentityControllers(IdentityService identity) {
        this.identity = identity;
    }

    @GetMapping("/tenants/current")
    public TenantDto getCurrentTenant() { return identity.getCurrentTenant(); }

    @PutMapping("/tenants/current")
    @PreAuthorize("hasRole('ADMIN')")
    public TenantDto updateCurrentTenant(@RequestBody UpdateTenantRequest req) { return identity.updateCurrentTenant(req); }

    @GetMapping("/users")
    public PagedResult<UserDto> listUsers(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int pageSize) {
        return identity.listUsers(page, pageSize);
    }

    @GetMapping("/users/{id}")
    public UserDto getUser(@PathVariable Long id) { return identity.getUser(id); }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> createUser(@RequestBody CreateUserRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(identity.createUser(req));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto updateUser(@PathVariable Long id, @RequestBody UpdateUserRequest req) {
        return identity.updateUser(id, req);
    }

    @GetMapping("/users/{id}/roles")
    public List<RoleDto> getUserRoles(@PathVariable Long id) { return identity.getUserRoles(id); }

    @PostMapping("/users/{id}/roles/{roleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> assignRole(@PathVariable Long id, @PathVariable Long roleId) {
        identity.assignRole(id, roleId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{id}/roles/{roleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeRole(@PathVariable Long id, @PathVariable Long roleId) {
        identity.removeRole(id, roleId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/roles")
    public PagedResult<RoleDto> listRoles(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int pageSize) {
        return identity.listRoles(page, pageSize);
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoleDto> createRole(@RequestBody CreateRoleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(identity.createRole(req));
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoleDto updateRole(@PathVariable Long id, @RequestBody UpdateRoleRequest req) {
        return identity.updateRole(id, req);
    }

    @GetMapping("/modules")
    public PagedResult<ModuleDto> listModules(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int pageSize) {
        return identity.listModules(page, pageSize);
    }

    @PostMapping("/modules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ModuleDto> createModule(@RequestBody CreateModuleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(identity.createModule(req));
    }

    @PutMapping("/modules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleDto updateModule(@PathVariable Long id, @RequestBody UpdateModuleRequest req) {
        return identity.updateModule(id, req);
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public PagedResult<AuditLogDto> listAuditLogs(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int pageSize,
        @RequestParam(required = false) String tableName
    ) {
        return identity.listAuditLogs(page, pageSize, tableName);
    }
}
