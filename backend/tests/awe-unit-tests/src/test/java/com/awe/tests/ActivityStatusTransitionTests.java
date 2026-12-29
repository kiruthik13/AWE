package com.awe.tests;

import com.awe.domain.constants.AweConstants.ActivityStatuses;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ActivityStatusTransitionTests {

    @Test
    void allowsValidLinearTransitions() {
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.UPCOMING, ActivityStatuses.READY));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.READY, ActivityStatuses.IN_PROGRESS));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.IN_PROGRESS, ActivityStatuses.PAUSED));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.PAUSED, ActivityStatuses.IN_PROGRESS));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.IN_PROGRESS, ActivityStatuses.IN_REVIEW));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.IN_REVIEW, ActivityStatuses.APPROVED));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.IN_REVIEW, ActivityStatuses.CHANGES_REQUESTED));
        assertTrue(ActivityStatuses.canTransition(ActivityStatuses.APPROVED, ActivityStatuses.COMPLETED));
    }

    @Test
    void blocksInvalidTransitionsAndTerminalMutations() {
        assertFalse(ActivityStatuses.canTransition(ActivityStatuses.UPCOMING, ActivityStatuses.COMPLETED));
        assertFalse(ActivityStatuses.canTransition(ActivityStatuses.IN_PROGRESS, ActivityStatuses.COMPLETED));
        assertFalse(ActivityStatuses.canTransition(ActivityStatuses.COMPLETED, ActivityStatuses.IN_PROGRESS));
        assertFalse(ActivityStatuses.canTransition(ActivityStatuses.CANCELLED, ActivityStatuses.READY));
        assertFalse(ActivityStatuses.canTransition(ActivityStatuses.FAILED, ActivityStatuses.IN_PROGRESS));
    }
}
