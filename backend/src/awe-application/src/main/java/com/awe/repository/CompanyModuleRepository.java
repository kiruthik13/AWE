package com.awe.repository;

import com.awe.domain.entity.identity.CompanyModule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CompanyModuleRepository extends JpaRepository<CompanyModule, Long> {
    Page<CompanyModule> findByTenantId(Long tenantId, Pageable pageable);
    List<CompanyModule> findByTenantId(Long tenantId);
    Optional<CompanyModule> findByTenantIdAndId(Long tenantId, Long id);
    boolean existsByTenantIdAndCodeIgnoreCase(Long tenantId, String code);
}
