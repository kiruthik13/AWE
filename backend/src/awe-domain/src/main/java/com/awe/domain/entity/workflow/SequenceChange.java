package com.awe.domain.entity.workflow;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.OffsetDateTime;

@Entity
@Table(name = "sequence_changes")
public class SequenceChange {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "workflow_instance_id", nullable = false)
    private Long workflowInstanceId;

    @Column(name = "revision", nullable = false)
    private Integer revision;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "old_order", nullable = false, columnDefinition = "bigint[]")
    private Long[] oldOrder;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "new_order", nullable = false, columnDefinition = "bigint[]")
    private Long[] newOrder;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(Long workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }
    public Integer getRevision() { return revision; }
    public void setRevision(Integer revision) { this.revision = revision; }
    public Long[] getOldOrder() { return oldOrder; }
    public void setOldOrder(Long[] oldOrder) { this.oldOrder = oldOrder; }
    public Long[] getNewOrder() { return newOrder; }
    public void setNewOrder(Long[] newOrder) { this.newOrder = newOrder; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Long getChangedBy() { return changedBy; }
    public void setChangedBy(Long changedBy) { this.changedBy = changedBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
