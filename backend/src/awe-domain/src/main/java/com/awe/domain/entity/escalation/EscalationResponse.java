package com.awe.domain.entity.escalation;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "escalation_responses")
public class EscalationResponse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "escalation_log_id", nullable = false)
    private Long escalationLogId;

    @Column(name = "responder_id", nullable = false)
    private Long responderId;

    @Column(name = "response_type", nullable = false)
    private String responseType;

    @Column(name = "responded_at", nullable = false)
    private OffsetDateTime respondedAt;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getEscalationLogId() { return escalationLogId; }
    public void setEscalationLogId(Long escalationLogId) { this.escalationLogId = escalationLogId; }
    public Long getResponderId() { return responderId; }
    public void setResponderId(Long responderId) { this.responderId = responderId; }
    public String getResponseType() { return responseType; }
    public void setResponseType(String responseType) { this.responseType = responseType; }
    public OffsetDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(OffsetDateTime respondedAt) { this.respondedAt = respondedAt; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
