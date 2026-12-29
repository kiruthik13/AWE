package com.awe.service;

import com.awe.common.exception.AweException;
import com.awe.domain.constants.AweConstants.*;
import com.awe.domain.entity.identity.*;
import com.awe.dto.DtoModels.*;
import com.awe.repository.*;
import com.awe.security.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

@Service
public class IdentityService {
    private final TenantRepository tenantRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final UserRoleRepository userRoleRepo;
    private final CompanyModuleRepository moduleRepo;
    private final AuditLogRepository auditLogRepo;
    private final AuditService audit;

    public IdentityService(TenantRepository tenantRepo, UserRepository userRepo, RoleRepository roleRepo,
                           UserRoleRepository userRoleRepo, CompanyModuleRepository moduleRepo,
                           AuditLogRepository auditLogRepo, AuditService audit) {
        this.tenantRepo = tenantRepo;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.userRoleRepo = userRoleRepo;
        this.moduleRepo = moduleRepo;
        this.auditLogRepo = auditLogRepo;
        this.audit = audit;
    }

    private Long requireTenantId() {
        Long id = TenantContext.getTenantId();
        if (id == null) throw AweException.forbidden("Tenant context is required.");
        return id;
    }

    private Long requireUserId() {
        Long id = TenantContext.getUserId();
        if (id == null) throw AweException.forbidden("Authenticated user is required.");
        return id;
    }

    @Transactional(readOnly = true)
    public TenantDto getCurrentTenant() {
        Long tid = requireTenantId();
        Tenant t = tenantRepo.findById(tid).orElseThrow(() -> AweException.notFound("Tenant", tid));
        return new TenantDto(t.getId(), t.getTenantCode(), t.getName(), t.getTimeZone(), t.getIsActive(), t.getCreatedAt());
    }

