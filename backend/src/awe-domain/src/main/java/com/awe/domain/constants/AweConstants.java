package com.awe.domain.constants;

import java.util.Map;
import java.util.Set;

public final class AweConstants {
    private AweConstants() {}

    public static final class ActivityTypes {
        public static final String STANDARD = "STANDARD";
        public static final String TIMER = "TIMER";
    }

    public static final class ActivityStatuses {
        public static final String UPCOMING = "UPCOMING";
        public static final String READY = "READY";
        public static final String IN_PROGRESS = "IN_PROGRESS";
        public static final String PAUSED = "PAUSED";
        public static final String IN_REVIEW = "IN_REVIEW";
        public static final String CHANGES_REQUESTED = "CHANGES_REQUESTED";
        public static final String APPROVED = "APPROVED";
        public static final String COMPLETED = "COMPLETED";
        public static final String CANCELLED = "CANCELLED";
        public static final String FAILED = "FAILED";

        private static final Map<String, Set<String>> ALLOWED = Map.of(
            UPCOMING, Set.of(READY, CANCELLED),
            READY, Set.of(IN_PROGRESS, CANCELLED, FAILED),
            IN_PROGRESS, Set.of(PAUSED, IN_REVIEW, CANCELLED, FAILED),
            PAUSED, Set.of(IN_PROGRESS, IN_REVIEW, CANCELLED, FAILED),
            IN_REVIEW, Set.of(APPROVED, CHANGES_REQUESTED, CANCELLED),
            CHANGES_REQUESTED, Set.of(IN_PROGRESS, PAUSED, IN_REVIEW, CANCELLED),
            APPROVED, Set.of(COMPLETED, CANCELLED),
            COMPLETED, Set.of(),
            CANCELLED, Set.of(),
            FAILED, Set.of()
        );

        public static boolean canTransition(String from, String to) {
            return ALLOWED.getOrDefault(from, Set.of()).contains(to);
        }
    }

    public static final class WorkflowDefStatuses {
        public static final String DRAFT = "DRAFT";
        public static final String PUBLISHED = "PUBLISHED";
        public static final String RETIRED = "RETIRED";
    }

    public static final class WorkflowInstanceStatuses {
        public static final String RUNNING = "RUNNING";
        public static final String COMPLETED = "COMPLETED";
        public static final String CANCELLED = "CANCELLED";
        public static final String FAILED = "FAILED";
    }

    public static final class ReviewDecisions {
        public static final String PENDING = "PENDING";
        public static final String APPROVED = "APPROVED";
        public static final String REJECTED = "REJECTED";
    }

    public static final class UpdateTypes {
        public static final String PROGRESS = "PROGRESS";
        public static final String BLOCKER = "BLOCKER";
    }

    public static final class TimerEndReasons {
        public static final String PAUSE = "PAUSE";
        public static final String STOP = "STOP";
        public static final String COMPLETE = "COMPLETE";
        public static final String CANCEL = "CANCEL";
        public static final String TIMEOUT = "TIMEOUT";
    }

    public static final class Channels {
        public static final String IN_APP = "IN_APP";
        public static final String EMAIL = "EMAIL";
    }

    public static final class NotificationStatuses {
        public static final String PENDING = "PENDING";
        public static final String SENT = "SENT";
        public static final String FAILED = "FAILED";
    }

    public static final class AuditActions {
        public static final String INSERT = "INSERT";
        public static final String UPDATE = "UPDATE";
        public static final String DELETE = "DELETE";
    }

    public static final class AuditEvents {
        public static final String CONFIG_CHANGE = "CONFIG_CHANGE";
        public static final String ROLE_CHANGE = "ROLE_CHANGE";
        public static final String ASSIGNMENT = "ASSIGNMENT";
        public static final String REASSIGNMENT = "REASSIGNMENT";
        public static final String STATUS_CHANGE = "STATUS_CHANGE";
        public static final String WORKFLOW_CHANGE = "WORKFLOW_CHANGE";
        public static final String REVIEW_DECISION = "REVIEW_DECISION";
        public static final String ESCALATION_ACTION = "ESCALATION_ACTION";
        public static final String SEQUENCE_CHANGE = "SEQUENCE_CHANGE";
        public static final String CANCELLATION = "CANCELLATION";
    }
}
