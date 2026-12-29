package com.awe.service;

import com.awe.common.exception.AweException;
import com.awe.domain.constants.AweConstants.*;
import com.awe.domain.entity.activity.ActivityDef;
import com.awe.domain.entity.identity.CompanyModule;
import com.awe.domain.entity.workflow.WorkflowDef;
import com.awe.domain.entity.workflow.WorkflowStep;
import com.awe.dto.DtoModels.*;
import com.awe.repository.*;
import com.awe.security.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

@Service
public class WorkflowDesignService {
    private final ActivityDefRepository activityRepo;
    private final WorkflowDefRepository workflowRepo;
    private final WorkflowStepRepository stepRepo;
    private final WorkflowInstanceRepository wfInstanceRepo;
    private final CompanyModuleRepository moduleRepo;
    private final AuditService audit;

    public WorkflowDesignService(ActivityDefRepository activityRepo, WorkflowDefRepository workflowRepo,
                                 WorkflowStepRepository stepRepo, WorkflowInstanceRepository wfInstanceRepo,
                                 CompanyModuleRepository moduleRepo, AuditService audit) {
        this.activityRepo = activityRepo;
        this.workflowRepo = workflowRepo;
        this.stepRepo = stepRepo;
        this.wfInstanceRepo = wfInstanceRepo;
        this.moduleRepo = moduleRepo;
        this.audit = audit;
    }

    private Long requireTenantId() {
        Long id = TenantContext.getTenantId();
        if (id == null) throw AweException.forbidden("Tenant context is required.");
        return id;
    }

    private Long requireUserId() {
        Long id = TenantContext.getUserId();
        if (id == null) throw AweException.forbidden("Authenticated user is required.");
        return id;
    }

