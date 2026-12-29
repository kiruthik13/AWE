package com.awe.service;

import com.awe.common.exception.AweException;
import com.awe.domain.constants.AweConstants.*;
import com.awe.domain.entity.activity.*;
import com.awe.domain.entity.identity.User;
import com.awe.domain.entity.notification.Notification;
import com.awe.domain.entity.workflow.*;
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
public class ExecutionService {
    private final WorkflowDefRepository wfDefRepo;
    private final WorkflowStepRepository stepRepo;
    private final WorkflowInstanceRepository wfInstRepo;
    private final ActivityDefRepository actDefRepo;
    private final ActivityInstanceRepository actInstRepo;
    private final ActivityUpdateRepository updateRepo;
    private final ActivityReviewRepository reviewRepo;
    private final SequenceChangeRepository seqRepo;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final UserRoleRepository userRoleRepo;
    private final NotificationRepository notifRepo;
    private final WorkflowDesignService designService;
    private final AuditService audit;

    public ExecutionService(WorkflowDefRepository wfDefRepo, WorkflowStepRepository stepRepo,
                            WorkflowInstanceRepository wfInstRepo, ActivityDefRepository actDefRepo,
                            ActivityInstanceRepository actInstRepo, ActivityUpdateRepository updateRepo,
                            ActivityReviewRepository reviewRepo, SequenceChangeRepository seqRepo,
                            UserRepository userRepo, RoleRepository roleRepo,
                            UserRoleRepository userRoleRepo, NotificationRepository notifRepo,
                            WorkflowDesignService designService, AuditService audit) {
        this.wfDefRepo = wfDefRepo;
        this.stepRepo = stepRepo;
        this.wfInstRepo = wfInstRepo;
        this.actDefRepo = actDefRepo;
        this.actInstRepo = actInstRepo;
        this.updateRepo = updateRepo;
        this.reviewRepo = reviewRepo;
        this.seqRepo = seqRepo;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.userRoleRepo = userRoleRepo;
        this.notifRepo = notifRepo;
        this.designService = designService;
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

    @Transactional
    public WorkflowInstanceDto startWorkflow(StartWorkflowRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.workflowDefId() == null || req.businessRef() == null || req.businessRef().isBlank())
            throw AweException.badRequest("workflowDefId and businessRef are required.");
        String reqKey = (req.requestKey() != null && !req.requestKey().isBlank())
            ? req.requestKey().trim() : "req-" + System.currentTimeMillis();

        Optional<WorkflowInstance> existing = wfInstRepo.findByTenantIdAndRequestKey(tid, reqKey);
        if (existing.isPresent()) return toWorkflowInstanceDto(tid, existing.get());

        WorkflowDef def = wfDefRepo.findByTenantIdAndId(tid, req.workflowDefId())
            .orElseThrow(() -> AweException.notFound("WorkflowDef", req.workflowDefId()));
        if (!WorkflowDefStatuses.PUBLISHED.equals(def.getStatus()))
            throw AweException.conflict("Only PUBLISHED workflows can be started.");

        List<WorkflowStep> steps = designService.orderSteps(stepRepo.findByTenantIdAndWorkflowDefId(tid, def.getId()));
        if (steps.isEmpty()) throw AweException.conflict("Workflow has no steps.");

        WorkflowInstance inst = new WorkflowInstance();
        inst.setTenantId(tid);
        inst.setWorkflowDefId(def.getId());
        inst.setBusinessRef(req.businessRef().trim());
        inst.setRequestKey(reqKey);
        inst.setStatus(WorkflowInstanceStatuses.RUNNING);
        inst.setPublishedBy(uid);
        inst.setStartedAt(OffsetDateTime.now());
        wfInstRepo.save(inst);

        short prio = req.defaultPriority() != null ? req.defaultPriority() : 2;
        for (int i = 0; i < steps.size(); i++) {
            WorkflowStep s = steps.get(i);
            Long assigneeId = req.stepAssignments() != null ? req.stepAssignments().get(s.getStepCode()) : null;
            ActivityInstance ai = new ActivityInstance();
            ai.setTenantId(tid);
            ai.setWorkflowInstanceId(inst.getId());
            ai.setWorkflowDefId(def.getId());
            ai.setStepId(s.getId());
            ai.setRunPosition(i + 1);
            ai.setStatus(i == 0 ? ActivityStatuses.READY : ActivityStatuses.UPCOMING);
            ai.setAssigneeId(assigneeId);
            ai.setAssignedBy(assigneeId != null ? uid : null);
            ai.setPriority(prio);
            actInstRepo.save(ai);

            if (i == 0 && assigneeId != null) {
                queueInApp(tid, assigneeId, ai.getId(), null, "ACTIVITY_ASSIGNED",
                    "wf-" + inst.getId() + "-step-" + s.getId() + "-assign",
                    "Activity Ready: " + inst.getBusinessRef(),
                    "Step " + s.getStepCode() + " is ready for you to start.");
            }
        }

        audit.record(tid, "workflow_instances", inst.getId(), AuditActions.INSERT, AuditEvents.WORKFLOW_CHANGE,
            null, Map.of("businessRef", inst.getBusinessRef(), "requestKey", reqKey), uid, "Workflow started");
        return toWorkflowInstanceDto(tid, inst);
    }

