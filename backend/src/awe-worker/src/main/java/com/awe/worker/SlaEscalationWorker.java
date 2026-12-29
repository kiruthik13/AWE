package com.awe.worker;

import com.awe.domain.constants.AweConstants.*;
import com.awe.domain.entity.activity.ActivityInstance;
import com.awe.domain.entity.escalation.*;
import com.awe.domain.entity.identity.Tenant;
import com.awe.domain.entity.notification.*;
import com.awe.repository.*;
import com.awe.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class SlaEscalationWorker {
    private static final Logger log = LoggerFactory.getLogger(SlaEscalationWorker.class);

    private final boolean enabled;
    private final TenantRepository tenantRepo;
    private final ActivityInstanceRepository actInstRepo;
    private final EscalationRuleRepository ruleRepo;
    private final EscalationRoleMappingRepository mappingRepo;
    private final EscalationLogRepository escLogRepo;
    private final EscalationResponseRepository escRespRepo;
    private final RoleRepository roleRepo;
    private final UserRoleRepository userRoleRepo;
    private final UserRepository userRepo;
    private final NotificationRepository notifRepo;
    private final TransactionTemplate tx;

    public SlaEscalationWorker(
        @Value("${awe.worker.enabled:true}") boolean enabled,
        TenantRepository tenantRepo,
        ActivityInstanceRepository actInstRepo,
        EscalationRuleRepository ruleRepo,
        EscalationRoleMappingRepository mappingRepo,
        EscalationLogRepository escLogRepo,
        EscalationResponseRepository escRespRepo,
        RoleRepository roleRepo,
        UserRoleRepository userRoleRepo,
        UserRepository userRepo,
        NotificationRepository notifRepo,
        TransactionTemplate tx
    ) {
        this.enabled = enabled;
        this.tenantRepo = tenantRepo;
        this.actInstRepo = actInstRepo;
        this.ruleRepo = ruleRepo;
        this.mappingRepo = mappingRepo;
        this.escLogRepo = escLogRepo;
        this.escRespRepo = escRespRepo;
        this.roleRepo = roleRepo;
        this.userRoleRepo = userRoleRepo;
        this.userRepo = userRepo;
        this.notifRepo = notifRepo;
        this.tx = tx;
    }

    @Scheduled(fixedDelayString = "${awe.worker.sla-poll-ms:15000}", initialDelay = 10000)
    public void monitorSlaAndEscalations() {
        if (!enabled) return;
        try {
            List<Tenant> tenants = tenantRepo.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getIsActive())).toList();
            OffsetDateTime now = OffsetDateTime.now();

            for (Tenant tenant : tenants) {
                TenantContext.setTenantOnly(tenant.getId());
                try {
                    tx.executeWithoutResult(status -> processTenant(tenant.getId(), now));
                } finally {
                    TenantContext.clear();
                }
            }
        } catch (Exception ex) {
            log.warn("SLA worker cycle skipped: {}", ex.getMessage());
        }
    }

    private void processTenant(Long tid, OffsetDateTime now) {
        // 1. Detect newly overdue activities and trigger L1..Ln escalation rules
        List<ActivityInstance> overdueActs = actInstRepo
            .findByTenantIdAndStatusIn(tid, List.of(ActivityStatuses.IN_PROGRESS, ActivityStatuses.READY, ActivityStatuses.PAUSED))
            .stream().filter(a -> a.getDueAt() != null && a.getDueAt().isBefore(now)).toList();

        for (ActivityInstance act : overdueActs) {
            long delayMinutes = Duration.between(act.getDueAt(), now).toMinutes();
            for (EscalationRule rule : ruleRepo.findByTenantIdAndStepIdAndIsActiveTrueOrderByEscalationLevelAsc(tid, act.getStepId())) {
                if (delayMinutes >= rule.getThresholdMinutes()
                    && !escLogRepo.existsByTenantIdAndActivityInstanceIdAndRuleId(tid, act.getId(), rule.getId())) {
                    EscalationLog el = new EscalationLog();
                    el.setTenantId(tid);
                    el.setActivityInstanceId(act.getId());
                    el.setStepId(act.getStepId());
                    el.setRuleId(rule.getId());
                    el.setEscalationLevel(rule.getEscalationLevel());
                    el.setTriggeredAt(now);
                    el.setResponseDueAt(now.plusMinutes(rule.getResponseWaitMinutes()));
                    if (rule.getFinalWaitMinutes() != null) {
                        el.setFinalDueAt(now.plusMinutes(rule.getResponseWaitMinutes() + rule.getFinalWaitMinutes()));
                    }
                    escLogRepo.save(el);

                    if (Boolean.TRUE.equals(rule.getSendInApp())) {
                        Set<Long> recipients = resolveRecipients(tid, rule.getId(), "PRIMARY");
                        notifyRecipients(
                            tid, recipients, "PRIMARY", "ESCALATION_TRIGGERED",
                            "esc-l" + rule.getEscalationLevel() + "-log-" + el.getId(),
                            "Escalation L" + rule.getEscalationLevel() + ": Activity #" + act.getId() + " overdue",
                            "Activity #" + act.getId() + " is " + delayMinutes + " minute(s) past SLA due time. Please acknowledge or resolve.",
                            el, now
                        );
                    }
                    log.info("Escalation L{} triggered for tenant={} activity={}", rule.getEscalationLevel(), tid, act.getId());
                }
            }
        }

        // 2. Process existing open escalation logs for SECONDARY and FINAL escalations
        for (EscalationLog el : escLogRepo.findByTenantIdOrderByTriggeredAtDesc(tid)) {
            boolean hasResponse = escRespRepo.existsByTenantIdAndEscalationLogIdAndResponseType(tid, el.getId(), "ACKNOWLEDGED")
                || escRespRepo.existsByTenantIdAndEscalationLogIdAndResponseType(tid, el.getId(), "RESOLVED");
            if (hasResponse) continue;

            if (el.getSecondaryNotifiedAt() == null && el.getResponseDueAt() != null && el.getResponseDueAt().isBefore(now)) {
                Set<Long> recipients = resolveRecipients(tid, el.getRuleId(), "SECONDARY");
                notifyRecipients(
                    tid, recipients, "SECONDARY", "ESCALATION_SECONDARY",
                    "esc-secondary-log-" + el.getId(),
                    "Secondary Escalation L" + el.getEscalationLevel() + ": Activity #" + el.getActivityInstanceId(),
                    "Primary owner did not respond in time for escalation L" + el.getEscalationLevel() + " on Activity #" + el.getActivityInstanceId() + ".",
                    el, now
                );
                el.setSecondaryNotifiedAt(now);
                escLogRepo.save(el);
                log.info("Secondary escalation sent for tenant={} log={}", tid, el.getId());
            }

            if (el.getFinalDueAt() != null && el.getFinalEscalatedAt() == null && el.getFinalDueAt().isBefore(now)) {
                Set<Long> admins = findActiveUserIdsByRoleCode(tid, "ADMIN");
                notifyRecipients(
                    tid, admins, "FINAL", "ESCALATION_FINAL",
                    "esc-final-log-" + el.getId(),
                    "FINAL Escalation L" + el.getEscalationLevel() + ": Activity #" + el.getActivityInstanceId(),
                    "Escalation L" + el.getEscalationLevel() + " for Activity #" + el.getActivityInstanceId() + " remains unresolved past the final deadline.",
                    el, now
                );
                el.setFinalEscalatedAt(now);
                escLogRepo.save(el);
                log.info("Final escalation triggered for tenant={} log={}", tid, el.getId());
            }
        }
    }

    private Set<Long> resolveRecipients(Long tid, Long ruleId, String recipientType) {
        Set<Long> userIds = new LinkedHashSet<>();
        for (EscalationRoleMapping map : mappingRepo.findByTenantIdAndEscalationRuleIdAndRecipientTypeAndIsActiveTrue(tid, ruleId, recipientType)) {
            userRoleRepo.findByTenantIdAndRoleId(tid, map.getRoleId()).forEach(ur ->
                userRepo.findByTenantIdAndId(tid, ur.getUserId())
                    .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                    .ifPresent(u -> userIds.add(u.getId()))
            );
        }
        // Safe fallback to active ADMIN users if no role mapping or no active members exist
        if (userIds.isEmpty()) {
            userIds.addAll(findActiveUserIdsByRoleCode(tid, "ADMIN"));
        }
        return userIds;
    }

    private Set<Long> findActiveUserIdsByRoleCode(Long tid, String roleCode) {
        Set<Long> userIds = new LinkedHashSet<>();
        roleRepo.findByTenantIdAndRoleCodeIgnoreCase(tid, roleCode).ifPresent(role ->
            userRoleRepo.findByTenantIdAndRoleId(tid, role.getId()).forEach(ur ->
                userRepo.findByTenantIdAndId(tid, ur.getUserId())
                    .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                    .ifPresent(u -> userIds.add(u.getId()))
            )
        );
        return userIds;
    }

    private void notifyRecipients(Long tid, Set<Long> recipientIds, String recipientType, String eventType,
                                  String keyPrefix, String subject, String body, EscalationLog el, OffsetDateTime now) {
        for (Long uid : recipientIds) {
            String eventKey = keyPrefix + "-u" + uid;
            if (notifRepo.existsByTenantIdAndEventKey(tid, eventKey)) continue;
            Notification n = new Notification();
            n.setTenantId(tid);
            n.setEscalationLogId(el.getId());
            n.setActivityInstanceId(el.getActivityInstanceId());
            n.setRecipientId(uid);
            n.setRecipientType(recipientType);
            n.setChannel(Channels.IN_APP);
            n.setEventType(eventType);
            n.setEventKey(eventKey);
            n.setSubject(subject);
            n.setBody(body);
            n.setStatus(NotificationStatuses.SENT);
            n.setSentAt(now);
            notifRepo.save(n);
        }
    }
}
