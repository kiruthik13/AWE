package com.awe.repository;

import com.awe.domain.entity.activity.ActivityInstance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ActivityInstanceRepository extends JpaRepository<ActivityInstance, Long> {
    Optional<ActivityInstance> findByTenantIdAndId(Long tenantId, Long id);
    List<ActivityInstance> findByTenantIdAndWorkflowInstanceIdOrderByRunPositionAsc(Long tenantId, Long workflowInstanceId);
    List<ActivityInstance> findByTenantIdAndAssigneeIdOrderByIdDesc(Long tenantId, Long assigneeId);
    List<ActivityInstance> findByTenantIdAndAssigneeIdAndStatusOrderByIdDesc(Long tenantId, Long assigneeId, String status);
    List<ActivityInstance> findByTenantIdAndStatus(Long tenantId, String status);
    List<ActivityInstance> findByTenantIdAndStatusIn(Long tenantId, Collection<String> statuses);
    long countByTenantIdAndStatus(Long tenantId, String status);
    long countByTenantIdAndStatusIn(Long tenantId, Collection<String> statuses);
    long countByTenantIdAndAssigneeIdAndStatusIn(Long tenantId, Long assigneeId, Collection<String> statuses);
}
