package com.hostel.outpass.dao;

import com.hostel.outpass.db.Database;
import com.hostel.outpass.db.Jdbc;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Queries on gate_logs. The log is the source of truth for whether a student is inside or outside. */
public final class GateLogDao {

    private static final String SELECT_JOINED =
            "SELECT g.id, g.event_type, g.event_time, g.is_late, a.outpass_code, a.destination, "
                    + "s.full_name, s.register_no, k.full_name AS security_name "
                    + "FROM gate_logs g JOIN outpass_applications a ON a.id = g.outpass_id "
                    + "JOIN students s ON s.id = g.student_id JOIN security_staff k ON k.id = g.security_id ";

    private GateLogDao() {
    }

    public static List<Map<String, Object>> forStudent(long studentId, int limit) throws SQLException {
        return Jdbc.query(SELECT_JOINED + "WHERE g.student_id = ? ORDER BY g.event_time DESC, g.id DESC LIMIT "
                + Math.max(1, Math.min(limit, 500)), studentId);
    }

    public static List<Map<String, Object>> search(String q, String type, LocalDate from, LocalDate to, int limit)
            throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_JOINED).append("WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (q != null && !q.isEmpty()) {
            String like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append("AND (s.register_no LIKE ? OR a.outpass_code LIKE ? OR s.full_name LIKE ?) ");
            p.add(like);
            p.add(like);
            p.add(like);
        }
        if ("OUT".equals(type) || "IN".equals(type)) {
            sql.append("AND g.event_type = ? ");
            p.add(type);
        }
        if (from != null) {
            sql.append("AND g.event_time >= ? ");
            p.add(from.atStartOfDay());
        }
        if (to != null) {
            sql.append("AND g.event_time < ? ");
            p.add(to.plusDays(1).atStartOfDay());
        }
        sql.append("ORDER BY g.event_time DESC, g.id DESC LIMIT ").append(Math.max(1, Math.min(limit, 2000)));
        return Jdbc.query(sql.toString(), p.toArray());
    }

    /** Students whose latest valid event is OUT without a matching IN. */
    public static List<Map<String, Object>> currentlyOutside() throws SQLException {
        return Jdbc.query("SELECT a.outpass_code, a.destination, a.expected_return_time, a.status, g.event_time AS out_time, "
                + "s.full_name, s.register_no FROM gate_logs g JOIN outpass_applications a ON a.id = g.outpass_id "
                + "JOIN students s ON s.id = g.student_id WHERE g.event_type = 'OUT' AND NOT EXISTS "
                + "(SELECT 1 FROM gate_logs i WHERE i.outpass_id = g.outpass_id AND i.event_type = 'IN') "
                + "ORDER BY g.event_time DESC");
    }

    /** Returns "OUT", "IN" or null when the student has no gate history. */
    public static String lastEvent(Connection c, long studentId) throws SQLException {
        Map<String, Object> r = Jdbc.queryOne(c, "SELECT event_type FROM gate_logs WHERE student_id = ? "
                + "ORDER BY event_time DESC, id DESC LIMIT 1", studentId);
        return r == null ? null : (String) r.get("event_type");
    }

    /** INSIDE or OUTSIDE derived from the latest gate event. */
    public static String campusStatus(long studentId) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return "OUT".equals(lastEvent(c, studentId)) ? "OUTSIDE" : "INSIDE";
        }
    }
}
