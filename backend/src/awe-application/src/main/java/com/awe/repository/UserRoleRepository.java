package com.awe.repository;

import com.awe.domain.entity.identity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    List<UserRole> findByTenantIdAndUserId(Long tenantId, Long userId);
    List<UserRole> findByTenantIdAndRoleId(Long tenantId, Long roleId);
    Optional<UserRole> findByTenantIdAndUserIdAndRoleId(Long tenantId, Long userId, Long roleId);
    boolean existsByTenantIdAndUserIdAndRoleId(Long tenantId, Long userId, Long roleId);
}