    @Transactional(readOnly = true)
    public PagedResult<ActivityDefDto> listActivities(int page, int pageSize, Long moduleId) {
        Long tid = requireTenantId();
        var pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)), Sort.by("id").descending());
        var pg = moduleId != null
            ? activityRepo.findByTenantIdAndModuleId(tid, moduleId, pageable)
            : activityRepo.findByTenantId(tid, pageable);
        Map<Long, String> modNames = new HashMap<>();
        moduleRepo.findByTenantId(tid).forEach(m -> modNames.put(m.getId(), m.getName()));
        List<ActivityDefDto> items = pg.getContent().stream()
            .map(a -> toActivityDto(a, modNames.getOrDefault(a.getModuleId(), "")))
            .toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    @Transactional
    public ActivityDefDto createActivity(CreateActivityDefRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.moduleId() == null || req.name() == null || req.name().isBlank())
            throw AweException.badRequest("moduleId and name are required.");
        CompanyModule mod = moduleRepo.findByTenantIdAndId(tid, req.moduleId())
            .orElseThrow(() -> AweException.notFound("CompanyModule", req.moduleId()));
        String type = req.activityType() != null ? req.activityType().toUpperCase() : ActivityTypes.STANDARD;
        if (ActivityTypes.STANDARD.equals(type) && (req.slaDurationMinutes() == null || req.slaDurationMinutes() <= 0))
            throw AweException.badRequest("STANDARD activities require a positive sla_duration_minutes.");
        if (ActivityTypes.TIMER.equals(type) && (req.timerDurationMinutes() == null || req.timerDurationMinutes() <= 0))
            throw AweException.badRequest("TIMER activities require a positive timer_duration_minutes.");

        int version = req.version() != null && req.version() > 0 ? req.version() : 1;
        String baseCode = (req.code() != null && !req.code().isBlank())
            ? req.code().trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_")
            : (mod.getCode() + "_" + req.name().trim().toUpperCase()).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
        String finalCode = baseCode;
        int suffix = 2;
        while (activityRepo.existsByTenantIdAndModuleIdAndCodeIgnoreCaseAndVersion(tid, mod.getId(), finalCode, version)) {
            finalCode = baseCode + "_" + suffix++;
        }

        ActivityDef a = new ActivityDef();
        a.setTenantId(tid);
        a.setModuleId(mod.getId());
        a.setCode(finalCode);
        a.setVersion(version);
        a.setName(req.name().trim());
        a.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        a.setActivityType(type);
        a.setSlaDurationMinutes(ActivityTypes.STANDARD.equals(type) ? req.slaDurationMinutes() : null);
        a.setTimerDurationMinutes(ActivityTypes.TIMER.equals(type) ? req.timerDurationMinutes() : null);
        a.setAllowPause(ActivityTypes.TIMER.equals(type) && Boolean.TRUE.equals(req.allowPause()));
        a.setIsActive(true);
        a.setCreatedBy(uid);
        activityRepo.save(a);

        audit.record(tid, "activity_defs", a.getId(), AuditActions.INSERT, AuditEvents.CONFIG_CHANGE,
            null, Map.of("code", a.getCode(), "version", a.getVersion(), "type", a.getActivityType()), uid, "Activity created");
        return toActivityDto(a, mod.getName());
    }

    @Transactional
    public ActivityDefDto updateActivity(Long id, UpdateActivityDefRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.name() == null || req.name().isBlank())
            throw AweException.badRequest("Activity Name is required.");
        ActivityDef a = activityRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityDef", id));
        boolean isFrozen = isActivityFrozen(tid, id);

        if (ActivityTypes.STANDARD.equals(a.getActivityType())) {
            if (req.slaDurationMinutes() == null || req.slaDurationMinutes() <= 0)
                throw AweException.badRequest("STANDARD activities require a positive sla_duration_minutes.");
            if (isFrozen && !Objects.equals(req.slaDurationMinutes(), a.getSlaDurationMinutes()))
                throw AweException.conflict("This activity is used by a published workflow. Create a New Version to change its SLA duration.");
        } else {
            if (req.timerDurationMinutes() == null || req.timerDurationMinutes() <= 0)
                throw AweException.badRequest("TIMER activities require a positive timer_duration_minutes.");
            boolean newAllowPause = Boolean.TRUE.equals(req.allowPause());
            if (isFrozen && (!Objects.equals(req.timerDurationMinutes(), a.getTimerDurationMinutes()) || newAllowPause != Boolean.TRUE.equals(a.getAllowPause())))
                throw AweException.conflict("This activity is used by a published workflow. Create a New Version to change timer rules.");
        }

        int newVer = req.version() != null ? req.version() : a.getVersion();
        if (newVer <= 0) throw AweException.badRequest("Version must be a positive integer.");
        if (newVer != a.getVersion()) {
            if (isFrozen)
                throw AweException.conflict("Cannot change version of an activity used by a published workflow.");
            if (activityRepo.existsByTenantIdAndIdNotAndModuleIdAndCodeAndVersion(tid, id, a.getModuleId(), a.getCode(), newVer))
                throw AweException.conflict("Activity '" + a.getCode() + "' version " + newVer + " already exists.");
        }

        a.setName(req.name().trim());
        a.setVersion(newVer);
        a.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        a.setSlaDurationMinutes(ActivityTypes.STANDARD.equals(a.getActivityType()) ? req.slaDurationMinutes() : null);
        a.setTimerDurationMinutes(ActivityTypes.TIMER.equals(a.getActivityType()) ? req.timerDurationMinutes() : null);
        a.setAllowPause(ActivityTypes.TIMER.equals(a.getActivityType()) && Boolean.TRUE.equals(req.allowPause()));
        if (req.isActive() != null) a.setIsActive(req.isActive());
        activityRepo.save(a);

        audit.record(tid, "activity_defs", a.getId(), AuditActions.UPDATE, AuditEvents.CONFIG_CHANGE,
            null, Map.of("name", a.getName(), "version", a.getVersion()), uid, "Activity updated");
        String modName = moduleRepo.findByTenantIdAndId(tid, a.getModuleId()).map(CompanyModule::getName).orElse("");
        return toActivityDto(a, modName);
    }

    @Transactional
    public ActivityDefDto createNewVersion(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityDef src = activityRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityDef", id));
        int nextVer = activityRepo.findByTenantIdAndModuleIdAndCode(tid, src.getModuleId(), src.getCode())
            .stream().mapToInt(ActivityDef::getVersion).max().orElse(src.getVersion()) + 1;

        ActivityDef clone = new ActivityDef();
        clone.setTenantId(tid);
        clone.setModuleId(src.getModuleId());
        clone.setCode(src.getCode());
        clone.setVersion(nextVer);
        clone.setName(src.getName());
        clone.setDescription(src.getDescription());
        clone.setActivityType(src.getActivityType());
        clone.setSlaDurationMinutes(src.getSlaDurationMinutes());
        clone.setTimerDurationMinutes(src.getTimerDurationMinutes());
        clone.setAllowPause(src.getAllowPause());
        clone.setIsActive(true);
        clone.setCreatedBy(uid);
        activityRepo.save(clone);

        audit.record(tid, "activity_defs", clone.getId(), AuditActions.INSERT, AuditEvents.CONFIG_CHANGE,
            null, Map.of("sourceId", src.getId(), "code", clone.getCode(), "version", nextVer), uid, "New activity version created");
        String modName = moduleRepo.findByTenantIdAndId(tid, clone.getModuleId()).map(CompanyModule::getName).orElse("");
        return toActivityDto(clone, modName);
    }

    @Transactional
    public ActivityDefDto setActivityActive(Long id, boolean isActive) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityDef a = activityRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("ActivityDef", id));
        a.setIsActive(isActive);
        activityRepo.save(a);
        audit.record(tid, "activity_defs", a.getId(), AuditActions.UPDATE, AuditEvents.CONFIG_CHANGE,
            null, Map.of("isActive", isActive), uid, "Activity status toggled");
        String modName = moduleRepo.findByTenantIdAndId(tid, a.getModuleId()).map(CompanyModule::getName).orElse("");
        return toActivityDto(a, modName);
    }

    @Transactional
    public void deleteActivity(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityDef a = activityRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("ActivityDef", id));
        if (stepRepo.existsByTenantIdAndActivityDefId(tid, id))
            throw AweException.conflict("Cannot delete this activity because it is used in one or more workflow steps.");
        activityRepo.delete(a);
        audit.record(tid, "activity_defs", id, AuditActions.DELETE, AuditEvents.CONFIG_CHANGE,
            Map.of("code", a.getCode(), "version", a.getVersion()), null, uid, "Deleted unused activity");
    }

    @Transactional(readOnly = true)
    public PagedResult<WorkflowDefDto> listWorkflows(int page, int pageSize, String status) {
        Long tid = requireTenantId();
        var pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)), Sort.by("id").descending());
        var pg = (status != null && !status.isBlank())
            ? workflowRepo.findByTenantIdAndStatus(tid, status.trim().toUpperCase(), pageable)
            : workflowRepo.findByTenantId(tid, pageable);
        List<WorkflowDefDto> items = pg.getContent().stream().map(w -> toWorkflowDto(tid, w)).toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    @Transactional(readOnly = true)
    public WorkflowDefDto getWorkflow(Long id) {
        Long tid = requireTenantId();
        WorkflowDef w = workflowRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("WorkflowDef", id));
        return toWorkflowDto(tid, w);
    }

    @Transactional
    public WorkflowDefDto createWorkflow(CreateWorkflowDefRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.moduleId() == null || req.name() == null || req.name().isBlank())
            throw AweException.badRequest("moduleId and name are required.");
        CompanyModule mod = moduleRepo.findByTenantIdAndId(tid, req.moduleId())
            .orElseThrow(() -> AweException.notFound("CompanyModule", req.moduleId()));
        int ver = req.version() != null && req.version() > 0 ? req.version() : 1;
        String baseCode = (req.code() != null && !req.code().isBlank())
            ? req.code().trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_")
            : (mod.getCode() + "_" + req.name().trim().toUpperCase()).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
        String finalCode = baseCode;
        int suffix = 2;
        while (workflowRepo.existsByTenantIdAndModuleIdAndCodeIgnoreCaseAndVersion(tid, mod.getId(), finalCode, ver)) {
            finalCode = baseCode + "_" + suffix++;
        }

        WorkflowDef w = new WorkflowDef();
        w.setTenantId(tid);
        w.setModuleId(mod.getId());
        w.setCode(finalCode);
        w.setVersion(ver);
        w.setName(req.name().trim());
        w.setDescription(req.description());
        w.setStatus(WorkflowDefStatuses.DRAFT);
        w.setCreatedBy(uid);
        workflowRepo.save(w);
        audit.record(tid, "workflow_defs", w.getId(), AuditActions.INSERT, AuditEvents.WORKFLOW_CHANGE,
            null, Map.of("code", w.getCode(), "name", w.getName()), uid, "Draft workflow created");
        return toWorkflowDto(tid, w);
    }

    @Transactional
    public WorkflowDefDto updateWorkflow(Long id, UpdateWorkflowDefRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        WorkflowDef w = workflowRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("WorkflowDef", id));
        if (!WorkflowDefStatuses.DRAFT.equals(w.getStatus()))
            throw AweException.conflict("Only DRAFT workflows can be updated.");
        if (req.name() == null || req.name().isBlank())
            throw AweException.badRequest("Workflow Name is required.");
        w.setName(req.name().trim());
        w.setDescription(req.description());
        workflowRepo.save(w);
        audit.record(tid, "workflow_defs", w.getId(), AuditActions.UPDATE, AuditEvents.WORKFLOW_CHANGE,
            null, Map.of("name", w.getName()), uid, "Draft workflow updated");
        return toWorkflowDto(tid, w);
    }

    @Transactional
    public void deleteWorkflow(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        WorkflowDef w = workflowRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("WorkflowDef", id));
        if (!WorkflowDefStatuses.DRAFT.equals(w.getStatus()))
            throw AweException.conflict("Only DRAFT workflows can be deleted.");
        if (wfInstanceRepo.existsByTenantIdAndWorkflowDefId(tid, id))
            throw AweException.conflict("Cannot delete a workflow that has existing runs.");
        stepRepo.deleteByTenantIdAndWorkflowDefId(tid, id);
        workflowRepo.delete(w);
        audit.record(tid, "workflow_defs", id, AuditActions.DELETE, AuditEvents.WORKFLOW_CHANGE,
            Map.of("code", w.getCode()), null, uid, "Draft workflow deleted");
    }

    @Transactional
    public WorkflowDefDto configureSteps(Long id, ConfigureWorkflowStepsRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        WorkflowDef w = workflowRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("WorkflowDef", id));
        if (!WorkflowDefStatuses.DRAFT.equals(w.getStatus()))
            throw AweException.conflict("Steps can only be modified on DRAFT workflows.");
        List<WorkflowStepInput> inputs = req.steps();
        if (inputs == null || inputs.isEmpty())
            throw AweException.badRequest("At least one step is required.");

        long startCount = inputs.stream().filter(s -> Boolean.TRUE.equals(s.isStart())).count();
        long endCount = inputs.stream().filter(s -> Boolean.TRUE.equals(s.isEnd())).count();
        if (startCount != 1) throw AweException.badRequest("Workflow must have exactly ONE start step.");
        if (endCount != 1) throw AweException.badRequest("Workflow must have exactly ONE end step.");

        Set<Long> seenAct = new HashSet<>();
        for (WorkflowStepInput s : inputs) {
            if (!seenAct.add(s.activityDefId()))
                throw AweException.conflict("Duplicate activity detected in workflow steps. Each activity can only appear once.");
            ActivityDef act = activityRepo.findByTenantIdAndId(tid, s.activityDefId())
                .orElseThrow(() -> AweException.notFound("ActivityDef", s.activityDefId()));
            if (!Objects.equals(act.getModuleId(), w.getModuleId()))
                throw AweException.badRequest("Activity '" + act.getName() + "' belongs to a different module.");
        }

        // Replace steps end-to-start to satisfy PostgreSQL chk_workflow_steps_end_next
        stepRepo.deleteByTenantIdAndWorkflowDefId(tid, id);
        stepRepo.flush();

        Map<String, WorkflowStepInput> byCode = new HashMap<>();
        inputs.forEach(s -> byCode.put(s.stepCode(), s));
        WorkflowStepInput start = inputs.stream().filter(s -> Boolean.TRUE.equals(s.isStart())).findFirst().orElseThrow();

        List<WorkflowStepInput> ordered = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        WorkflowStepInput cur = start;
        while (cur != null) {
            if (!visited.add(cur.stepCode()))
                throw AweException.badRequest("Circular reference detected in workflow steps.");
            ordered.add(cur);
            cur = (cur.nextStepCode() != null && !cur.nextStepCode().isBlank()) ? byCode.get(cur.nextStepCode()) : null;
        }
        if (ordered.size() != inputs.size())
            throw AweException.badRequest("Disconnected steps detected. All steps must form a single linear chain.");

        Long nextId = null;
        for (int i = ordered.size() - 1; i >= 0; i--) {
            WorkflowStepInput in = ordered.get(i);
            WorkflowStep step = new WorkflowStep();
            step.setTenantId(tid);
            step.setWorkflowDefId(id);
            step.setModuleId(w.getModuleId());
            step.setActivityDefId(in.activityDefId());
            step.setStepCode(in.stepCode());
            step.setIsStart(Boolean.TRUE.equals(in.isStart()));
            step.setIsEnd(Boolean.TRUE.equals(in.isEnd()));
            step.setNextStepId(nextId);
            stepRepo.save(step);
            nextId = step.getId();
        }

        audit.record(tid, "workflow_steps", id, AuditActions.UPDATE, AuditEvents.WORKFLOW_CHANGE,
            null, Map.of("stepCount", ordered.size()), uid, "Configured linear workflow steps");
        return toWorkflowDto(tid, w);
    }

    @Transactional
    public WorkflowDefDto publishWorkflow(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        WorkflowDef w = workflowRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("WorkflowDef", id));
        if (!WorkflowDefStatuses.DRAFT.equals(w.getStatus()))
            throw AweException.conflict("Only DRAFT workflows can be published.");
        List<WorkflowStep> steps = stepRepo.findByTenantIdAndWorkflowDefId(tid, id);
        if (steps.isEmpty()) throw AweException.badRequest("Add at least one step before publishing.");
        w.setStatus(WorkflowDefStatuses.PUBLISHED);
        w.setPublishedBy(uid);
        w.setPublishedAt(OffsetDateTime.now());
        workflowRepo.save(w);
        audit.record(tid, "workflow_defs", id, AuditActions.UPDATE, AuditEvents.WORKFLOW_CHANGE,
            Map.of("status", "DRAFT"), Map.of("status", "PUBLISHED"), uid, "Workflow published");
        return toWorkflowDto(tid, w);
    }

    @Transactional
    public WorkflowDefDto retireWorkflow(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        WorkflowDef w = workflowRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("WorkflowDef", id));
        w.setStatus(WorkflowDefStatuses.RETIRED);
        workflowRepo.save(w);
        audit.record(tid, "workflow_defs", id, AuditActions.UPDATE, AuditEvents.WORKFLOW_CHANGE,
            null, Map.of("status", "RETIRED"), uid, "Workflow retired");
        return toWorkflowDto(tid, w);
    }

    private boolean isActivityFrozen(Long tid, Long activityDefId) {
        List<WorkflowDef> frozenDefs = new ArrayList<>();
        frozenDefs.addAll(workflowRepo.findByTenantIdAndStatus(tid, WorkflowDefStatuses.PUBLISHED, PageRequest.of(0, 500)).getContent());
        frozenDefs.addAll(workflowRepo.findByTenantIdAndStatus(tid, WorkflowDefStatuses.RETIRED, PageRequest.of(0, 500)).getContent());
        for (WorkflowDef def : frozenDefs) {
            boolean used = stepRepo.findByTenantIdAndWorkflowDefId(tid, def.getId()).stream()
                .anyMatch(s -> Objects.equals(s.getActivityDefId(), activityDefId));
            if (used) return true;
        }
        return false;
    }

    private ActivityDefDto toActivityDto(ActivityDef a, String moduleName) {
        return new ActivityDefDto(a.getId(), a.getTenantId(), a.getModuleId(), moduleName, a.getCode(), a.getVersion(),
            a.getName(), a.getDescription(), a.getActivityType(), a.getSlaDurationMinutes(), a.getTimerDurationMinutes(),
            a.getAllowPause(), a.getIsActive(), a.getCreatedBy(), a.getCreatedAt());
    }

    private WorkflowDefDto toWorkflowDto(Long tid, WorkflowDef w) {
        String modName = moduleRepo.findByTenantIdAndId(tid, w.getModuleId()).map(CompanyModule::getName).orElse("");
        List<WorkflowStep> rawSteps = stepRepo.findByTenantIdAndWorkflowDefId(tid, w.getId());
        List<WorkflowStep> ordered = orderSteps(rawSteps);
        List<WorkflowStepDto> stepDtos = ordered.stream().map(s -> {
            ActivityDef a = activityRepo.findByTenantIdAndId(tid, s.getActivityDefId()).orElse(null);
            return new WorkflowStepDto(s.getId(), s.getTenantId(), s.getWorkflowDefId(), s.getActivityDefId(),
                a != null ? a.getName() : "", a != null ? a.getActivityType() : "",
                s.getStepCode(), s.getIsStart(), s.getIsEnd(), s.getNextStepId(), s.getModuleId(), s.getCreatedAt());
        }).toList();
        return new WorkflowDefDto(w.getId(), w.getTenantId(), w.getModuleId(), modName, w.getCode(), w.getVersion(),
            w.getName(), w.getDescription(), w.getStatus(), w.getCreatedBy(), w.getPublishedBy(), w.getPublishedAt(),
            w.getCreatedAt(), stepDtos);
    }

    public List<WorkflowStep> orderSteps(List<WorkflowStep> steps) {
        if (steps.isEmpty()) return steps;
        Map<Long, WorkflowStep> byId = new HashMap<>();
        steps.forEach(s -> byId.put(s.getId(), s));
        WorkflowStep start = steps.stream().filter(s -> Boolean.TRUE.equals(s.getIsStart())).findFirst().orElse(steps.get(0));
        List<WorkflowStep> result = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        WorkflowStep cur = start;
        while (cur != null && seen.add(cur.getId())) {
            result.add(cur);
            cur = cur.getNextStepId() != null ? byId.get(cur.getNextStepId()) : null;
        }
        return result;
    }
}
