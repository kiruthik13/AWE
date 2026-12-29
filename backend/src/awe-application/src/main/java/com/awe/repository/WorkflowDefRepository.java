package com.awe.repository;

import com.awe.domain.entity.workflow.WorkflowDef;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WorkflowDefRepository extends JpaRepository<WorkflowDef, Long> {
    Page<WorkflowDef> findByTenantId(Long tenantId, Pageable pageable);
    Page<WorkflowDef> findByTenantIdAndStatus(Long tenantId, String status, Pageable pageable);
    Optional<WorkflowDef> findByTenantIdAndId(Long tenantId, Long id);
    boolean existsByTenantIdAndModuleIdAndCodeIgnoreCaseAndVersion(Long tenantId, Long moduleId, String code, Integer version);
}
