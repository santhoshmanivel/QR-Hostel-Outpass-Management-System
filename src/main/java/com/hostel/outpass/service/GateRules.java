package com.hostel.outpass.service;

import com.hostel.outpass.model.GateEvent;
import com.hostel.outpass.model.OutpassStatus;
import java.time.LocalDateTime;

/**
 * Pure business rules for the security gate. No database or servlet code here, so the
 * rules are easy to unit test (see GateRulesTest).
 *
 * One outpass allows exactly one round trip: one OUT followed by one IN.
 */
public final class GateRules {

    private GateRules() {
    }

    /**
     * @param appStatus      status of the outpass application
     * @param tokenStatus    status of the QR token row (ACTIVE, USED, REVOKED, EXPIRED)
     * @param studentActive  whether the student account is ACTIVE
     * @param now            current server time
     * @param departure      permitted departure time
     * @param expectedReturn expected return time
     * @param hasOut         an OUT row exists in gate_logs for this outpass
     * @param hasIn          an IN row exists in gate_logs for this outpass
     * @param earlyMinutes   how many minutes before departure an OUT scan is accepted
     */
    public static GateDecision decide(OutpassStatus appStatus, String tokenStatus, boolean studentActive,
                                      LocalDateTime now, LocalDateTime departure, LocalDateTime expectedReturn,
                                      boolean hasOut, boolean hasIn, int earlyMinutes) {
        if (!studentActive) {
            return GateDecision.invalid(GateCode.ACCOUNT_INACTIVE, "The student account is inactive.");
        }
        if ("REVOKED".equals(tokenStatus) || appStatus == OutpassStatus.REVOKED) {
            return GateDecision.invalid(GateCode.REVOKED, "This outpass was revoked.");
        }
        switch (appStatus) {
            case PENDING:
                return GateDecision.invalid(GateCode.NOT_APPROVED, "This outpass has not been approved.");
            case REJECTED:
                return GateDecision.invalid(GateCode.REJECTED, "This outpass was rejected.");
            case CANCELLED:
                return GateDecision.invalid(GateCode.CANCELLED, "This outpass was cancelled by the student.");
            case EXPIRED:
                return GateDecision.invalid(GateCode.EXPIRED, "This outpass has expired.");
            case COMPLETED:
                return GateDecision.invalid(GateCode.ALREADY_COMPLETED, "This outpass was already used (OUT and IN recorded).");
            default:
                break;
        }
        if (hasIn || "USED".equals(tokenStatus)) {
            return GateDecision.invalid(GateCode.ALREADY_COMPLETED, "This outpass was already used (OUT and IN recorded).");
        }
        if (!hasOut) {
            if ("EXPIRED".equals(tokenStatus) || now.isAfter(expectedReturn)) {
                return GateDecision.invalid(GateCode.EXPIRED, "The permitted time window has ended.");
            }
            if (now.isBefore(departure.minusMinutes(earlyMinutes))) {
                return GateDecision.invalid(GateCode.TOO_EARLY, "Too early: this outpass is valid from the permitted departure time.");
            }
            return new GateDecision(true, GateCode.OK_OUT, GateEvent.OUT, false, "Valid outpass. Record the student leaving (OUT).");
        }
        boolean late = now.isAfter(expectedReturn);
        return new GateDecision(true, GateCode.OK_IN, GateEvent.IN, late,
                late ? "Student is returning LATE. Record the return (IN)." : "Student is returning. Record the return (IN).");
    }

    /** True when an approved outpass is overdue: student went OUT, never came IN, and the return time has passed. */
    public static boolean isOverdue(OutpassStatus status, LocalDateTime expectedReturn, LocalDateTime now,
                                    boolean hasOut, boolean hasIn) {
        return status == OutpassStatus.APPROVED && hasOut && !hasIn && now.isAfter(expectedReturn);
    }

    /** True when an unused outpass can no longer be used and should be marked EXPIRED. */
    public static boolean shouldExpire(OutpassStatus status, LocalDateTime expectedReturn, LocalDateTime now, boolean hasOut) {
        return (status == OutpassStatus.PENDING || status == OutpassStatus.APPROVED) && !hasOut && now.isAfter(expectedReturn);
    }
}
