package com.awe.repository;

import com.awe.domain.entity.workflow.SequenceChange;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SequenceChangeRepository extends JpaRepository<SequenceChange, Long> {
    List<SequenceChange> findByTenantIdAndWorkflowInstanceIdOrderByRevisionAsc(Long tenantId, Long workflowInstanceId);
}
