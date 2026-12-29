package com.awe.repository;

import com.awe.domain.entity.escalation.EscalationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EscalationRuleRepository extends JpaRepository<EscalationRule, Long> {
    List<EscalationRule> findByTenantIdAndStepIdOrderByEscalationLevelAsc(Long tenantId, Long stepId);
    List<EscalationRule> findByTenantIdAndStepIdAndIsActiveTrueOrderByEscalationLevelAsc(Long tenantId, Long stepId);
    Optional<EscalationRule> findByTenantIdAndId(Long tenantId, Long id);
    boolean existsByTenantIdAndStepIdAndEscalationLevel(Long tenantId, Long stepId, Integer escalationLevel);
}
