package com.awe.domain.entity.timer;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "timer_sessions")
public class TimerSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "activity_instance_id", nullable = false)
    private Long activityInstanceId;

    @Column(name = "session_started_at", nullable = false)
    private OffsetDateTime sessionStartedAt;

    @Column(name = "session_ended_at")
    private OffsetDateTime sessionEndedAt;

    @Column(name = "end_reason")
    private String endReason;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getActivityInstanceId() { return activityInstanceId; }
    public void setActivityInstanceId(Long activityInstanceId) { this.activityInstanceId = activityInstanceId; }
    public OffsetDateTime getSessionStartedAt() { return sessionStartedAt; }
    public void setSessionStartedAt(OffsetDateTime sessionStartedAt) { this.sessionStartedAt = sessionStartedAt; }
    public OffsetDateTime getSessionEndedAt() { return sessionEndedAt; }
    public void setSessionEndedAt(OffsetDateTime sessionEndedAt) { this.sessionEndedAt = sessionEndedAt; }
    public String getEndReason() { return endReason; }
    public void setEndReason(String endReason) { this.endReason = endReason; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
