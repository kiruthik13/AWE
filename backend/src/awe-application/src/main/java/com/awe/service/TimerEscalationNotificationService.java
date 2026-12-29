package com.awe.service;

import com.awe.common.exception.AweException;
import com.awe.domain.constants.AweConstants.*;
import com.awe.domain.entity.activity.ActivityDef;
import com.awe.domain.entity.activity.ActivityInstance;
import com.awe.domain.entity.escalation.*;
import com.awe.domain.entity.identity.User;
import com.awe.domain.entity.notification.*;
import com.awe.domain.entity.timer.TimerSession;
import com.awe.domain.entity.workflow.WorkflowStep;
import com.awe.dto.DtoModels.*;
import com.awe.repository.*;
import com.awe.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class TimerEscalationNotificationService {
    private final ActivityInstanceRepository actInstRepo;
    private final WorkflowStepRepository stepRepo;
    private final ActivityDefRepository actDefRepo;
    private final TimerSessionRepository timerRepo;
    private final EscalationRuleRepository ruleRepo;
    private final EscalationRoleMappingRepository mappingRepo;
    private final EscalationLogRepository escLogRepo;
    private final EscalationResponseRepository escRespRepo;
    private final NotificationRepository notifRepo;
    private final NotificationTemplateRepository tmplRepo;
    private final WorkflowInstanceRepository wfInstRepo;
    private final UserRepository userRepo;

    public TimerEscalationNotificationService(
        ActivityInstanceRepository actInstRepo, WorkflowStepRepository stepRepo, ActivityDefRepository actDefRepo,
        TimerSessionRepository timerRepo, EscalationRuleRepository ruleRepo, EscalationRoleMappingRepository mappingRepo,
        EscalationLogRepository escLogRepo, EscalationResponseRepository escRespRepo, NotificationRepository notifRepo,
        NotificationTemplateRepository tmplRepo, WorkflowInstanceRepository wfInstRepo, UserRepository userRepo
    ) {
        this.actInstRepo = actInstRepo;
        this.stepRepo = stepRepo;
        this.actDefRepo = actDefRepo;
        this.timerRepo = timerRepo;
        this.ruleRepo = ruleRepo;
        this.mappingRepo = mappingRepo;
        this.escLogRepo = escLogRepo;
        this.escRespRepo = escRespRepo;
        this.notifRepo = notifRepo;
        this.tmplRepo = tmplRepo;
        this.wfInstRepo = wfInstRepo;
        this.userRepo = userRepo;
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

    // ---- TIMERS ----
    @Transactional(readOnly = true)
    public TimerSummaryDto getTimerSummary(Long activityInstanceId) {
        Long tid = requireTenantId();
        ActivityInstance act = actInstRepo.findByTenantIdAndId(tid, activityInstanceId)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", activityInstanceId));
        WorkflowStep step = stepRepo.findByTenantIdAndId(tid, act.getStepId()).orElseThrow();
        ActivityDef def = actDefRepo.findByTenantIdAndId(tid, step.getActivityDefId()).orElseThrow();
        if (!ActivityTypes.TIMER.equals(def.getActivityType()))
            throw AweException.badRequest("Activity is not a TIMER activity.");

        List<TimerSession> sessions = timerRepo.findByTenantIdAndActivityInstanceIdOrderBySessionStartedAtAsc(tid, activityInstanceId);
        OffsetDateTime now = OffsetDateTime.now();
        double activeMin = sessions.stream()
            .mapToDouble(s -> Duration.between(s.getSessionStartedAt(), s.getSessionEndedAt() != null ? s.getSessionEndedAt() : now).toMillis() / 60000.0)
            .sum();
        int limit = def.getTimerDurationMinutes() != null ? def.getTimerDurationMinutes() : 0;
        double remaining = Math.max(0, limit - activeMin);
        boolean running = sessions.stream().anyMatch(s -> s.getSessionEndedAt() == null);
        return new TimerSummaryDto(act.getId(), def.getTimerDurationMinutes(), def.getAllowPause(), running,
            Math.round(activeMin * 100.0) / 100.0, Math.round(remaining * 100.0) / 100.0,
            limit > 0 && activeMin > limit,
            sessions.stream().map(s -> new TimerSessionDto(s.getId(), s.getActivityInstanceId(), s.getSessionStartedAt(), s.getSessionEndedAt(), s.getEndReason())).toList());
    }

    @Transactional
    public TimerSummaryDto startTimer(Long activityInstanceId) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance act = actInstRepo.findByTenantIdAndId(tid, activityInstanceId)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", activityInstanceId));
        WorkflowStep step = stepRepo.findByTenantIdAndId(tid, act.getStepId()).orElseThrow();
        ActivityDef def = actDefRepo.findByTenantIdAndId(tid, step.getActivityDefId()).orElseThrow();
        if (!ActivityTypes.TIMER.equals(def.getActivityType()))
            throw AweException.badRequest("Only TIMER activities support timer sessions.");
        if (!Objects.equals(act.getAssigneeId(), uid) && !TenantContext.hasRole("ADMIN"))
            throw AweException.forbidden("Only the assigned employee can operate this timer.");
        if (timerRepo.existsByTenantIdAndActivityInstanceIdAndSessionEndedAtIsNull(tid, activityInstanceId))
            throw AweException.conflict("A timer session is already running for this activity.");

        OffsetDateTime now = OffsetDateTime.now();
        if (!ActivityStatuses.IN_PROGRESS.equals(act.getStatus())) {
            act.setStatus(ActivityStatuses.IN_PROGRESS);
            if (act.getStartedAt() == null) act.setStartedAt(now);
            act.setUpdatedAt(now);
            actInstRepo.save(act);
        }
        TimerSession ts = new TimerSession();
        ts.setTenantId(tid);
        ts.setActivityInstanceId(activityInstanceId);
        ts.setSessionStartedAt(now);
        timerRepo.save(ts);
        return getTimerSummary(activityInstanceId);
    }

    @Transactional
    public TimerSummaryDto pauseTimer(Long activityInstanceId) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance act = actInstRepo.findByTenantIdAndId(tid, activityInstanceId)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", activityInstanceId));
        WorkflowStep step = stepRepo.findByTenantIdAndId(tid, act.getStepId()).orElseThrow();
        ActivityDef def = actDefRepo.findByTenantIdAndId(tid, step.getActivityDefId()).orElseThrow();
        if (!Boolean.TRUE.equals(def.getAllowPause()))
            throw AweException.conflict("Pausing is not allowed for this TIMER activity.");
        if (!Objects.equals(act.getAssigneeId(), uid) && !TenantContext.hasRole("ADMIN"))
            throw AweException.forbidden("Only the assigned employee can pause this timer.");

        TimerSession open = timerRepo.findByTenantIdAndActivityInstanceIdAndSessionEndedAtIsNull(tid, activityInstanceId)
            .orElseThrow(() -> AweException.conflict("No running timer session to pause."));
        OffsetDateTime now = OffsetDateTime.now();
        open.setSessionEndedAt(now.isBefore(open.getSessionStartedAt()) ? open.getSessionStartedAt() : now);
        open.setEndReason(TimerEndReasons.PAUSE);
        timerRepo.save(open);
        act.setStatus(ActivityStatuses.PAUSED);
        act.setUpdatedAt(now);
        actInstRepo.save(act);
        return getTimerSummary(activityInstanceId);
    }

    @Transactional
    public TimerSummaryDto stopTimer(Long activityInstanceId) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        ActivityInstance act = actInstRepo.findByTenantIdAndId(tid, activityInstanceId)
            .orElseThrow(() -> AweException.notFound("ActivityInstance", activityInstanceId));
        if (!Objects.equals(act.getAssigneeId(), uid) && !TenantContext.hasRole("ADMIN"))
            throw AweException.forbidden("Only the assigned employee can stop this timer.");

        TimerSession open = timerRepo.findByTenantIdAndActivityInstanceIdAndSessionEndedAtIsNull(tid, activityInstanceId)
            .orElseThrow(() -> AweException.conflict("No running timer session to stop."));
        OffsetDateTime now = OffsetDateTime.now();
        open.setSessionEndedAt(now.isBefore(open.getSessionStartedAt()) ? open.getSessionStartedAt() : now);
        open.setEndReason(TimerEndReasons.STOP);
        timerRepo.save(open);
        act.setUpdatedAt(now);
        actInstRepo.save(act);
        return getTimerSummary(activityInstanceId);
    }

    // ---- ESCALATIONS ----
    @Transactional(readOnly = true)
    public List<EscalationRuleDto> getRulesForStep(Long stepId) {
        Long tid = requireTenantId();
        return ruleRepo.findByTenantIdAndStepIdOrderByEscalationLevelAsc(tid, stepId).stream().map(r -> {
            List<EscalationRoleMapping> maps = mappingRepo.findByTenantIdAndEscalationRuleId(tid, r.getId());
            List<Long> primary = maps.stream().filter(m -> "PRIMARY".equals(m.getRecipientType())).map(EscalationRoleMapping::getRoleId).toList();
            List<Long> secondary = maps.stream().filter(m -> "SECONDARY".equals(m.getRecipientType())).map(EscalationRoleMapping::getRoleId).toList();
            return new EscalationRuleDto(r.getId(), r.getStepId(), r.getEscalationLevel(), r.getThresholdMinutes(),
                r.getComparison(), r.getResponseWaitMinutes(), r.getFinalWaitMinutes(), r.getSendEmail(),
                r.getSendInApp(), r.getIsActive(), primary, secondary);
        }).toList();
    }

    @Transactional
    public EscalationRuleDto createRule(CreateEscalationRuleRequest req) {
        Long tid = requireTenantId();
        if (req.stepId() == null || req.escalationLevel() == null || req.escalationLevel() <= 0)
            throw AweException.badRequest("stepId and positive escalationLevel are required.");
        if (ruleRepo.existsByTenantIdAndStepIdAndEscalationLevel(tid, req.stepId(), req.escalationLevel()))
            throw AweException.conflict("Escalation level " + req.escalationLevel() + " already exists for this step.");

        EscalationRule r = new EscalationRule();
        r.setTenantId(tid);
        r.setStepId(req.stepId());
        r.setEscalationLevel(req.escalationLevel());
        r.setThresholdMinutes(req.thresholdMinutes() != null ? req.thresholdMinutes() : 15);
        r.setComparison(req.comparison() != null ? req.comparison() : "GT");
        r.setResponseWaitMinutes(req.responseWaitMinutes() != null ? req.responseWaitMinutes() : 15);
        r.setFinalWaitMinutes(req.finalWaitMinutes());
        r.setSendEmail(req.sendEmail() != null ? req.sendEmail() : true);
        r.setSendInApp(req.sendInApp() != null ? req.sendInApp() : true);
        r.setIsActive(true);
        ruleRepo.save(r);

        if (req.primaryRoleIds() != null) {
            for (Long roleId : req.primaryRoleIds()) {
                EscalationRoleMapping m = new EscalationRoleMapping();
                m.setTenantId(tid);
                m.setEscalationRuleId(r.getId());
                m.setRoleId(roleId);
                m.setRecipientType("PRIMARY");
                mappingRepo.save(m);
            }
        }
        if (req.secondaryRoleIds() != null) {
            for (Long roleId : req.secondaryRoleIds()) {
                EscalationRoleMapping m = new EscalationRoleMapping();
                m.setTenantId(tid);
                m.setEscalationRuleId(r.getId());
                m.setRoleId(roleId);
                m.setRecipientType("SECONDARY");
                mappingRepo.save(m);
            }
        }
        return new EscalationRuleDto(r.getId(), r.getStepId(), r.getEscalationLevel(), r.getThresholdMinutes(),
            r.getComparison(), r.getResponseWaitMinutes(), r.getFinalWaitMinutes(), r.getSendEmail(),
            r.getSendInApp(), r.getIsActive(),
            req.primaryRoleIds() != null ? req.primaryRoleIds() : List.of(),
            req.secondaryRoleIds() != null ? req.secondaryRoleIds() : List.of());
    }

    @Transactional(readOnly = true)
    public List<EscalationLogDto> getEscalationLogs() {
        Long tid = requireTenantId();
        return escLogRepo.findByTenantIdOrderByTriggeredAtDesc(tid).stream().map(l -> {
            List<EscalationResponseDto> resps = escRespRepo.findByTenantIdAndEscalationLogIdOrderByRespondedAtAsc(tid, l.getId())
                .stream().map(rs -> new EscalationResponseDto(rs.getId(), rs.getResponderId(),
                    userRepo.findByTenantIdAndId(tid, rs.getResponderId()).map(User::getDisplayName).orElse(""),
                    rs.getResponseType(), rs.getRespondedAt(), rs.getRemarks())).toList();
            return new EscalationLogDto(l.getId(), l.getActivityInstanceId(), l.getStepId(), l.getRuleId(),
                l.getEscalationLevel(), l.getTriggeredAt(), l.getResponseDueAt(), l.getSecondaryNotifiedAt(),
                l.getFinalDueAt(), l.getFinalEscalatedAt(), resps);
        }).toList();
    }

    @Transactional
    public EscalationResponseDto respondEscalation(Long logId, RespondEscalationRequest req) {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        escLogRepo.findByTenantIdAndId(tid, logId).orElseThrow(() -> AweException.notFound("EscalationLog", logId));
        String type = req.responseType() != null ? req.responseType().toUpperCase() : "";
        if (!"ACKNOWLEDGED".equals(type) && !"RESOLVED".equals(type))
            throw AweException.badRequest("responseType must be ACKNOWLEDGED or RESOLVED.");
        EscalationResponse er = new EscalationResponse();
        er.setTenantId(tid);
        er.setEscalationLogId(logId);
        er.setResponderId(uid);
        er.setResponseType(type);
        er.setRespondedAt(OffsetDateTime.now());
        er.setRemarks(req.remarks());
        escRespRepo.save(er);
        String name = userRepo.findByTenantIdAndId(tid, uid).map(User::getDisplayName).orElse("");
        return new EscalationResponseDto(er.getId(), er.getResponderId(), name, er.getResponseType(), er.getRespondedAt(), er.getRemarks());
    }

    // ---- NOTIFICATIONS ----
    @Transactional(readOnly = true)
    public List<NotificationDto> getInbox() {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        return notifRepo.findByTenantIdAndRecipientIdOrderByCreatedAtDesc(tid, uid).stream()
            .map(n -> new NotificationDto(n.getId(), n.getChannel(), n.getSubject(), n.getBody(), n.getStatus(),
                n.getEventType(), n.getActivityInstanceId(), n.getSentAt(), n.getReadAt(), n.getCreatedAt())).toList();
    }

    @Transactional
    public void markRead(Long id) {
        Long tid = requireTenantId();
        Notification n = notifRepo.findByTenantIdAndId(tid, id).orElseThrow(() -> AweException.notFound("Notification", id));
        if (n.getReadAt() == null) {
            n.setReadAt(OffsetDateTime.now());
            notifRepo.save(n);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationTemplateDto> getTemplates() {
        Long tid = requireTenantId();
        return tmplRepo.findByTenantIdOrderByCodeAsc(tid).stream()
            .map(t -> new NotificationTemplateDto(t.getId(), t.getCode(), t.getChannel(), t.getSubjectTemplate(), t.getBodyTemplate(), t.getIsActive())).toList();
    }

    @Transactional
    public NotificationTemplateDto upsertTemplate(UpsertTemplateRequest req) {
        Long tid = requireTenantId();
        NotificationTemplate t = tmplRepo.findByTenantIdAndCodeIgnoreCaseAndChannelIgnoreCase(tid, req.code(), req.channel())
            .orElseGet(NotificationTemplate::new);
        t.setTenantId(tid);
        t.setCode(req.code().trim().toUpperCase());
        t.setChannel(req.channel().trim().toUpperCase());
        t.setSubjectTemplate(req.subjectTemplate());
        t.setBodyTemplate(req.bodyTemplate());
        t.setIsActive(req.isActive() != null ? req.isActive() : true);
        t.setUpdatedAt(OffsetDateTime.now());
        tmplRepo.save(t);
        return new NotificationTemplateDto(t.getId(), t.getCode(), t.getChannel(), t.getSubjectTemplate(), t.getBodyTemplate(), t.getIsActive());
    }

    // ---- DASHBOARDS ----
    @Transactional(readOnly = true)
    public DashboardSummaryDto getAdminDashboard() {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        OffsetDateTime now = OffsetDateTime.now();
        long activeWfs = wfInstRepo.countByTenantIdAndStatus(tid, WorkflowInstanceStatuses.RUNNING);
        long completedWfs = wfInstRepo.countByTenantIdAndStatus(tid, WorkflowInstanceStatuses.COMPLETED);
        long pending = actInstRepo.countByTenantIdAndStatusIn(tid, List.of(ActivityStatuses.UPCOMING, ActivityStatuses.READY));
        long inProg = actInstRepo.countByTenantIdAndStatus(tid, ActivityStatuses.IN_PROGRESS);
        long overdue = actInstRepo.findByTenantIdAndStatusIn(tid, List.of(ActivityStatuses.IN_PROGRESS, ActivityStatuses.READY, ActivityStatuses.PAUSED))
            .stream().filter(a -> a.getDueAt() != null && a.getDueAt().isBefore(now)).count();
        long runningTimers = timerRepo.countByTenantIdAndSessionEndedAtIsNull(tid);
        long reviews = actInstRepo.countByTenantIdAndStatus(tid, ActivityStatuses.IN_REVIEW);
        long openEsc = escLogRepo.countByTenantIdAndFinalEscalatedAtIsNull(tid);
        long unread = notifRepo.countByTenantIdAndRecipientIdAndChannelAndReadAtIsNull(tid, uid, Channels.IN_APP);
        return new DashboardSummaryDto(activeWfs, completedWfs, pending, inProg, overdue, runningTimers, reviews, openEsc, unread);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getEmployeeDashboard() {
        Long tid = requireTenantId();
        Long uid = requireUserId();
        OffsetDateTime now = OffsetDateTime.now();
        List<ActivityInstance> mine = actInstRepo.findByTenantIdAndAssigneeIdOrderByIdDesc(tid, uid);
        long completed = mine.stream().filter(a -> ActivityStatuses.COMPLETED.equals(a.getStatus())).count();
        long pending = mine.stream().filter(a -> ActivityStatuses.READY.equals(a.getStatus()) || ActivityStatuses.UPCOMING.equals(a.getStatus())).count();
        long inProg = mine.stream().filter(a -> ActivityStatuses.IN_PROGRESS.equals(a.getStatus())).count();
        long overdue = mine.stream().filter(a -> a.getDueAt() != null && a.getDueAt().isBefore(now) && !ActivityStatuses.COMPLETED.equals(a.getStatus())).count();
        long reviews = mine.stream().filter(a -> ActivityStatuses.IN_REVIEW.equals(a.getStatus())).count();
        long timers = mine.stream().filter(a -> timerRepo.existsByTenantIdAndActivityInstanceIdAndSessionEndedAtIsNull(tid, a.getId())).count();
        long unread = notifRepo.countByTenantIdAndRecipientIdAndChannelAndReadAtIsNull(tid, uid, Channels.IN_APP);
        return new DashboardSummaryDto(0, completed, pending, inProg, overdue, timers, reviews, 0, unread);
    }
}