    @Transactional(readOnly = true)
    public PagedResult<WorkflowInstanceDto> listWorkflowInstances(int page, int pageSize, String status) {
        Long tid = requireTenantId();
        var pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, Math.min(pageSize, 200)), Sort.by("id").descending());
        var pg = (status != null && !status.isBlank())
            ? wfInstRepo.findByTenantIdAndStatus(tid, status.trim().toUpperCase(), pageable)
            : wfInstRepo.findByTenantId(tid, pageable);
        List<WorkflowInstanceDto> items = pg.getContent().stream().map(w -> toWorkflowInstanceDto(tid, w)).toList();
        return new PagedResult<>(items, pg.getTotalElements(), page, pageSize);
    }

    @Transactional(readOnly = true)
    public WorkflowInstanceDto getWorkflowInstance(Long id) {
        Long tid = requireTenantId();
        WorkflowInstance inst = wfInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("WorkflowInstance", id));
        return toWorkflowInstanceDto(tid, inst);
    }

    @Transactional
    public WorkflowInstanceDto cancelWorkflow(Long id, CancelWorkflowRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        WorkflowInstance inst = wfInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("WorkflowInstance", id));
        if (!WorkflowInstanceStatuses.RUNNING.equals(inst.getStatus()))
            throw AweException.conflict("Only RUNNING workflows can be cancelled.");
        OffsetDateTime now = OffsetDateTime.now();
        inst.setStatus(WorkflowInstanceStatuses.CANCELLED);
        inst.setCancellationReason(req.reason() != null ? req.reason().trim() : "Cancelled by administrator");
        inst.setCancelledBy(uid);
        inst.setEndedAt(now);
        wfInstRepo.save(inst);

        for (ActivityInstance ai : actInstRepo.findByTenantIdAndWorkflowInstanceIdOrderByRunPositionAsc(tid, id)) {
            if (!ActivityStatuses.COMPLETED.equals(ai.getStatus()) && !ActivityStatuses.CANCELLED.equals(ai.getStatus())) {
                ai.setStatus(ActivityStatuses.CANCELLED);
                ai.setUpdatedAt(now);
                actInstRepo.save(ai);
            }
        }
        audit.record(tid, "workflow_instances", id, AuditActions.UPDATE, AuditEvents.CANCELLATION,
            Map.of("status", "RUNNING"), Map.of("status", "CANCELLED", "reason", inst.getCancellationReason()), uid, inst.getCancellationReason());
        return toWorkflowInstanceDto(tid, inst);
    }

    @Transactional(readOnly = true)
    public List<ActivityInstanceDto> getMyActivities(String status) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        List<ActivityInstance> rows = (status != null && !status.isBlank())
            ? actInstRepo.findByTenantIdAndAssigneeIdAndStatusOrderByIdDesc(tid, uid, status.toUpperCase())
            : actInstRepo.findByTenantIdAndAssigneeIdOrderByIdDesc(tid, uid);
        return rows.stream().map(a -> toActivityInstanceDto(tid, a)).toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityInstanceDto> getPendingReviews() {
        Long tid = requireTenantId();
        return actInstRepo.findByTenantIdAndStatus(tid, ActivityStatuses.IN_REVIEW)
            .stream().map(a -> toActivityInstanceDto(tid, a)).toList();
    }

    @Transactional
    public ActivityInstanceDto assignActivity(Long id, AssignActivityRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        User assignee = userRepo.findByTenantIdAndId(tid, req.assigneeId())
            .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
            .orElseThrow(() -> AweException.notFound("Active User", req.assigneeId()));
        boolean isReassign = ai.getAssigneeId() != null;
        if (Objects.equals(ai.getAssigneeId(), assignee.getId()))
            throw AweException.badRequest("Reassignment requires a different assignee.");
        Long oldAssignee = ai.getAssigneeId();
        ai.setAssigneeId(assignee.getId());
        ai.setAssignedBy(uid);
        ai.setUpdatedAt(OffsetDateTime.now());
        actInstRepo.save(ai);

        audit.record(tid, "activity_instances", ai.getId(), AuditActions.UPDATE,
            isReassign ? AuditEvents.REASSIGNMENT : AuditEvents.ASSIGNMENT,
            oldAssignee != null ? Map.of("assigneeId", oldAssignee) : null,
            Map.of("assigneeId", assignee.getId()), uid, req.reason());
        queueInApp(tid, assignee.getId(), ai.getId(), null, "ACTIVITY_ASSIGNED",
            "act-" + ai.getId() + "-assign-" + System.currentTimeMillis(),
            "Activity Assigned", "You have been assigned activity #" + ai.getId() + ".");
        return toActivityInstanceDto(tid, ai);
    }

    @Transactional
    public ActivityInstanceDto startActivity(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        if (!Objects.equals(ai.getAssigneeId(), uid) && !TenantContext.hasRole("ADMIN"))
            throw AweException.forbidden("Only the assigned employee (or an admin) can start this activity.");
        if (!ActivityStatuses.canTransition(ai.getStatus(), ActivityStatuses.IN_PROGRESS))
            throw AweException.conflict("Cannot start activity in status " + ai.getStatus() + ".");

        OffsetDateTime now = OffsetDateTime.now();
        WorkflowStep step = stepRepo.findByTenantIdAndId(tid, ai.getStepId()).orElseThrow();
        ActivityDef def = actDefRepo.findByTenantIdAndId(tid, step.getActivityDefId()).orElseThrow();
        ai.setStatus(ActivityStatuses.IN_PROGRESS);
        if (ai.getStartedAt() == null) ai.setStartedAt(now);
        if (ActivityTypes.STANDARD.equals(def.getActivityType()) && def.getSlaDurationMinutes() != null) {
            ai.setDueAt(now.plusMinutes(def.getSlaDurationMinutes()));
        }
        ai.setUpdatedAt(now);
        actInstRepo.save(ai);

        audit.record(tid, "activity_instances", ai.getId(), AuditActions.UPDATE, AuditEvents.STATUS_CHANGE,
            Map.of("status", "READY"), Map.of("status", "IN_PROGRESS"), uid, "Activity started");
        return toActivityInstanceDto(tid, ai);
    }

    @Transactional(readOnly = true)
    public List<ActivityUpdateDto> getTimeline(Long id) {
        Long tid = requireTenantId();
        return updateRepo.findByTenantIdAndActivityInstanceIdOrderByCreatedAtAsc(tid, id).stream()
            .map(u -> new ActivityUpdateDto(u.getId(), u.getActivityInstanceId(), u.getEmployeeId(),
                userRepo.findByTenantIdAndId(tid, u.getEmployeeId()).map(User::getDisplayName).orElse(""),
                u.getUpdateType(), u.getPercentDone(), u.getDescription(), u.getSeverity(),
                u.getResolvedBy(), u.getResolvedAt(), u.getResolution(), u.getCreatedAt()))
            .toList();
    }

    @Transactional
    public ActivityUpdateDto addProgress(Long id, AddProgressUpdateRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        if (!Objects.equals(ai.getAssigneeId(), uid))
            throw AweException.forbidden("Only the current assignee can submit progress updates.");
        if (req.percentDone() == null || req.percentDone() < 0 || req.percentDone() > 100)
            throw AweException.badRequest("percentDone must be between 0 and 100.");
        if (req.description() == null || req.description().isBlank())
            throw AweException.badRequest("Progress description is required.");

        ActivityUpdate u = new ActivityUpdate();
        u.setTenantId(tid);
        u.setActivityInstanceId(id);
        u.setEmployeeId(uid);
        u.setUpdateType(UpdateTypes.PROGRESS);
        u.setPercentDone(req.percentDone());
        u.setDescription(req.description().trim());
        updateRepo.save(u);
        return toUpdateDto(tid, u);
    }

    @Transactional
    public ActivityUpdateDto reportBlocker(Long id, ReportBlockerRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        if (!Objects.equals(ai.getAssigneeId(), uid))
            throw AweException.forbidden("Only the current assignee can report blockers.");
        if (req.description() == null || req.description().isBlank())
            throw AweException.badRequest("Blocker description is required.");

        ActivityUpdate u = new ActivityUpdate();
        u.setTenantId(tid);
        u.setActivityInstanceId(id);
        u.setEmployeeId(uid);
        u.setUpdateType(UpdateTypes.BLOCKER);
        u.setSeverity(req.severity() != null ? req.severity().toUpperCase() : "MEDIUM");
        u.setDescription(req.description().trim());
        updateRepo.save(u);
        return toUpdateDto(tid, u);
    }

    @Transactional
    public ActivityUpdateDto resolveBlocker(Long id, Long updateId, ResolveBlockerRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityUpdate u = updateRepo.findByTenantIdAndIdAndActivityInstanceId(tid, updateId, id)
            .orElseThrow(() -> AweException.notFound("ActivityUpdate", updateId));
        if (!UpdateTypes.BLOCKER.equals(u.getUpdateType()))
            throw AweException.badRequest("Only BLOCKER updates can be resolved.");
        if (u.getResolvedAt() != null)
            throw AweException.conflict("This blocker has already been resolved.");
        u.setResolvedBy(uid);
        u.setResolvedAt(OffsetDateTime.now());
        u.setResolution(req.resolution() != null ? req.resolution().trim() : "Resolved");
        updateRepo.save(u);
        return toUpdateDto(tid, u);
    }

    @Transactional(readOnly = true)
    public List<ActivityReviewDto> getReviews(Long id) {
        Long tid = requireTenantId();
        return reviewRepo.findByTenantIdAndActivityInstanceIdOrderByAttemptNoAsc(tid, id).stream()
            .map(r -> toReviewDto(tid, r)).toList();
    }

    @Transactional
    public ActivityReviewDto submitReview(Long id, SubmitReviewRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        if (!Objects.equals(ai.getAssigneeId(), uid))
            throw AweException.forbidden("Only the assigned employee can submit work for review.");
        if (!ActivityStatuses.canTransition(ai.getStatus(), ActivityStatuses.IN_REVIEW))
            throw AweException.conflict("Cannot submit for review when status is " + ai.getStatus() + ".");

        int nextAttempt = reviewRepo.findTopByTenantIdAndActivityInstanceIdOrderByAttemptNoDesc(tid, id)
            .map(r -> r.getAttemptNo() + 1).orElse(1);
        ActivityReview rev = new ActivityReview();
        rev.setTenantId(tid);
        rev.setActivityInstanceId(id);
        rev.setAttemptNo(nextAttempt);
        rev.setSubmittedBy(uid);
        rev.setSubmissionNote(req.submissionNote());
        rev.setDecision(ReviewDecisions.PENDING);
        rev.setSubmittedAt(OffsetDateTime.now());
        reviewRepo.save(rev);

        ai.setStatus(ActivityStatuses.IN_REVIEW);
        ai.setUpdatedAt(OffsetDateTime.now());
        actInstRepo.save(ai);

        int latestPct = updateRepo.findByTenantIdAndActivityInstanceIdOrderByCreatedAtAsc(tid, id).stream()
            .filter(u -> UpdateTypes.PROGRESS.equals(u.getUpdateType()) && u.getPercentDone() != null)
            .mapToInt(ActivityUpdate::getPercentDone)
            .reduce((first, second) -> second)
            .orElse(0);
        if (latestPct < 100) {
            ActivityUpdate progress = new ActivityUpdate();
            progress.setTenantId(tid);
            progress.setActivityInstanceId(id);
            progress.setEmployeeId(uid);
            progress.setUpdateType(UpdateTypes.PROGRESS);
            progress.setPercentDone(100);
            String note = req.submissionNote() != null && !req.submissionNote().isBlank()
                ? req.submissionNote().trim()
                : "Submitted for review";
            progress.setDescription(note);
            updateRepo.save(progress);
        }

        audit.record(tid, "activity_reviews", rev.getId(), AuditActions.INSERT, AuditEvents.REVIEW_DECISION,
            null, Map.of("attemptNo", nextAttempt, "decision", "PENDING"), uid, "Submitted for review");

        // Notify reviewers (ADMIN, TEAM_LEAD, MANAGER) excluding the submitter
        String submitterName = userRepo.findByTenantIdAndId(tid, uid).map(User::getDisplayName).orElse("Employee");
        String stepLabel = stepRepo.findByTenantIdAndId(tid, ai.getStepId()).map(WorkflowStep::getStepCode).orElse("Step");
        String ref = wfInstRepo.findByTenantIdAndId(tid, ai.getWorkflowInstanceId()).map(WorkflowInstance::getBusinessRef).orElse("#" + ai.getWorkflowInstanceId());
        for (Long reviewerId : findActiveUserIdsByRoleCodes(tid, List.of("ADMIN", "TEAM_LEAD", "MANAGER"))) {
            if (!Objects.equals(reviewerId, uid)) {
                sendInAppNotification(
                    tid, reviewerId, "REVIEWER", "REVIEW_SUBMITTED",
                    "review-submitted-" + rev.getId() + "-u" + reviewerId,
                    "Review Pending: " + ref + " (" + stepLabel + ")",
                    submitterName + " submitted " + stepLabel + " for review.",
                    ai.getId(), rev.getId()
                );
            }
        }

        return toReviewDto(tid, rev);
    }

    @Transactional
    public ActivityReviewDto decideReview(Long id, Long reviewId, ReviewDecisionRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        ActivityReview rev = reviewRepo.findByTenantIdAndIdAndActivityInstanceId(tid, reviewId, id)
            .orElseThrow(() -> AweException.notFound("ActivityReview", reviewId));
        if (!ReviewDecisions.PENDING.equals(rev.getDecision()))
            throw AweException.conflict("This review has already been decided.");
        if (Objects.equals(rev.getSubmittedBy(), uid))
            throw AweException.forbidden("You cannot approve or reject your own submission.");

        String decision = req.decision() != null ? req.decision().toUpperCase() : "";
        if (!ReviewDecisions.APPROVED.equals(decision) && !ReviewDecisions.REJECTED.equals(decision))
            throw AweException.badRequest("Decision must be APPROVED or REJECTED.");
        if (ReviewDecisions.REJECTED.equals(decision) && (req.remarks() == null || req.remarks().isBlank()))
            throw AweException.badRequest("Remarks are required when rejecting a submission.");

        OffsetDateTime now = OffsetDateTime.now();
        rev.setDecision(decision);
        rev.setReviewedBy(uid);
        rev.setReviewedAt(now);
        rev.setRemarks(req.remarks());
        reviewRepo.save(rev);

        ai.setStatus(ReviewDecisions.APPROVED.equals(decision) ? ActivityStatuses.APPROVED : ActivityStatuses.CHANGES_REQUESTED);
        ai.setUpdatedAt(now);
        actInstRepo.save(ai);

        audit.record(tid, "activity_reviews", rev.getId(), AuditActions.UPDATE, AuditEvents.REVIEW_DECISION,
            Map.of("decision", "PENDING"), Map.of("decision", decision), uid, req.remarks());

        // Notify the employee who submitted the work
        String reviewerName = userRepo.findByTenantIdAndId(tid, uid).map(User::getDisplayName).orElse("Reviewer");
        String stepLabel = stepRepo.findByTenantIdAndId(tid, ai.getStepId()).map(WorkflowStep::getStepCode).orElse("Step");
        String ref = wfInstRepo.findByTenantIdAndId(tid, ai.getWorkflowInstanceId()).map(WorkflowInstance::getBusinessRef).orElse("#" + ai.getWorkflowInstanceId());
        boolean approved = ReviewDecisions.APPROVED.equals(decision);
        String body = approved
            ? reviewerName + " approved " + stepLabel + " for " + ref + ". Please confirm completion to advance the workflow."
            : reviewerName + " requested changes on " + stepLabel + " for " + ref + ": " + req.remarks();
        sendInAppNotification(
            tid, rev.getSubmittedBy(), "ASSIGNEE", approved ? "REVIEW_APPROVED" : "REVIEW_REJECTED",
            "review-decided-" + rev.getId() + "-" + decision.toLowerCase(),
            (approved ? "Review Approved: " : "Changes Requested: ") + ref + " (" + stepLabel + ")",
            body, ai.getId(), rev.getId()
        );

        return toReviewDto(tid, rev);
    }

    @Transactional
    public ActivityInstanceDto confirmCompletion(Long id) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance ai = actInstRepo.findByTenantIdAndId(tid, id)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", id));
        if (!Objects.equals(ai.getAssigneeId(), uid))
            throw AweException.forbidden("Only the assigned employee can confirm completion.");
        if (!ActivityStatuses.APPROVED.equals(ai.getStatus()))
            throw AweException.conflict("Activity must be APPROVED before confirming completion.");

        OffsetDateTime now = OffsetDateTime.now();
        ai.setStatus(ActivityStatuses.COMPLETED);
        ai.setCompletedAt(now);
        ai.setConfirmedBy(uid);
        ai.setConfirmedAt(now);
        ai.setUpdatedAt(now);
        actInstRepo.save(ai);

        // Activate next UPCOMING step or complete the workflow
        List<ActivityInstance> all = actInstRepo.findByTenantIdAndWorkflowInstanceIdOrderByRunPositionAsc(tid, ai.getWorkflowInstanceId());
        Optional<ActivityInstance> next = all.stream()
            .filter(x -> ActivityStatuses.UPCOMING.equals(x.getStatus())).findFirst();
        if (next.isPresent()) {
            ActivityInstance n = next.get();
            n.setStatus(ActivityStatuses.READY);
            n.setUpdatedAt(now);
            actInstRepo.save(n);
            if (n.getAssigneeId() != null) {
                queueInApp(tid, n.getAssigneeId(), n.getId(), null, "ACTIVITY_READY",
                    "act-" + n.getId() + "-ready", "Next Activity Ready", "Your next activity is now READY to start.");
            }
        } else {
            WorkflowInstance wf = wfInstRepo.findByTenantIdAndId(tid, ai.getWorkflowInstanceId()).orElseThrow();
            wf.setStatus(WorkflowInstanceStatuses.COMPLETED);
            wf.setEndedAt(now);
            wfInstRepo.save(wf);
        }

        audit.record(tid, "activity_instances", ai.getId(), AuditActions.UPDATE, AuditEvents.STATUS_CHANGE,
            Map.of("status", "APPROVED"), Map.of("status", "COMPLETED"), uid, "Completion confirmed by employee");
        return toActivityInstanceDto(tid, ai);
    }

    @Transactional
    public SequenceChangeDto reorderUpcoming(Long wfInstId, ReorderUpcomingRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        if (req.reason() == null || req.reason().isBlank())
            throw AweException.badRequest("Reason is required for sequence modification.");
        List<ActivityInstance> all = actInstRepo.findByTenantIdAndWorkflowInstanceIdOrderByRunPositionAsc(tid, wfInstId);
        List<ActivityInstance> upcoming = all.stream().filter(a -> ActivityStatuses.UPCOMING.equals(a.getStatus())).toList();
        Long[] oldOrder = upcoming.stream().map(ActivityInstance::getId).toArray(Long[]::new);
        Long[] newOrder = req.newOrder().toArray(Long[]::new);
        if (oldOrder.length != newOrder.length)
            throw AweException.badRequest("New order must contain all upcoming activity IDs.");

        int basePos = all.size() - upcoming.size();
        Map<Long, ActivityInstance> byId = new HashMap<>();
        upcoming.forEach(a -> byId.put(a.getId(), a));
        for (int i = 0; i < newOrder.length; i++) {
            ActivityInstance a = byId.get(newOrder[i]);
            if (a == null) throw AweException.badRequest("Invalid activity ID in newOrder: " + newOrder[i]);
            a.setRunPosition(basePos + i + 1);
            actInstRepo.save(a);
        }

        int rev = seqRepo.findByTenantIdAndWorkflowInstanceIdOrderByRevisionAsc(tid, wfInstId).size() + 1;
        SequenceChange sc = new SequenceChange();
        sc.setTenantId(tid);
        sc.setWorkflowInstanceId(wfInstId);
        sc.setRevision(rev);
        sc.setOldOrder(oldOrder);
        sc.setNewOrder(newOrder);
        sc.setReason(req.reason().trim());
        sc.setChangedBy(uid);
        seqRepo.save(sc);
        return new SequenceChangeDto(sc.getId(), sc.getWorkflowInstanceId(), sc.getRevision(), sc.getOldOrder(), sc.getNewOrder(), sc.getReason(), sc.getChangedBy(), sc.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<SequenceChangeDto> getSequenceChanges(Long wfInstId) {
        Long tid = requireTenantId();
        return seqRepo.findByTenantIdAndWorkflowInstanceIdOrderByRevisionAsc(tid, wfInstId).stream()
            .map(sc -> new SequenceChangeDto(sc.getId(), sc.getWorkflowInstanceId(), sc.getRevision(), sc.getOldOrder(), sc.getNewOrder(), sc.getReason(), sc.getChangedBy(), sc.getCreatedAt()))
            .toList();
    }

    private void queueInApp(Long tid, Long recipientId, Long actId, Long revId, String eventType, String eventKey, String subject, String body) {
        if (notifRepo.existsByTenantIdAndEventKey(tid, eventKey)) return;
        Notification n = new Notification();
        n.setTenantId(tid);
        n.setRecipientId(recipientId);
        n.setActivityInstanceId(actId);
        n.setReviewId(revId);
        n.setChannel(Channels.IN_APP);
        n.setEventType(eventType);
        n.setEventKey(eventKey);
        n.setSubject(subject);
        n.setBody(body);
        n.setStatus(NotificationStatuses.SENT);
        n.setSentAt(OffsetDateTime.now());
        notifRepo.save(n);
    }

    private WorkflowInstanceDto toWorkflowInstanceDto(Long tid, WorkflowInstance inst) {
        WorkflowDef def = wfDefRepo.findByTenantIdAndId(tid, inst.getWorkflowDefId()).orElse(null);
        List<ActivityInstanceDto> acts = actInstRepo.findByTenantIdAndWorkflowInstanceIdOrderByRunPositionAsc(tid, inst.getId())
            .stream().map(a -> toActivityInstanceDto(tid, a)).toList();
        int done = (int) acts.stream().filter(a -> ActivityStatuses.COMPLETED.equals(a.status())).count();
        int pct = acts.isEmpty() ? 0 : (done * 100) / acts.size();
        return new WorkflowInstanceDto(inst.getId(), inst.getTenantId(), inst.getWorkflowDefId(),
            def != null ? def.getName() : "", def != null ? def.getVersion() : 1,
            inst.getBusinessRef(), inst.getRequestKey(), inst.getStatus(), inst.getStartedAt(),
            inst.getEndedAt(), inst.getCancellationReason(), pct, acts);
    }

    private ActivityInstanceDto toActivityInstanceDto(Long tid, ActivityInstance a) {
        WorkflowStep s = stepRepo.findByTenantIdAndId(tid, a.getStepId()).orElse(null);
        ActivityDef d = s != null ? actDefRepo.findByTenantIdAndId(tid, s.getActivityDefId()).orElse(null) : null;
        String assigneeName = a.getAssigneeId() != null
            ? userRepo.findByTenantIdAndId(tid, a.getAssigneeId()).map(User::getDisplayName).orElse(null) : null;
        int latestPct = updateRepo.findByTenantIdAndActivityInstanceIdOrderByCreatedAtAsc(tid, a.getId()).stream()
            .filter(u -> UpdateTypes.PROGRESS.equals(u.getUpdateType()) && u.getPercentDone() != null)
            .mapToInt(u -> u.getPercentDone()).reduce((first, second) -> second).orElse(0);
        long openBlockers = updateRepo.countByTenantIdAndActivityInstanceIdAndUpdateTypeAndResolvedAtIsNull(tid, a.getId(), UpdateTypes.BLOCKER);
        return new ActivityInstanceDto(a.getId(), a.getWorkflowInstanceId(), a.getStepId(),
            s != null ? s.getStepCode() : "", d != null ? d.getId() : 0L, d != null ? d.getName() : "",
            d != null ? d.getActivityType() : "", d != null && Boolean.TRUE.equals(d.getAllowPause()),
            a.getRunPosition(), a.getStatus(), a.getAssigneeId(), assigneeName, a.getPriority(),
            a.getStartedAt(), a.getDueAt(), a.getCompletedAt(), a.getConfirmedAt(), latestPct, openBlockers);
    }

    private ActivityUpdateDto toUpdateDto(Long tid, ActivityUpdate u) {
        String emp = userRepo.findByTenantIdAndId(tid, u.getEmployeeId()).map(User::getDisplayName).orElse("");
        return new ActivityUpdateDto(u.getId(), u.getActivityInstanceId(), u.getEmployeeId(), emp,
            u.getUpdateType(), u.getPercentDone(), u.getDescription(), u.getSeverity(),
            u.getResolvedBy(), u.getResolvedAt(), u.getResolution(), u.getCreatedAt());
    }

    private ActivityReviewDto toReviewDto(Long tid, ActivityReview r) {
        String sub = userRepo.findByTenantIdAndId(tid, r.getSubmittedBy()).map(User::getDisplayName).orElse("");
        String rev = r.getReviewedBy() != null
            ? userRepo.findByTenantIdAndId(tid, r.getReviewedBy()).map(User::getDisplayName).orElse(null) : null;
        return new ActivityReviewDto(r.getId(), r.getActivityInstanceId(), r.getAttemptNo(), r.getSubmittedBy(),
            sub, r.getSubmissionNote(), r.getSubmittedAt(), r.getDecision(), r.getReviewedBy(), rev, r.getReviewedAt(), r.getRemarks());
    }

    private Set<Long> findActiveUserIdsByRoleCodes(Long tid, List<String> roleCodes) {
        Set<Long> userIds = new LinkedHashSet<>();
        for (String code : roleCodes) {
            roleRepo.findByTenantIdAndRoleCodeIgnoreCase(tid, code).ifPresent(role ->
                userRoleRepo.findByTenantIdAndRoleId(tid, role.getId()).forEach(ur ->
                    userRepo.findByTenantIdAndId(tid, ur.getUserId())
                        .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                        .ifPresent(u -> userIds.add(u.getId()))
                )
            );
        }
        return userIds;
    }

    private void sendInAppNotification(Long tid, Long recipientId, String recipientType, String eventType,
                                       String eventKey, String subject, String body, Long activityInstanceId, Long reviewId) {
        if (recipientId == null || notifRepo.existsByTenantIdAndEventKey(tid, eventKey)) return;
        OffsetDateTime now = OffsetDateTime.now();
        Notification n = new Notification();
        n.setTenantId(tid);
        n.setRecipientId(recipientId);
        n.setRecipientType(recipientType);
        n.setChannel(Channels.IN_APP);
        n.setEventType(eventType);
        n.setEventKey(eventKey);
        n.setSubject(subject);
        n.setBody(body);
        n.setStatus(NotificationStatuses.SENT);
        n.setSentAt(now);
        n.setActivityInstanceId(activityInstanceId);
        n.setReviewId(reviewId);
        notifRepo.save(n);
    }
}
