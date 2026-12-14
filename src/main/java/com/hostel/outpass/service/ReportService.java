package com.hostel.outpass.service;

import com.hostel.outpass.dao.OutpassDao;
import com.hostel.outpass.db.Jdbc;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Dashboard counters, date-wise report and audit log search. */
public final class ReportService {

    private ReportService() {
    }

    public static Map<String, Object> summary() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>(OutpassDao.statusCounts());
        m.put("students", Jdbc.count("SELECT COUNT(*) FROM students"));
        m.put("wardens", Jdbc.count("SELECT COUNT(*) FROM wardens"));
        m.put("security_staff", Jdbc.count("SELECT COUNT(*) FROM security_staff"));
        m.put("outside_now", Jdbc.count("SELECT COUNT(*) FROM gate_logs g WHERE g.event_type = 'OUT' AND NOT EXISTS "
                + "(SELECT 1 FROM gate_logs i WHERE i.outpass_id = g.outpass_id AND i.event_type = 'IN')"));
        m.put("open_overdue", OverdueService.openCount());
        m.put("gate_events", Jdbc.count("SELECT COUNT(*) FROM gate_logs"));
        return m;
    }

    /** One row per day: applications created, decisions and gate events. Newest day first. */
    public static List<Map<String, Object>> dateWise(LocalDate from, LocalDate to) throws SQLException {
        TreeMap<String, Map<String, Object>> byDay = new TreeMap<>();
        for (Map<String, Object> r : Jdbc.query("SELECT DATE(created_at) AS day, COUNT(*) AS applications, "
                + "COALESCE(SUM(decided_at IS NOT NULL AND status <> 'REJECTED'),0) AS approved, "
                + "COALESCE(SUM(status = 'REJECTED'),0) AS rejected FROM outpass_applications "
                + "WHERE created_at >= ? AND created_at < ? GROUP BY DATE(created_at)",
                from.atStartOfDay(), to.plusDays(1).atStartOfDay())) {
            Map<String, Object> row = new LinkedHashMap<>(r);
            row.put("outs", 0L);
            row.put("ins", 0L);
            byDay.put(String.valueOf(r.get("day")), row);
        }
        for (Map<String, Object> r : Jdbc.query("SELECT DATE(event_time) AS day, "
                + "COALESCE(SUM(event_type = 'OUT'),0) AS outs, COALESCE(SUM(event_type = 'IN'),0) AS ins FROM gate_logs "
                + "WHERE event_time >= ? AND event_time < ? GROUP BY DATE(event_time)",
                from.atStartOfDay(), to.plusDays(1).atStartOfDay())) {
            String key = String.valueOf(r.get("day"));
            Map<String, Object> row = byDay.computeIfAbsent(key, k -> {
                Map<String, Object> n = new LinkedHashMap<>();
                n.put("day", r.get("day"));
                n.put("applications", 0L);
                n.put("approved", 0L);
                n.put("rejected", 0L);
                return n;
            });
            row.put("outs", r.get("outs"));
            row.put("ins", r.get("ins"));
        }
        List<Map<String, Object>> out = new ArrayList<>(byDay.descendingMap().values());
        return out;
    }

    public static List<Map<String, Object>> auditLogs(String action, String q, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT id, actor_role, actor_name, action, entity_type, entity_id, details, "
                + "ip_address, created_at FROM audit_logs WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (action != null && !action.isEmpty()) {
            sql.append("AND action = ? ");
            p.add(action);
        }
        if (q != null && !q.isEmpty()) {
            String like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append("AND (actor_name LIKE ? OR details LIKE ? OR entity_id LIKE ?) ");
            p.add(like);
            p.add(like);
            p.add(like);
        }
        sql.append("ORDER BY id DESC LIMIT ").append(Math.max(1, Math.min(limit, 1000)));
        return Jdbc.query(sql.toString(), p.toArray());
    }

    public static List<Map<String, Object>> auditActions() throws SQLException {
        return Jdbc.query("SELECT DISTINCT action FROM audit_logs ORDER BY action");
    }
}
