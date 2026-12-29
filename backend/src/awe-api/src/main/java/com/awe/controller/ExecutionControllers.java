package com.awe.controller;

import com.awe.dto.DtoModels.*;
import com.awe.service.ExecutionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ExecutionControllers {
    private final ExecutionService exec;

    public ExecutionControllers(ExecutionService exec) {
        this.exec = exec;
    }

    @GetMapping("/workflow-instances")
    public PagedResult<WorkflowInstanceDto> listWorkflowInstances(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int pageSize,
        @RequestParam(required = false) String status
    ) {
        return exec.listWorkflowInstances(page, pageSize, status);
    }

    @GetMapping("/workflow-instances/{id}")
    public WorkflowInstanceDto getWorkflowInstance(@PathVariable Long id) {
        return exec.getWorkflowInstance(id);
    }

    @PostMapping("/workflow-instances")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkflowInstanceDto> startWorkflow(@RequestBody StartWorkflowRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exec.startWorkflow(req));
    }

    @PostMapping("/workflow-instances/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkflowInstanceDto cancelWorkflow(@PathVariable Long id, @RequestBody CancelWorkflowRequest req) {
        return exec.cancelWorkflow(id, req);
    }

    @PostMapping("/workflow-instances/{id}/reorder-upcoming")
    @PreAuthorize("hasRole('ADMIN')")
    public SequenceChangeDto reorderUpcoming(@PathVariable Long id, @RequestBody ReorderUpcomingRequest req) {
        return exec.reorderUpcoming(id, req);
    }

    @GetMapping("/workflow-instances/{id}/sequence-changes")
    public List<SequenceChangeDto> sequenceChanges(@PathVariable Long id) {
        return exec.getSequenceChanges(id);
    }

    @GetMapping("/activity-instances/mine")
    public List<ActivityInstanceDto> myActivities(@RequestParam(required = false) String status) {
        return exec.getMyActivities(status);
    }

    @GetMapping("/activity-instances/pending-reviews")
    @PreAuthorize("hasAnyRole('ADMIN','TEAM_LEAD','MANAGER')")
    public List<ActivityInstanceDto> pendingReviews() {
        return exec.getPendingReviews();
    }

    @PostMapping("/activity-instances/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ActivityInstanceDto assign(@PathVariable Long id, @RequestBody AssignActivityRequest req) {
        return exec.assignActivity(id, req);
    }

    @PostMapping("/activity-instances/{id}/start")
    public ActivityInstanceDto start(@PathVariable Long id) {
        return exec.startActivity(id);
    }

    @GetMapping("/activity-instances/{id}/timeline")
    public List<ActivityUpdateDto> timeline(@PathVariable Long id) {
        return exec.getTimeline(id);
    }

    @PostMapping("/activity-instances/{id}/progress")
    public ActivityUpdateDto progress(@PathVariable Long id, @RequestBody AddProgressUpdateRequest req) {
        return exec.addProgress(id, req);
    }

    @PostMapping("/activity-instances/{id}/blockers")
    public ActivityUpdateDto reportBlocker(@PathVariable Long id, @RequestBody ReportBlockerRequest req) {
        return exec.reportBlocker(id, req);
    }

    @PostMapping("/activity-instances/{id}/blockers/{updateId}/resolve")
    public ActivityUpdateDto resolveBlocker(@PathVariable Long id, @PathVariable Long updateId, @RequestBody ResolveBlockerRequest req) {
        return exec.resolveBlocker(id, updateId, req);
    }

    @GetMapping("/activity-instances/{id}/reviews")
    public List<ActivityReviewDto> reviews(@PathVariable Long id) {
        return exec.getReviews(id);
    }

    @PostMapping("/activity-instances/{id}/reviews")
    public ActivityReviewDto submitReview(@PathVariable Long id, @RequestBody SubmitReviewRequest req) {
        return exec.submitReview(id, req);
    }

    @PostMapping("/activity-instances/{id}/reviews/{reviewId}/decision")
    @PreAuthorize("hasAnyRole('ADMIN','TEAM_LEAD','MANAGER')")
    public ActivityReviewDto decideReview(@PathVariable Long id, @PathVariable Long reviewId, @RequestBody ReviewDecisionRequest req) {
        return exec.decideReview(id, reviewId, req);
    }

    @PostMapping("/activity-instances/{id}/confirm-completion")
    public ActivityInstanceDto confirmCompletion(@PathVariable Long id) {
        return exec.confirmCompletion(id);
    }
}
