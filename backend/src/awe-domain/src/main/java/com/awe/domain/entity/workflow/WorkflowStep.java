package com.awe.domain.entity.workflow;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "workflow_steps")
public class WorkflowStep {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "workflow_def_id", nullable = false)
    private Long workflowDefId;

    @Column(name = "module_id", nullable = false)
    private Long moduleId;

    @Column(name = "activity_def_id", nullable = false)
    private Long activityDefId;

    @Column(name = "step_code", nullable = false)
    private String stepCode;

    @Column(name = "is_start", nullable = false)
    private Boolean isStart = false;

    @Column(name = "is_end", nullable = false)
    private Boolean isEnd = false;

    @Column(name = "next_step_id")
    private Long nextStepId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getWorkflowDefId() { return workflowDefId; }
    public void setWorkflowDefId(Long workflowDefId) { this.workflowDefId = workflowDefId; }
    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }
    public Long getActivityDefId() { return activityDefId; }
    public void setActivityDefId(Long activityDefId) { this.activityDefId = activityDefId; }
    public String getStepCode() { return stepCode; }
    public void setStepCode(String stepCode) { this.stepCode = stepCode; }
    public Boolean getIsStart() { return isStart; }
    public void setIsStart(Boolean isStart) { this.isStart = isStart; }
    public Boolean getIsEnd() { return isEnd; }
    public void setIsEnd(Boolean isEnd) { this.isEnd = isEnd; }
    public Long getNextStepId() { return nextStepId; }
    public void setNextStepId(Long nextStepId) { this.nextStepId = nextStepId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
