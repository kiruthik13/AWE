package com.awe.repository;

import com.awe.domain.entity.activity.ActivityDef;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ActivityDefRepository extends JpaRepository<ActivityDef, Long> {
    Page<ActivityDef> findByTenantId(Long tenantId, Pageable pageable);
    Page<ActivityDef> findByTenantIdAndModuleId(Long tenantId, Long moduleId, Pageable pageable);
    Optional<ActivityDef> findByTenantIdAndId(Long tenantId, Long id);
    List<ActivityDef> findByTenantIdAndModuleIdAndCode(Long tenantId, Long moduleId, String code);
    boolean existsByTenantIdAndModuleIdAndCodeIgnoreCaseAndVersion(Long tenantId, Long moduleId, String code, Integer version);
    boolean existsByTenantIdAndIdNotAndModuleIdAndCodeAndVersion(Long tenantId, Long id, Long moduleId, String code, Integer version);
}
