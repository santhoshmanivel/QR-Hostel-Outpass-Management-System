package com.hostel.outpass.service;

import com.hostel.outpass.dao.GateLogDao;
import com.hostel.outpass.db.Database;
import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.model.GateEvent;
import com.hostel.outpass.model.OutpassStatus;
import com.hostel.outpass.model.Role;
import com.hostel.outpass.util.AppConfig;
import com.hostel.outpass.util.TokenUtil;
import com.hostel.outpass.util.ValidationUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Security gate: validates a scanned token against the database and records OUT / IN events.
 * The QR image is never trusted - the token is looked up and the gate_logs history decides.
 */
public final class GateService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a, dd MMM");

    /** Outcome of a validate or record call. */
    public static final class ScanResult {
        private final GateDecision decision;
        private final Map<String, Object> info;
        private final String campusStatus;
        private final boolean recorded;
        private final LocalDateTime eventTime;

        ScanResult(GateDecision decision, Map<String, Object> info, String campusStatus, boolean recorded,
                   LocalDateTime eventTime) {
            this.decision = decision;
            this.info = info;
            this.campusStatus = campusStatus;
            this.recorded = recorded;
            this.eventTime = eventTime;
        }

        public GateDecision getDecision() {
            return decision;
        }

        /** Student and outpass details, or null when the token is unknown. */
        public Map<String, Object> getInfo() {
            return info;
        }

        /** INSIDE or OUTSIDE, derived from the latest gate event; null when unknown token. */
        public String getCampusStatus() {
            return campusStatus;
        }

        public boolean isRecorded() {
            return recorded;
        }

        public LocalDateTime getEventTime() {
            return eventTime;
        }
    }

    private GateService() {
    }

    private static int earlyMinutes() {
        return AppConfig.getInt("gate.early.minutes", 15);
    }

    /** Read-only check used for the preview shown to security staff. Never writes a gate event. */
    public static ScanResult validate(String rawToken) throws SQLException {
        String token = ValidationUtil.trim(rawToken);
        if (!TokenUtil.looksLikeQrToken(token)) {
            return new ScanResult(GateDecision.invalid(GateCode.INVALID_FORMAT, "This is not a valid outpass QR code."),
                    null, null, false, null);
        }
        try (Connection c = Database.getConnection()) {
            return evaluate(c, token, LocalDateTime.now());
        }
    }

    /**
     * Records the OUT or IN event. Runs in one transaction with a row lock on the application, re-validates
     * everything, and relies on the UNIQUE(outpass_id, event_type) key as a last line of defence.
     *
     * @param expected the action the guard saw on screen; if the state changed meanwhile the scan is refused
     */
    public static ScanResult record(String rawToken, GateEvent expected, AuthUser guard, String ip) throws SQLException {
        String token = ValidationUtil.trim(rawToken);
        if (!TokenUtil.looksLikeQrToken(token)) {
            AuditService.logQuiet(guard, "SCAN_REJECTED", "OUTPASS", null, "INVALID_FORMAT", ip);
            return new ScanResult(GateDecision.invalid(GateCode.INVALID_FORMAT, "This is not a valid outpass QR code."),
                    null, null, false, null);
        }
        try {
            return Jdbc.inTransaction(c -> {
                Map<String, Object> lock = Jdbc.queryOne(c, "SELECT a.id FROM outpass_qr_tokens t "
                        + "JOIN outpass_applications a ON a.id = t.outpass_id WHERE t.token = ? FOR UPDATE", token);
                LocalDateTime now = LocalDateTime.now();
                ScanResult result = evaluate(c, token, now);
                GateDecision decision = result.getDecision();
                if (lock != null && decision.valid() && expected != null && expected != decision.action()) {
                    decision = GateDecision.invalid(GateCode.STALE_ACTION,
                            "The gate state changed. Scan again to see the correct action.");
                    result = new ScanResult(decision, result.getInfo(), result.getCampusStatus(), false, null);
                }
                if (lock == null || !decision.valid()) {
                    AuditService.log(c, guard, "SCAN_REJECTED", "OUTPASS",
                            lock == null ? null : String.valueOf(lock.get("id")),
                            decision.code() + " token=" + token.substring(0, 6) + "...", ip);
                    return result;
                }
                Map<String, Object> info = result.getInfo();
                long outpassId = Jdbc.toLong(info.get("outpass_id"));
                long studentId = Jdbc.toLong(info.get("student_id"));
                String code = String.valueOf(info.get("outpass_code"));
                String name = String.valueOf(info.get("full_name"));
                Jdbc.insert(c, "INSERT INTO gate_logs (outpass_id, student_id, event_type, event_time, security_id, is_late) "
                        + "VALUES (?,?,?,?,?,?)", outpassId, studentId, decision.action().name(), now, guard.getId(),
                        decision.late() ? 1 : 0);
                if (decision.action() == GateEvent.OUT) {
                    Jdbc.update(c, "UPDATE outpass_applications SET actual_out_time = ? WHERE id = ?", now, outpassId);
                    NotificationService.create(c, Role.STUDENT, studentId, "You left campus (OUT)",
                            "Outpass " + code + ": OUT recorded at " + now.format(TIME) + ". Scan the same QR code when you return.",
                            outpassId, "OUT:" + outpassId);
                } else {
                    Jdbc.update(c, "UPDATE outpass_applications SET status = 'COMPLETED', actual_in_time = ?, returned_late = ? "
                            + "WHERE id = ?", now, decision.late() ? 1 : 0, outpassId);
                    Jdbc.update(c, "UPDATE outpass_qr_tokens SET status = 'USED' WHERE outpass_id = ?", outpassId);
                    Jdbc.update(c, "UPDATE overdue_alerts SET resolved_at = ? WHERE outpass_id = ? AND resolved_at IS NULL",
                            now, outpassId);
                    NotificationService.create(c, Role.STUDENT, studentId, "You are back on campus (IN)",
                            "Outpass " + code + ": IN recorded at " + now.format(TIME) + (decision.late() ? " (late return)." : "."),
                            outpassId, "IN:" + outpassId);
                    if (decision.late()) {
                        NotificationService.createForAllActive(c, Role.WARDEN, "Late return recorded",
                                name + " returned late with outpass " + code + ".", outpassId, "LATE:" + outpassId);
                    }
                }
                AuditService.log(c, guard, "GATE_" + decision.action().name(), "OUTPASS", String.valueOf(outpassId),
                        code + " " + name, ip);
                String campus = decision.action() == GateEvent.OUT ? "OUTSIDE" : "INSIDE";
                return new ScanResult(decision, info, campus, true, now);
            });
        } catch (SQLException e) {
            if (Jdbc.isDuplicateKey(e)) {
                return new ScanResult(GateDecision.invalid(GateCode.ALREADY_COMPLETED,
                        "This gate event was already recorded (duplicate blocked)."), null, null, false, null);
            }
            throw e;
        }
    }

    private static ScanResult evaluate(Connection c, String token, LocalDateTime now) throws SQLException {
        Map<String, Object> info = Jdbc.queryOne(c,
                "SELECT t.status AS token_status, a.id AS outpass_id, a.outpass_code, a.status AS app_status, a.purpose, "
                        + "a.destination, a.departure_time, a.expected_return_time, a.student_id, s.full_name, s.register_no, "
                        + "s.department, s.photo_url, s.status AS student_status, "
                        + "(SELECT COUNT(*) FROM gate_logs g WHERE g.outpass_id = a.id AND g.event_type = 'OUT') AS out_count, "
                        + "(SELECT COUNT(*) FROM gate_logs g WHERE g.outpass_id = a.id AND g.event_type = 'IN') AS in_count "
                        + "FROM outpass_qr_tokens t JOIN outpass_applications a ON a.id = t.outpass_id "
                        + "JOIN students s ON s.id = a.student_id WHERE t.token = ?", token);
        if (info == null) {
            return new ScanResult(GateDecision.invalid(GateCode.UNKNOWN_TOKEN,
                    "Unknown QR code. No outpass matches this token."), null, null, false, null);
        }
        GateDecision decision = GateRules.decide(
                OutpassStatus.valueOf((String) info.get("app_status")),
                (String) info.get("token_status"),
                "ACTIVE".equals(info.get("student_status")),
                now,
                Jdbc.toLocalDateTime(info.get("departure_time")),
                Jdbc.toLocalDateTime(info.get("expected_return_time")),
                Jdbc.toLong(info.get("out_count")) > 0,
                Jdbc.toLong(info.get("in_count")) > 0,
                earlyMinutes());
        String last = GateLogDao.lastEvent(c, Jdbc.toLong(info.get("student_id")));
        String campus = "OUT".equals(last) ? "OUTSIDE" : "INSIDE";
        return new ScanResult(decision, info, campus, false, null);
    }
}
