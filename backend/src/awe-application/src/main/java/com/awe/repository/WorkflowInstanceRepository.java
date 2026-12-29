package com.awe.repository;

import com.awe.domain.entity.workflow.WorkflowInstance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, Long> {
    Page<WorkflowInstance> findByTenantId(Long tenantId, Pageable pageable);
    Page<WorkflowInstance> findByTenantIdAndStatus(Long tenantId, String status, Pageable pageable);
    Optional<WorkflowInstance> findByTenantIdAndId(Long tenantId, Long id);
    Optional<WorkflowInstance> findByTenantIdAndRequestKey(Long tenantId, String requestKey);
    boolean existsByTenantIdAndWorkflowDefId(Long tenantId, Long workflowDefId);
    long countByTenantIdAndStatus(Long tenantId, String status);
}
