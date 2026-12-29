package com.awe.repository;

import com.awe.domain.entity.escalation.EscalationResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EscalationResponseRepository extends JpaRepository<EscalationResponse, Long> {
    List<EscalationResponse> findByTenantIdAndEscalationLogIdOrderByRespondedAtAsc(Long tenantId, Long escalationLogId);
    boolean existsByTenantIdAndEscalationLogIdAndResponseType(Long tenantId, Long escalationLogId, String responseType);
}
