package com.awe.domain.entity.escalation;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "escalation_rules")
public class EscalationRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "step_id", nullable = false)
    private Long stepId;

    @Column(name = "escalation_level", nullable = false)
    private Integer escalationLevel;

    @Column(name = "threshold_minutes", nullable = false)
    private Integer thresholdMinutes;

    @Column(name = "comparison", nullable = false)
    private String comparison = "GT";

    @Column(name = "send_email", nullable = false)
    private Boolean sendEmail = true;

    @Column(name = "send_in_app", nullable = false)
    private Boolean sendInApp = true;

    @Column(name = "response_wait_minutes", nullable = false)
    private Integer responseWaitMinutes = 15;

    @Column(name = "final_wait_minutes")
    private Integer finalWaitMinutes;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getStepId() { return stepId; }
    public void setStepId(Long stepId) { this.stepId = stepId; }
    public Integer getEscalationLevel() { return escalationLevel; }
    public void setEscalationLevel(Integer escalationLevel) { this.escalationLevel = escalationLevel; }
    public Integer getThresholdMinutes() { return thresholdMinutes; }
    public void setThresholdMinutes(Integer thresholdMinutes) { this.thresholdMinutes = thresholdMinutes; }
    public String getComparison() { return comparison; }
    public void setComparison(String comparison) { this.comparison = comparison; }
    public Boolean getSendEmail() { return sendEmail; }
    public void setSendEmail(Boolean sendEmail) { this.sendEmail = sendEmail; }
    public Boolean getSendInApp() { return sendInApp; }
    public void setSendInApp(Boolean sendInApp) { this.sendInApp = sendInApp; }
    public Integer getResponseWaitMinutes() { return responseWaitMinutes; }
    public void setResponseWaitMinutes(Integer responseWaitMinutes) { this.responseWaitMinutes = responseWaitMinutes; }
    public Integer getFinalWaitMinutes() { return finalWaitMinutes; }
    public void setFinalWaitMinutes(Integer finalWaitMinutes) { this.finalWaitMinutes = finalWaitMinutes; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
