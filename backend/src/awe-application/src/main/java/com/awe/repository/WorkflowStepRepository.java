package com.awe.repository;

import com.awe.domain.entity.workflow.WorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, Long> {
    List<WorkflowStep> findByTenantIdAndWorkflowDefId(Long tenantId, Long workflowDefId);
    Optional<WorkflowStep> findByTenantIdAndId(Long tenantId, Long id);
    boolean existsByTenantIdAndActivityDefId(Long tenantId, Long activityDefId);
    void deleteByTenantIdAndWorkflowDefId(Long tenantId, Long workflowDefId);
}
