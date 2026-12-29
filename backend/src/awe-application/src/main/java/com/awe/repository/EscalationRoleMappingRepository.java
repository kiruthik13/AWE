package com.awe.repository;

import com.awe.domain.entity.escalation.EscalationRoleMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EscalationRoleMappingRepository extends JpaRepository<EscalationRoleMapping, Long> {
    List<EscalationRoleMapping> findByTenantIdAndEscalationRuleId(Long tenantId, Long escalationRuleId);
    List<EscalationRoleMapping> findByTenantIdAndEscalationRuleIdAndRecipientTypeAndIsActiveTrue(Long tenantId, Long escalationRuleId, String recipientType);
}
