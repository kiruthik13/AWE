package com.awe.repository;

import com.awe.domain.entity.identity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Page<Role> findByTenantId(Long tenantId, Pageable pageable);
    List<Role> findByTenantId(Long tenantId);
    Optional<Role> findByTenantIdAndId(Long tenantId, Long id);
    Optional<Role> findByTenantIdAndRoleCodeIgnoreCase(Long tenantId, String roleCode);
    boolean existsByTenantIdAndRoleCodeIgnoreCase(Long tenantId, String roleCode);
}
