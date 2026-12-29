package com.awe.controller;

import com.awe.dto.DtoModels.*;
import com.awe.service.WorkflowDesignService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class WorkflowDesignControllers {
    private final WorkflowDesignService design;

    public WorkflowDesignControllers(WorkflowDesignService design) {
        this.design = design;
    }

    @GetMapping("/activities")
    public PagedResult<ActivityDefDto> listActivities(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int pageSize,
        @RequestParam(required = false) Long moduleId
    ) {
        return design.listActivities(page, pageSize, moduleId);
    }

    @PostMapping("/activities")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ActivityDefDto> createActivity(@RequestBody CreateActivityDefRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(design.createActivity(req));
    }

    @PutMapping("/activities/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ActivityDefDto updateActivity(@PathVariable Long id, @RequestBody UpdateActivityDefRequest req) {
        return design.updateActivity(id, req);
    }

    @PostMapping("/activities/{id}/new-version")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ActivityDefDto> newVersion(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(design.createNewVersion(id));
    }

    @PatchMapping("/activities/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ActivityDefDto setActive(@PathVariable Long id, @RequestBody SetActiveRequest req) {
        return design.setActivityActive(id, Boolean.TRUE.equals(req.isActive()));
    }

    @DeleteMapping("/activities/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteActivity(@PathVariable Long id) {
        design.deleteActivity(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/workflows")
    public PagedResult<WorkflowDefDto> listWorkflows(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int pageSize,
        @RequestParam(required = false) String status
    ) {
        return design.listWorkflows(page, pageSize, status);
    }

    @GetMapping("/workflows/{id}")
    public WorkflowDefDto getWorkflow(@PathVariable Long id) {
        return design.getWorkflow(id);
    }

    @PostMapping("/workflows")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkflowDefDto> createWorkflow(@RequestBody CreateWorkflowDefRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(design.createWorkflow(req));
    }

    @PutMapping("/workflows/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkflowDefDto updateWorkflow(@PathVariable Long id, @RequestBody UpdateWorkflowDefRequest req) {
        return design.updateWorkflow(id, req);
    }

    @DeleteMapping("/workflows/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteWorkflow(@PathVariable Long id) {
        design.deleteWorkflow(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/workflows/{id}/steps")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkflowDefDto configureSteps(@PathVariable Long id, @RequestBody ConfigureWorkflowStepsRequest req) {
        return design.configureSteps(id, req);
    }

    @PostMapping("/workflows/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkflowDefDto publish(@PathVariable Long id) {
        return design.publishWorkflow(id);
    }

    @PostMapping("/workflows/{id}/retire")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkflowDefDto retire(@PathVariable Long id) {
        return design.retireWorkflow(id);
    }
}
