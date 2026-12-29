package com.awe.repository;

import com.awe.domain.entity.escalation.EscalationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EscalationLogRepository extends JpaRepository<EscalationLog, Long> {
    List<EscalationLog> findByTenantIdOrderByTriggeredAtDesc(Long tenantId);
    Optional<EscalationLog> findByTenantIdAndId(Long tenantId, Long id);
    boolean existsByTenantIdAndActivityInstanceIdAndRuleId(Long tenantId, Long activityInstanceId, Long ruleId);
    long countByTenantIdAndFinalEscalatedAtIsNull(Long tenantId);
}
