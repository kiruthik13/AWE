package com.awe.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public final class DtoModels {
    private DtoModels() {}

    public record PagedResult<T>(List<T> items, long totalCount, int page, int pageSize) {}

    public record TenantDto(Long id, String tenantCode, String name, String timeZone, Boolean isActive, OffsetDateTime createdAt) {}
    public record UpdateTenantRequest(String name, String timeZone) {}

    public record RoleDto(Long id, Long tenantId, String roleCode, String roleName, String description, Boolean isActive, OffsetDateTime createdAt) {}
    public record CreateRoleRequest(String roleCode, String roleName, String description) {}
    public record UpdateRoleRequest(String roleName, String description, Boolean isActive) {}

    public record UserDto(Long id, Long tenantId, String subjectRef, String displayName, String email, Boolean isActive, OffsetDateTime createdAt, List<String> roles) {}
    public record CreateUserRequest(String subjectRef, String displayName, String email) {}
    public record UpdateUserRequest(String displayName, String email, Boolean isActive) {}

    public record ModuleDto(Long id, Long tenantId, String code, String name, String description, Boolean isActive, Long registeredBy, OffsetDateTime createdAt) {}
    public record CreateModuleRequest(String code, String name, String description) {}
    public record UpdateModuleRequest(String name, String description, Boolean isActive) {}

    public record AuditLogDto(Long id, Long tenantId, String tableName, Long recordId, String actionType, String eventType, String reason, String oldData, String newData, Long performedBy, OffsetDateTime performedAt) {}

    public record ActivityDefDto(Long id, Long tenantId, Long moduleId, String moduleName, String code, Integer version, String name, String description, String activityType, Integer slaDurationMinutes, Integer timerDurationMinutes, Boolean allowPause, Boolean isActive, Long createdBy, OffsetDateTime createdAt) {}
    public record CreateActivityDefRequest(Long moduleId, String code, String name, String activityType, Integer slaDurationMinutes, Integer timerDurationMinutes, Boolean allowPause, String description, Integer version) {}
    public record UpdateActivityDefRequest(String name, Integer slaDurationMinutes, Integer timerDurationMinutes, Boolean allowPause, String description, Boolean isActive, Integer version) {}
    public record SetActiveRequest(Boolean isActive) {}

    public record WorkflowStepDto(Long id, Long tenantId, Long workflowDefId, Long activityDefId, String activityName, String activityType, String stepCode, Boolean isStart, Boolean isEnd, Long nextStepId, Long moduleId, OffsetDateTime createdAt) {}
    public record WorkflowDefDto(Long id, Long tenantId, Long moduleId, String moduleName, String code, Integer version, String name, String description, String status, Long createdBy, Long publishedBy, OffsetDateTime publishedAt, OffsetDateTime createdAt, List<WorkflowStepDto> steps) {}
    public record CreateWorkflowDefRequest(Long moduleId, String code, String name, String description, Integer version) {}
    public record UpdateWorkflowDefRequest(String name, String description) {}
    public record WorkflowStepInput(String stepCode, Long activityDefId, Boolean isStart, Boolean isEnd, String nextStepCode) {}
    public record ConfigureWorkflowStepsRequest(List<WorkflowStepInput> steps) {}

    public record ActivityInstanceDto(Long id, Long workflowInstanceId, Long stepId, String stepCode, Long activityDefId, String activityName, String activityType, Boolean allowPause, Integer runPosition, String status, Long assigneeId, String assigneeName, Short priority, OffsetDateTime startedAt, OffsetDateTime dueAt, OffsetDateTime completedAt, OffsetDateTime confirmedAt, Integer latestPercentDone, Long openBlockerCount) {}
    public record WorkflowInstanceDto(Long id, Long tenantId, Long workflowDefId, String workflowName, Integer workflowVersion, String businessRef, String requestKey, String status, OffsetDateTime startedAt, OffsetDateTime endedAt, String cancellationReason, int progressPercent, List<ActivityInstanceDto> activities) {}

    public record StartWorkflowRequest(Long workflowDefId, String businessRef, String requestKey, Map<String, Long> stepAssignments, Short defaultPriority) {}
    public record CancelWorkflowRequest(String reason) {}
    public record AssignActivityRequest(Long assigneeId, String reason) {}
    public record AddProgressUpdateRequest(Short percentDone, String description) {}
    public record ReportBlockerRequest(String severity, String description) {}
    public record ResolveBlockerRequest(String resolution) {}
    public record ActivityUpdateDto(Long id, Long activityInstanceId, Long employeeId, String employeeName, String updateType, Short percentDone, String description, String severity, Long resolvedBy, OffsetDateTime resolvedAt, String resolution, OffsetDateTime createdAt) {}
    public record SubmitReviewRequest(String submissionNote) {}
    public record ReviewDecisionRequest(String decision, String remarks) {}
    public record ActivityReviewDto(Long id, Long activityInstanceId, Integer attemptNo, Long submittedBy, String submittedByName, String submissionNote, OffsetDateTime submittedAt, String decision, Long reviewedBy, String reviewedByName, OffsetDateTime reviewedAt, String remarks) {}
    public record ReorderUpcomingRequest(List<Long> newOrder, String reason) {}
    public record SequenceChangeDto(Long id, Long workflowInstanceId, Integer revision, Long[] oldOrder, Long[] newOrder, String reason, Long changedBy, OffsetDateTime createdAt) {}

    public record TimerSessionDto(Long id, Long activityInstanceId, OffsetDateTime sessionStartedAt, OffsetDateTime sessionEndedAt, String endReason) {}
    public record TimerSummaryDto(Long activityInstanceId, Integer timerDurationMinutes, Boolean allowPause, Boolean isRunning, double activeMinutes, double remainingMinutes, Boolean isOverdue, List<TimerSessionDto> sessions) {}

    public record EscalationRuleDto(Long id, Long stepId, Integer escalationLevel, Integer thresholdMinutes, String comparison, Integer responseWaitMinutes, Integer finalWaitMinutes, Boolean sendEmail, Boolean sendInApp, Boolean isActive, List<Long> primaryRoleIds, List<Long> secondaryRoleIds) {}
    public record CreateEscalationRuleRequest(Long stepId, Integer escalationLevel, Integer thresholdMinutes, String comparison, Integer responseWaitMinutes, Integer finalWaitMinutes, Boolean sendEmail, Boolean sendInApp, List<Long> primaryRoleIds, List<Long> secondaryRoleIds) {}
    public record EscalationLogDto(Long id, Long activityInstanceId, Long stepId, Long ruleId, Integer escalationLevel, OffsetDateTime triggeredAt, OffsetDateTime responseDueAt, OffsetDateTime secondaryNotifiedAt, OffsetDateTime finalDueAt, OffsetDateTime finalEscalatedAt, List<EscalationResponseDto> responses) {}
    public record EscalationResponseDto(Long id, Long responderId, String responderName, String responseType, OffsetDateTime respondedAt, String remarks) {}
    public record RespondEscalationRequest(String responseType, String remarks) {}

    public record NotificationDto(Long id, String channel, String subject, String body, String status, String eventType, Long activityInstanceId, OffsetDateTime sentAt, OffsetDateTime readAt, OffsetDateTime createdAt) {}
    public record NotificationTemplateDto(Long id, String code, String channel, String subjectTemplate, String bodyTemplate, Boolean isActive) {}
    public record UpsertTemplateRequest(String code, String channel, String subjectTemplate, String bodyTemplate, Boolean isActive) {}

    public record DashboardSummaryDto(long activeWorkflows, long completedWorkflows, long pendingActivities, long inProgressActivities, long overdueActivities, long runningTimers, long reviewRequests, long openEscalations, long unreadNotifications) {}

    public record DevTokenRequest(String tenantCode, String subjectRef) {}
    public record AuthUserDto(Long userId, Long tenantId, String tenantCode, String subjectRef, String displayName, String email, List<String> roles) {}
    public record DevTokenResponse(String accessToken, String tokenType, AuthUserDto user) {}
}