    @Transactional
    public TenantDto updateCurrentTenant(UpdateTenantRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        Tenant t = tenantRepo.findById(tid).orElseThrow(() -> AweException.notFound("Tenant", tid));
        Map<String, Object> oldData = Map.of("name", t.getName(), "timeZone", t.getTimeZone());
        if (req.name() != null && !req.name().isBlank()) t.setName(req.name().trim());
        if (req.timeZone() != null && !req.timeZone().isBlank()) t.setTimeZone(req.timeZone().trim());
        t.setUpdatedAt(OffsetDateTime.now());
        t.setUpdatedBy(uid);
        tenantRepo.save(t);
        audit.record(tid, "tenants", t.getId(), AuditActions.UPDATE, AuditEvents.CONFIG_CHANGE,
            oldData, Map.of("name", t.getName(), "timeZone", t.getTimeZone()), uid, "Company updated");
        return new TenantDto(t.getId(), t.getTenantCode(), t.getName(), t.getTimeZone(), t.getIsActive(), t.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PagedResult<UserDto> listUsers(int page, int pageSize) {
        Long tid = requireTenantId();
        var pg = userRepo.findByTenantId(tid, PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)), Sort.by("id").ascending()));
        Map<Long, String> roleNames = new HashMap<>();
        roleRepo.findByTenantId(tid).forEach(r -> roleNames.put(r.getId(), r.getRoleCode()));
        List<UserDto> items = pg.getContent().stream().map(u -> {
            List<String> roles = userRoleRepo.findByTenantIdAndUserId(tid, u.getId()).stream()
                .map(ur -> roleNames.getOrDefault(ur.getRoleId(), "")).filter(s -> !s.isEmpty()).toList();
            return new UserDto(u.getId(), u.getTenantId(), u.getSubjectRef(), u.getDisplayName(), u.getEmail(), u.getIsActive(), u.getCreatedAt(), roles);
        }).toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    @Transactional(readOnly = true)
    public UserDto getUser(Long id) {
        Long tid = requireTenantId();
        User u = userRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("User", id));
        return toUserDto(tid, u);
    }

    @Transactional
    public UserDto createUser(CreateUserRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.subjectRef() == null || req.subjectRef().isBlank() || req.displayName() == null || req.displayName().isBlank() || req.email() == null || req.email().isBlank())
            throw AweException.badRequest("subjectRef, displayName, and email are required.");
        if (userRepo.existsByTenantIdAndSubjectRef(tid, req.subjectRef().trim()))
            throw AweException.conflict("User with subject_ref '" + req.subjectRef() + "' already exists.");
        if (userRepo.existsByTenantIdAndEmailIgnoreCase(tid, req.email().trim()))
            throw AweException.conflict("User with email '" + req.email() + "' already exists.");
        User u = new User();
        u.setTenantId(tid);
        u.setSubjectRef(req.subjectRef().trim());
        u.setDisplayName(req.displayName().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setIsActive(true);
        userRepo.save(u);
        audit.record(tid, "users", u.getId(), AuditActions.INSERT, AuditEvents.CONFIG_CHANGE,
            null, Map.of("subjectRef", u.getSubjectRef(), "displayName", u.getDisplayName(), "email", u.getEmail()), uid, "User created");
        return toUserDto(tid, u);
    }

    @Transactional
    public UserDto updateUser(Long id, UpdateUserRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        User u = userRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("User", id));
        Map<String, Object> oldData = Map.of("displayName", u.getDisplayName(), "email", u.getEmail(), "isActive", u.getIsActive());
        if (req.displayName() != null && !req.displayName().isBlank()) u.setDisplayName(req.displayName().trim());
        if (req.email() != null && !req.email().isBlank()) u.setEmail(req.email().trim().toLowerCase());
        if (req.isActive() != null) u.setIsActive(req.isActive());
        u.setUpdatedAt(OffsetDateTime.now());
        userRepo.save(u);
        audit.record(tid, "users", u.getId(), AuditActions.UPDATE, AuditEvents.CONFIG_CHANGE,
            oldData, Map.of("displayName", u.getDisplayName(), "email", u.getEmail(), "isActive", u.getIsActive()), uid, "User updated");
        return toUserDto(tid, u);
    }

    @Transactional(readOnly = true)
    public List<RoleDto> getUserRoles(Long userId) {
        Long tid = requireTenantId();
        Set<Long> roleIds = new HashSet<>();
        userRoleRepo.findByTenantIdAndUserId(tid, userId).forEach(ur -> roleIds.add(ur.getRoleId()));
        return roleRepo.findByTenantId(tid).stream()
            .filter(r -> roleIds.contains(r.getId()))
            .map(r -> new RoleDto(r.getId(), r.getTenantId(), r.getRoleCode(), r.getRoleName(), r.getDescription(), r.getIsActive(), r.getCreatedAt()))
            .toList();
    }

    @Transactional
    public void assignRole(Long userId, Long roleId) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        userRepo.findByTenantIdAndId(tid, userId).orElseThrow(() -> AweException.notFound("User", userId));
        Role role = roleRepo.findByTenantIdAndId(tid, roleId).orElseThrow(() -> AweException.notFound("Role", roleId));
        if (userRoleRepo.existsByTenantIdAndUserIdAndRoleId(tid, userId, roleId))
            throw AweException.conflict("Role is already assigned to this user.");
        UserRole ur = new UserRole();
        ur.setTenantId(tid);
        ur.setUserId(userId);
        ur.setRoleId(roleId);
        userRoleRepo.save(ur);
        audit.record(tid, "user_roles", ur.getId(), AuditActions.INSERT, AuditEvents.ROLE_CHANGE,
            null, Map.of("userId", userId, "roleCode", role.getRoleCode()), uid, "Assigned role " + role.getRoleCode());
    }

    @Transactional
    public void removeRole(Long userId, Long roleId) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        UserRole ur = userRoleRepo.findByTenantIdAndUserIdAndRoleId(tid, userId, roleId)
            .orElseThrow(() -> AweException.notFound("UserRole", userId + ":" + roleId));
        userRoleRepo.delete(ur);
        audit.record(tid, "user_roles", ur.getId(), AuditActions.DELETE, AuditEvents.ROLE_CHANGE,
            Map.of("userId", userId, "roleId", roleId), null, uid, "Removed role assignment");
    }

    @Transactional(readOnly = true)
    public PagedResult<RoleDto> listRoles(int page, int pageSize) {
        Long tid = requireTenantId();
        var pg = roleRepo.findByTenantId(tid, PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)), Sort.by("id").ascending()));
        List<RoleDto> items = pg.getContent().stream()
            .map(r -> new RoleDto(r.getId(), r.getTenantId(), r.getRoleCode(), r.getRoleName(), r.getDescription(), r.getIsActive(), r.getCreatedAt()))
            .toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    @Transactional
    public RoleDto createRole(CreateRoleRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.roleCode() == null || req.roleCode().isBlank() || req.roleName() == null || req.roleName().isBlank())
            throw AweException.badRequest("roleCode and roleName are required.");
        String code = req.roleCode().trim().toUpperCase();
        if (roleRepo.existsByTenantIdAndRoleCodeIgnoreCase(tid, code))
            throw AweException.conflict("Role '" + code + "' already exists.");
        Role r = new Role();
        r.setTenantId(tid);
        r.setRoleCode(code);
        r.setRoleName(req.roleName().trim());
        r.setDescription(req.description());
        r.setIsActive(true);
        roleRepo.save(r);
        audit.record(tid, "roles", r.getId(), AuditActions.INSERT, AuditEvents.ROLE_CHANGE,
            null, Map.of("roleCode", r.getRoleCode(), "roleName", r.getRoleName()), uid, "Role created");
        return new RoleDto(r.getId(), r.getTenantId(), r.getRoleCode(), r.getRoleName(), r.getDescription(), r.getIsActive(), r.getCreatedAt());
    }

    @Transactional
    public RoleDto updateRole(Long id, UpdateRoleRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        Role r = roleRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("Role", id));
        Map<String, Object> oldData = Map.of("roleName", r.getRoleName(), "isActive", r.getIsActive());
        if (req.roleName() != null && !req.roleName().isBlank()) r.setRoleName(req.roleName().trim());
        if (req.description() != null) r.setDescription(req.description().trim());
        if (req.isActive() != null) r.setIsActive(req.isActive());
        roleRepo.save(r);
        audit.record(tid, "roles", r.getId(), AuditActions.UPDATE, AuditEvents.ROLE_CHANGE,
            oldData, Map.of("roleName", r.getRoleName(), "isActive", r.getIsActive()), uid, "Role updated");
        return new RoleDto(r.getId(), r.getTenantId(), r.getRoleCode(), r.getRoleName(), r.getDescription(), r.getIsActive(), r.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PagedResult<ModuleDto> listModules(int page, int pageSize) {
        Long tid = requireTenantId();
        var pg = moduleRepo.findByTenantId(tid, PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)), Sort.by("id").ascending()));
        List<ModuleDto> items = pg.getContent().stream()
            .map(m -> new ModuleDto(m.getId(), m.getTenantId(), m.getCode(), m.getName(), m.getDescription(), m.getIsActive(), m.getRegisteredBy(), m.getCreatedAt()))
            .toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    @Transactional
    public ModuleDto createModule(CreateModuleRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.code() == null || req.code().isBlank() || req.name() == null || req.name().isBlank())
            throw AweException.badRequest("code and name are required.");
        String code = req.code().trim().toUpperCase();
        if (moduleRepo.existsByTenantIdAndCodeIgnoreCase(tid, code))
            throw AweException.conflict("Module '" + code + "' already exists.");
        CompanyModule m = new CompanyModule();
        m.setTenantId(tid);
        m.setCode(code);
        m.setName(req.name().trim());
        m.setDescription(req.description());
        m.setRegisteredBy(uid);
        m.setIsActive(true);
        moduleRepo.save(m);
        audit.record(tid, "projects", m.getId(), AuditActions.INSERT, AuditEvents.CONFIG_CHANGE,
            null, Map.of("code", m.getCode(), "name", m.getName()), uid, "Module registered");
        return new ModuleDto(m.getId(), m.getTenantId(), m.getCode(), m.getName(), m.getDescription(), m.getIsActive(), m.getRegisteredBy(), m.getCreatedAt());
    }

    @Transactional
    public ModuleDto updateModule(Long id, UpdateModuleRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        CompanyModule m = moduleRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("CompanyModule", id));
        if (req.name() != null && !req.name().isBlank()) m.setName(req.name().trim());
        if (req.description() != null) m.setDescription(req.description().trim());
        if (req.isActive() != null) m.setIsActive(req.isActive());
        m.setUpdatedBy(uid);
        m.setUpdatedAt(OffsetDateTime.now());
        moduleRepo.save(m);
        audit.record(tid, "projects", m.getId(), AuditActions.UPDATE, AuditEvents.CONFIG_CHANGE,
            null, Map.of("name", m.getName(), "isActive", m.getIsActive()), uid, "Module updated");
        return new ModuleDto(m.getId(), m.getTenantId(), m.getCode(), m.getName(), m.getDescription(), m.getIsActive(), m.getRegisteredBy(), m.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PagedResult<AuditLogDto> listAuditLogs(int page, int pageSize, String tableName) {
        Long tid = requireTenantId();
        var pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)));
        var pg = (tableName != null && !tableName.isBlank())
            ? auditLogRepo.findByTenantIdAndTableNameOrderByPerformedAtDesc(tid, tableName.trim(), pageable)
            : auditLogRepo.findByTenantIdOrderByPerformedAtDesc(tid, pageable);
        List<AuditLogDto> items = pg.getContent().stream()
            .map(a -> new AuditLogDto(a.getId(), a.getTenantId(), a.getTableName(), a.getRecordId(), a.getActionType(), a.getEventType(), a.getReason(), a.getOldData(), a.getNewData(), a.getPerformedBy(), a.getPerformedAt()))
            .toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    private UserDto toUserDto(Long tid, User u) {
        Map<Long, String> roleNames = new HashMap<>();
        roleRepo.findByTenantId(tid).forEach(r -> roleNames.put(r.getId(), r.getRoleCode()));
        List<String> roles = userRoleRepo.findByTenantIdAndUserId(tid, u.getId()).stream()
            .map(ur -> roleNames.getOrDefault(ur.getRoleId(), "")).filter(s -> !s.isEmpty()).toList();
        return new UserDto(u.getId(), u.getTenantId(), u.getSubjectRef(), u.getDisplayName(), u.getEmail(), u.getIsActive(), u.getCreatedAt(), roles);
    }
}
