package com.awe.domain.entity.escalation;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "escalation_logs")
public class EscalationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "activity_instance_id", nullable = false)
    private Long activityInstanceId;

    @Column(name = "step_id", nullable = false)
    private Long stepId;

    @Column(name = "rule_id", nullable = false)
    private Long ruleId;

    @Column(name = "escalation_level", nullable = false)
    private Integer escalationLevel;

    @Column(name = "triggered_at", nullable = false)
    private OffsetDateTime triggeredAt;

    @Column(name = "response_due_at", nullable = false)
    private OffsetDateTime responseDueAt;

    @Column(name = "secondary_notified_at")
    private OffsetDateTime secondaryNotifiedAt;

    @Column(name = "final_due_at")
    private OffsetDateTime finalDueAt;

    @Column(name = "final_escalated_at")
    private OffsetDateTime finalEscalatedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getActivityInstanceId() { return activityInstanceId; }
    public void setActivityInstanceId(Long activityInstanceId) { this.activityInstanceId = activityInstanceId; }
    public Long getStepId() { return stepId; }
    public void setStepId(Long stepId) { this.stepId = stepId; }
    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }
    public Integer getEscalationLevel() { return escalationLevel; }
    public void setEscalationLevel(Integer escalationLevel) { this.escalationLevel = escalationLevel; }
    public OffsetDateTime getTriggeredAt() { return triggeredAt; }
    public void setTriggeredAt(OffsetDateTime triggeredAt) { this.triggeredAt = triggeredAt; }
    public OffsetDateTime getResponseDueAt() { return responseDueAt; }
    public void setResponseDueAt(OffsetDateTime responseDueAt) { this.responseDueAt = responseDueAt; }
    public OffsetDateTime getSecondaryNotifiedAt() { return secondaryNotifiedAt; }
    public void setSecondaryNotifiedAt(OffsetDateTime secondaryNotifiedAt) { this.secondaryNotifiedAt = secondaryNotifiedAt; }
    public OffsetDateTime getFinalDueAt() { return finalDueAt; }
    public void setFinalDueAt(OffsetDateTime finalDueAt) { this.finalDueAt = finalDueAt; }
    public OffsetDateTime getFinalEscalatedAt() { return finalEscalatedAt; }
    public void setFinalEscalatedAt(OffsetDateTime finalEscalatedAt) { this.finalEscalatedAt = finalEscalatedAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
