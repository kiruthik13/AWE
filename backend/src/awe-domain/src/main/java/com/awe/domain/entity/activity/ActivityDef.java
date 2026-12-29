package com.awe.domain.entity.activity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "activity_defs")
public class ActivityDef {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "module_id", nullable = false)
    private Long moduleId;

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "version", nullable = false)
    private Integer version = 1;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "activity_type", nullable = false)
    private String activityType;

    @Column(name = "sla_duration_minutes")
    private Integer slaDurationMinutes;

    @Column(name = "timer_duration_minutes")
    private Integer timerDurationMinutes;

    @Column(name = "allow_pause", nullable = false)
    private Boolean allowPause = false;

    @Column(name = "description")
    private String description;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }
    public Integer getSlaDurationMinutes() { return slaDurationMinutes; }
    public void setSlaDurationMinutes(Integer slaDurationMinutes) { this.slaDurationMinutes = slaDurationMinutes; }
    public Integer getTimerDurationMinutes() { return timerDurationMinutes; }
    public void setTimerDurationMinutes(Integer timerDurationMinutes) { this.timerDurationMinutes = timerDurationMinutes; }
    public Boolean getAllowPause() { return allowPause; }
    public void setAllowPause(Boolean allowPause) { this.allowPause = allowPause; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
