package com.hostel.outpass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hostel.outpass.model.GateEvent;
import com.hostel.outpass.model.OutpassStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class GateRulesTest {

    private static final LocalDateTime DEP = LocalDateTime.of(2026, 10, 14, 17, 0);
    private static final LocalDateTime RET = LocalDateTime.of(2026, 10, 14, 21, 0);
    private static final int EARLY = 15;

    private GateDecision decide(OutpassStatus st, String token, LocalDateTime now, boolean out, boolean in) {
        return GateRules.decide(st, token, true, now, DEP, RET, out, in, EARLY);
    }

    @Test
    void validOutInsideWindow() {
        GateDecision d = decide(OutpassStatus.APPROVED, "ACTIVE", DEP.plusMinutes(10), false, false);
        assertTrue(d.valid());
        assertEquals(GateEvent.OUT, d.action());
        assertEquals(GateCode.OK_OUT, d.code());
    }

    @Test
    void outAllowedSlightlyBeforeDeparture() {
        assertTrue(decide(OutpassStatus.APPROVED, "ACTIVE", DEP.minusMinutes(10), false, false).valid());
    }

    @Test
    void outRejectedWhenTooEarly() {
        GateDecision d = decide(OutpassStatus.APPROVED, "ACTIVE", DEP.minusMinutes(16), false, false);
        assertFalse(d.valid());
        assertEquals(GateCode.TOO_EARLY, d.code());
    }

    @Test
    void outRejectedAfterWindowEnded() {
        GateDecision d = decide(OutpassStatus.APPROVED, "ACTIVE", RET.plusMinutes(1), false, false);
        assertFalse(d.valid());
        assertEquals(GateCode.EXPIRED, d.code());
    }

    @Test
    void pendingRejectedCancelledRevokedExpiredAreInvalid() {
        assertEquals(GateCode.NOT_APPROVED, decide(OutpassStatus.PENDING, "ACTIVE", DEP, false, false).code());
        assertEquals(GateCode.REJECTED, decide(OutpassStatus.REJECTED, "ACTIVE", DEP, false, false).code());
        assertEquals(GateCode.CANCELLED, decide(OutpassStatus.CANCELLED, "ACTIVE", DEP, false, false).code());
        assertEquals(GateCode.REVOKED, decide(OutpassStatus.REVOKED, "REVOKED", DEP, false, false).code());
        assertEquals(GateCode.EXPIRED, decide(OutpassStatus.EXPIRED, "EXPIRED", DEP, false, false).code());
    }

    @Test
    void revokedTokenIsInvalidEvenIfApplicationLooksApproved() {
        assertEquals(GateCode.REVOKED, decide(OutpassStatus.APPROVED, "REVOKED", DEP, false, false).code());
    }

    @Test
    void duplicateOutIsNeverOfferedOnceOutIsRecorded() {
        // After OUT exists the only valid next action is IN - a second OUT cannot be produced.
        GateDecision d = decide(OutpassStatus.APPROVED, "ACTIVE", DEP.plusHours(1), true, false);
        assertTrue(d.valid());
        assertEquals(GateEvent.IN, d.action());
    }

    @Test
    void inWithoutPriorOutIsNeverOffered() {
        for (int h = 0; h < 6; h++) {
            GateDecision d = decide(OutpassStatus.APPROVED, "ACTIVE", DEP.plusHours(h), false, false);
            assertTrue(d.action() != GateEvent.IN, "IN must not be possible without OUT");
        }
    }

    @Test
    void successfulInOnTime() {
        GateDecision d = decide(OutpassStatus.APPROVED, "ACTIVE", RET.minusMinutes(5), true, false);
        assertTrue(d.valid());
        assertEquals(GateEvent.IN, d.action());
        assertFalse(d.late());
    }

    @Test
    void lateInIsAllowedAndFlagged() {
        GateDecision d = decide(OutpassStatus.OVERDUE, "ACTIVE", RET.plusHours(2), true, false);
        assertTrue(d.valid());
        assertEquals(GateEvent.IN, d.action());
        assertTrue(d.late());
    }

    @Test
    void completedOutpassCannotBeReused() {
        GateDecision a = decide(OutpassStatus.COMPLETED, "USED", DEP.plusHours(1), true, true);
        assertFalse(a.valid());
        assertEquals(GateCode.ALREADY_COMPLETED, a.code());
        assertNull(a.action());
        // even if the status column were stale, the gate log (hasIn) decides
        assertEquals(GateCode.ALREADY_COMPLETED, decide(OutpassStatus.APPROVED, "ACTIVE", DEP, true, true).code());
        assertEquals(GateCode.ALREADY_COMPLETED, decide(OutpassStatus.APPROVED, "USED", DEP, true, false).code());
    }

    @Test
    void inactiveStudentIsRefused() {
        GateDecision d = GateRules.decide(OutpassStatus.APPROVED, "ACTIVE", false, DEP, DEP, RET, false, false, EARLY);
        assertFalse(d.valid());
        assertEquals(GateCode.ACCOUNT_INACTIVE, d.code());
    }

    @Test
    void overdueDetectionUsesGateLogsAndReturnTime() {
        assertTrue(GateRules.isOverdue(OutpassStatus.APPROVED, RET, RET.plusMinutes(1), true, false));
        assertFalse(GateRules.isOverdue(OutpassStatus.APPROVED, RET, RET.minusMinutes(1), true, false), "not yet due");
        assertFalse(GateRules.isOverdue(OutpassStatus.APPROVED, RET, RET.plusHours(1), false, false), "never left");
        assertFalse(GateRules.isOverdue(OutpassStatus.APPROVED, RET, RET.plusHours(1), true, true), "already returned");
        assertFalse(GateRules.isOverdue(OutpassStatus.COMPLETED, RET, RET.plusHours(1), true, true), "completed");
        assertFalse(GateRules.isOverdue(OutpassStatus.REJECTED, RET, RET.plusHours(1), false, false), "rejected");
    }

    @Test
    void unusedPassesExpireButUsedOnesDoNot() {
        assertTrue(GateRules.shouldExpire(OutpassStatus.APPROVED, RET, RET.plusMinutes(1), false));
        assertTrue(GateRules.shouldExpire(OutpassStatus.PENDING, RET, RET.plusMinutes(1), false));
        assertFalse(GateRules.shouldExpire(OutpassStatus.APPROVED, RET, RET.plusMinutes(1), true));
        assertFalse(GateRules.shouldExpire(OutpassStatus.APPROVED, RET, RET.minusMinutes(1), false));
        assertFalse(GateRules.shouldExpire(OutpassStatus.COMPLETED, RET, RET.plusDays(1), true));
    }
}
