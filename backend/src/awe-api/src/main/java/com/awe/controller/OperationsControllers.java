package com.awe.controller;

import com.awe.dto.DtoModels.*;
import com.awe.service.ExecutionService;
import com.awe.service.TimerEscalationNotificationService;
import com.awe.service.WorkflowDesignService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class OperationsControllers {
    private final TimerEscalationNotificationService ops;
    private final ExecutionService exec;
    private final WorkflowDesignService design;

    public OperationsControllers(TimerEscalationNotificationService ops, ExecutionService exec, WorkflowDesignService design) {
        this.ops = ops;
        this.exec = exec;
        this.design = design;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "Healthy", "engine", "AWE Java Spring Boot 3.4");
    }

    // ---- TIMERS ----
    @GetMapping("/api/v1/timers/{activityInstanceId}")
    public TimerSummaryDto timerSummary(@PathVariable Long activityInstanceId) {
        return ops.getTimerSummary(activityInstanceId);
    }

    @PostMapping("/api/v1/timers/{activityInstanceId}/start")
    public TimerSummaryDto startTimer(@PathVariable Long activityInstanceId) {
        return ops.startTimer(activityInstanceId);
    }

    @PostMapping("/api/v1/timers/{activityInstanceId}/pause")
    public TimerSummaryDto pauseTimer(@PathVariable Long activityInstanceId) {
        return ops.pauseTimer(activityInstanceId);
    }

    @PostMapping("/api/v1/timers/{activityInstanceId}/stop")
    public TimerSummaryDto stopTimer(@PathVariable Long activityInstanceId) {
        return ops.stopTimer(activityInstanceId);
    }

    // ---- ESCALATIONS ----
    @GetMapping("/api/v1/escalations/rules/step/{stepId}")
    public List<EscalationRuleDto> rulesForStep(@PathVariable Long stepId) {
        return ops.getRulesForStep(stepId);
    }

    @PostMapping("/api/v1/escalations/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EscalationRuleDto> createRule(@RequestBody CreateEscalationRuleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ops.createRule(req));
    }

    @GetMapping("/api/v1/escalations/logs")
    public List<EscalationLogDto> escalationLogs() {
        return ops.getEscalationLogs();
    }

    @PostMapping("/api/v1/escalations/logs/{escalationLogId}/respond")
    @PreAuthorize("hasAnyRole('ADMIN','TEAM_LEAD','MANAGER')")
    public EscalationResponseDto respond(@PathVariable Long escalationLogId, @RequestBody RespondEscalationRequest req) {
        return ops.respondEscalation(escalationLogId, req);
    }

    // ---- NOTIFICATIONS ----
    @GetMapping("/api/v1/notifications/inbox")
    public List<NotificationDto> inbox() {
        return ops.getInbox();
    }

    @PostMapping("/api/v1/notifications/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        ops.markRead(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/notifications/templates")
    public List<NotificationTemplateDto> templates() {
        return ops.getTemplates();
    }

    @PostMapping("/api/v1/notifications/templates")
    @PreAuthorize("hasRole('ADMIN')")
    public NotificationTemplateDto upsertTemplate(@RequestBody UpsertTemplateRequest req) {
        return ops.upsertTemplate(req);
    }

    // ---- DASHBOARDS ----
    @GetMapping("/api/v1/dashboards/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardSummaryDto adminDashboard() {
        return ops.getAdminDashboard();
    }

    @GetMapping("/api/v1/dashboards/employee")
    public DashboardSummaryDto employeeDashboard() {
        return ops.getEmployeeDashboard();
    }

    // ---- EXTERNAL INTEGRATION API ----
    @GetMapping("/api/v1/integration/workflows")
    public PagedResult<WorkflowDefDto> discoverWorkflows() {
        return design.listWorkflows(1, 50, "PUBLISHED");
    }

    @PostMapping("/api/v1/integration/workflows/start")
    public ResponseEntity<WorkflowInstanceDto> integrationStart(@RequestBody StartWorkflowRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exec.startWorkflow(req));
    }

    @GetMapping("/api/v1/integration/workflow-instances/{id}")
    public WorkflowInstanceDto integrationGet(@PathVariable Long id) {
        return exec.getWorkflowInstance(id);
    }

    @PostMapping("/api/v1/integration/workflow-instances/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkflowInstanceDto integrationCancel(@PathVariable Long id, @RequestBody CancelWorkflowRequest req) {
        return exec.cancelWorkflow(id, req);
    }
}
