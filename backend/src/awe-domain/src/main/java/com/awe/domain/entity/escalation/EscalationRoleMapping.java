package com.awe.domain.entity.escalation;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "escalation_role_mapping")
public class EscalationRoleMapping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "escalation_rule_id", nullable = false)
    private Long escalationRuleId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "recipient_type", nullable = false)
    private String recipientType;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getEscalationRuleId() { return escalationRuleId; }
    public void setEscalationRuleId(Long escalationRuleId) { this.escalationRuleId = escalationRuleId; }
    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
    public String getRecipientType() { return recipientType; }
    public void setRecipientType(String recipientType) { this.recipientType = recipientType; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
