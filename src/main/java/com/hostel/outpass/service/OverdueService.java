package com.hostel.outpass.service;

import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.Role;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Overdue detection. The database and gate_logs are the source of truth:
 * overdue = approved + OUT recorded + no IN + expected return time passed.
 */
public final class OverdueService {

    private static final DateTimeFormatter HUMAN = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    /** Summary of one monitor run. */
    public record RunResult(int newlyOverdue, int expired) {
    }

    private OverdueService() {
    }

    public static RunResult runOnce(LocalDateTime now) throws SQLException {
        int detected = 0;
        List<Map<String, Object>> candidates = Jdbc.query(
                "SELECT a.id, a.student_id, a.outpass_code, a.expected_return_time, s.full_name, s.register_no, s.email "
                        + "FROM outpass_applications a JOIN students s ON s.id = a.student_id "
                        + "WHERE a.status = 'APPROVED' AND a.expected_return_time < ? "
                        + "AND EXISTS (SELECT 1 FROM gate_logs g WHERE g.outpass_id = a.id AND g.event_type = 'OUT') "
                        + "AND NOT EXISTS (SELECT 1 FROM gate_logs g WHERE g.outpass_id = a.id AND g.event_type = 'IN')", now);
        for (Map<String, Object> cand : candidates) {
            try {
                if (markOverdue(cand, now)) {
                    detected++;
                }
            } catch (SQLException e) {
                System.err.println("[Overdue] could not process outpass " + cand.get("outpass_code") + ": " + e.getMessage());
            }
        }
        int expired = expireUnused(now);
        return new RunResult(detected, expired);
    }

    /** @return true when this call created the overdue alert (false if it already existed) */
    private static boolean markOverdue(Map<String, Object> cand, LocalDateTime now) throws SQLException {
        final long id = Jdbc.toLong(cand.get("id"));
        final long studentId = Jdbc.toLong(cand.get("student_id"));
        final String code = String.valueOf(cand.get("outpass_code"));
        final String name = String.valueOf(cand.get("full_name"));
        final String reg = String.valueOf(cand.get("register_no"));
        final String due = Jdbc.toLocalDateTime(cand.get("expected_return_time")).format(HUMAN);

        boolean created = Jdbc.inTransaction(c -> {
            int changed = Jdbc.update(c, "UPDATE outpass_applications SET status = 'OVERDUE' WHERE id = ? AND status = 'APPROVED'", id);
            if (changed == 0) {
                return false;
            }
            // UNIQUE(outpass_id) guarantees exactly one alert per outpass
            int inserted = Jdbc.update(c, "INSERT IGNORE INTO overdue_alerts (outpass_id, student_id, detected_at) VALUES (?,?,?)",
                    id, studentId, now);
            if (inserted == 0) {
                return false;
            }
            String key = "OVERDUE:" + id;
            NotificationService.create(c, Role.STUDENT, studentId, "Overdue return",
                    "Your outpass " + code + " was due back at " + due + ". Return to campus and report to the gate immediately.",
                    id, key + ":STUDENT:" + studentId);
            String staffMsg = name + " (" + reg + ") has not returned. Outpass " + code + " was due at " + due + ".";
            NotificationService.createForAllActive(c, Role.WARDEN, "Student overdue", staffMsg, id, key);
            NotificationService.createForAllActive(c, Role.ADMIN, "Student overdue", staffMsg, id, key);
            NotificationService.createForAllActive(c, Role.SECURITY, "Student overdue", staffMsg, id, key);
            AuditService.log(c, null, "OVERDUE_DETECTED", "OUTPASS", String.valueOf(id), code + " " + reg, null);
            return true;
        });

        if (created && EmailService.isEnabled()) {
            EmailService.sendAsync((String) cand.get("email"), "[Hostel Outpass] Overdue return",
                    "Your outpass " + code + " was due back at " + due + ". Please return to campus immediately.");
            Jdbc.update("UPDATE overdue_alerts SET email_sent = 1 WHERE outpass_id = ?", id);
        }
        return created;
    }

    /** Unused passes whose window has ended can never be used: mark them EXPIRED and expire their tokens. */
    private static int expireUnused(LocalDateTime now) throws SQLException {
        return Jdbc.inTransaction(c -> {
            int n = Jdbc.update(c, "UPDATE outpass_applications a SET a.status = 'EXPIRED' "
                    + "WHERE a.status IN ('PENDING','APPROVED') AND a.expected_return_time < ? "
                    + "AND NOT EXISTS (SELECT 1 FROM gate_logs g WHERE g.outpass_id = a.id AND g.event_type = 'OUT')", now);
            if (n > 0) {
                Jdbc.update(c, "UPDATE outpass_qr_tokens t JOIN outpass_applications a ON a.id = t.outpass_id "
                        + "SET t.status = 'EXPIRED' WHERE a.status = 'EXPIRED' AND t.status = 'ACTIVE'");
            }
            return n;
        });
    }

    /** Wardens/admins also get a count of open cases on dashboards via OutpassDao.overdueOpen. */
    public static long openCount() throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM overdue_alerts WHERE resolved_at IS NULL");
    }

    /** Used by tests and the admin dashboard. */
    public static List<Long> activeWardenIds() throws SQLException {
        return Jdbc.inTransaction(c -> UserDao.activeIds(c, Role.WARDEN));
    }
}
