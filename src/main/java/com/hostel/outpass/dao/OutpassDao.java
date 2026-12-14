package com.hostel.outpass.dao;

import com.hostel.outpass.db.Jdbc;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Queries on outpass_applications and outpass_qr_tokens. */
public final class OutpassDao {

    /** Columns shared by most list/detail queries (student info is joined, not duplicated in the table). */
    private static final String SELECT_JOINED =
            "SELECT a.id, a.outpass_code, a.student_id, a.purpose, a.destination, a.departure_time, a.expected_return_time, "
                    + "a.remarks, a.status, a.decision_remarks, a.decided_at, a.actual_out_time, a.actual_in_time, a.returned_late, "
                    + "a.created_at, s.full_name, s.register_no, s.department, s.year_of_study, s.phone, s.email, s.photo_url, "
                    + "w.full_name AS warden_name, a.parent_phone, a.parent_verified, a.parent_verified_at, a.parent_verify_note, "
                    + "pw.full_name AS parent_verified_by_name "
                    + "FROM outpass_applications a JOIN students s ON s.id = a.student_id "
                    + "LEFT JOIN wardens w ON w.id = a.decided_by_warden_id "
                    + "LEFT JOIN wardens pw ON pw.id = a.parent_verified_by ";

    private OutpassDao() {
    }

    public static Map<String, Object> find(long id) throws SQLException {
        return Jdbc.queryOne(SELECT_JOINED + "WHERE a.id = ?", id);
    }

    public static Map<String, Object> findByCode(String code) throws SQLException {
        return Jdbc.queryOne(SELECT_JOINED + "WHERE a.outpass_code = ?", code);
    }

    public static List<Map<String, Object>> listByStudent(long studentId) throws SQLException {
        return Jdbc.query(SELECT_JOINED + "WHERE a.student_id = ? ORDER BY a.created_at DESC LIMIT 200", studentId);
    }

    /**
     * Flexible search used by warden history, admin application list and report search.
     * Conditions are fixed SQL fragments; every value is a bound parameter.
     */
    public static List<Map<String, Object>> search(String status, String q, LocalDate from, LocalDate to,
                                                   boolean decidedOnly, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_JOINED).append("WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (status != null && !status.isEmpty()) {
            sql.append("AND a.status = ? ");
            p.add(status);
        }
        if (decidedOnly) {
            sql.append("AND a.decided_at IS NOT NULL ");
        }
        if (q != null && !q.isEmpty()) {
            String like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append("AND (s.register_no LIKE ? OR a.outpass_code LIKE ? OR s.full_name LIKE ?) ");
            p.add(like);
            p.add(like);
            p.add(like);
        }
        if (from != null) {
            sql.append("AND a.created_at >= ? ");
            p.add(from.atStartOfDay());
        }
        if (to != null) {
            sql.append("AND a.created_at < ? ");
            p.add(to.plusDays(1).atStartOfDay());
        }
        sql.append("ORDER BY a.created_at DESC LIMIT ").append(Math.max(1, Math.min(limit, 1000)));
        return Jdbc.query(sql.toString(), p.toArray());
    }

    public static List<Map<String, Object>> pending() throws SQLException {
        return Jdbc.query(SELECT_JOINED + "WHERE a.status = 'PENDING' ORDER BY a.departure_time ASC LIMIT 500");
    }

    /** Open overdue cases (student still outside). Minutes overdue are computed against the Java clock. */
    public static List<Map<String, Object>> overdueOpen(LocalDateTime now) throws SQLException {
        return Jdbc.query("SELECT a.id, a.outpass_code, a.destination, a.expected_return_time, a.actual_out_time, "
                + "s.full_name, s.register_no, s.phone, s.department, o.detected_at, "
                + "TIMESTAMPDIFF(MINUTE, a.expected_return_time, ?) AS minutes_overdue "
                + "FROM overdue_alerts o JOIN outpass_applications a ON a.id = o.outpass_id "
                + "JOIN students s ON s.id = o.student_id "
                + "WHERE o.resolved_at IS NULL AND a.status = 'OVERDUE' ORDER BY a.expected_return_time ASC", now);
    }

    public static boolean hasOverdue(long studentId) throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM outpass_applications WHERE student_id = ? AND status = 'OVERDUE'", studentId) > 0;
    }

    /** True when the student already has a pending/approved/overdue pass overlapping the requested window. */
    public static boolean hasOverlap(Connection c, long studentId, LocalDateTime dep, LocalDateTime ret) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM outpass_applications WHERE student_id = ? "
                + "AND status IN ('PENDING','APPROVED','OVERDUE') AND departure_time < ? AND expected_return_time > ?",
                studentId, ret, dep) > 0;
    }

    public static long insert(Connection c, String code, long studentId, String purpose, String destination,
                              LocalDateTime dep, LocalDateTime ret, String remarks, String parentPhone) throws SQLException {
        return Jdbc.insert(c, "INSERT INTO outpass_applications (outpass_code, student_id, purpose, destination, "
                + "departure_time, expected_return_time, remarks, parent_phone, status) VALUES (?,?,?,?,?,?,?,?, 'PENDING')",
                code, studentId, purpose, destination, dep, ret, (remarks == null || remarks.isEmpty()) ? null : remarks, parentPhone);
    }

    public static Map<String, Object> lockForUpdate(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, "SELECT id, student_id, outpass_code, status, departure_time, expected_return_time, parent_phone, parent_verified "
                + "FROM outpass_applications WHERE id = ? FOR UPDATE", id);
    }

    public static Map<String, Object> qrToken(long outpassId) throws SQLException {
        return Jdbc.queryOne("SELECT token, status, expires_at FROM outpass_qr_tokens WHERE outpass_id = ?", outpassId);
    }

    public static Map<String, Object> statusCounts() throws SQLException {
        return Jdbc.queryOne("SELECT COUNT(*) AS total, "
                + "COALESCE(SUM(status='PENDING'),0) AS pending, COALESCE(SUM(status='APPROVED'),0) AS approved, "
                + "COALESCE(SUM(status='REJECTED'),0) AS rejected, COALESCE(SUM(status='COMPLETED'),0) AS completed, "
                + "COALESCE(SUM(status='OVERDUE'),0) AS overdue, COALESCE(SUM(status='CANCELLED'),0) AS cancelled, "
                + "COALESCE(SUM(status='REVOKED'),0) AS revoked, COALESCE(SUM(status='EXPIRED'),0) AS expired "
                + "FROM outpass_applications");
    }

    public static Map<String, Object> studentCounts(long studentId) throws SQLException {
        return Jdbc.queryOne("SELECT COUNT(*) AS total, "
                + "COALESCE(SUM(status='PENDING'),0) AS pending, COALESCE(SUM(status='APPROVED'),0) AS approved, "
                + "COALESCE(SUM(status='REJECTED'),0) AS rejected, COALESCE(SUM(status='COMPLETED'),0) AS completed, "
                + "COALESCE(SUM(status='OVERDUE'),0) AS overdue FROM outpass_applications WHERE student_id = ?", studentId);
    }
}
