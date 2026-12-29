package com.awe.repository;

import com.awe.domain.entity.identity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    Optional<Tenant> findByTenantCodeIgnoreCaseAndIsActiveTrue(String tenantCode);
    Optional<Tenant> findByTenantCodeIgnoreCase(String tenantCode);
}
