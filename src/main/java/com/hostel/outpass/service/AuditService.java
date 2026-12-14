package com.hostel.outpass.service;

import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.AuthUser;
import java.sql.Connection;
import java.sql.SQLException;

/** Writes audit_logs rows for important actions. */
public final class AuditService {

    private AuditService() {
    }

    private static String clip(String s, int max) {
        return s == null ? null : (s.length() <= max ? s : s.substring(0, max));
    }

    /** Participates in the caller's transaction. */
    public static void log(Connection c, AuthUser actor, String action, String entityType, String entityId,
                           String details, String ip) throws SQLException {
        Jdbc.insert(c, "INSERT INTO audit_logs (actor_role, actor_id, actor_name, action, entity_type, entity_id, details, ip_address) "
                        + "VALUES (?,?,?,?,?,?,?,?)",
                actor == null ? "SYSTEM" : actor.getRole().name(),
                actor == null ? null : actor.getId(),
                actor == null ? "system" : clip(actor.getFullName(), 100),
                action, entityType, clip(entityId, 40), clip(details, 500), clip(ip, 45));
    }

    /** Stand-alone, never throws: an audit failure must not break the user's action. */
    public static void logQuiet(AuthUser actor, String action, String entityType, String entityId,
                                String details, String ip) {
        try (Connection c = com.hostel.outpass.db.Database.getConnection()) {
            log(c, actor, action, entityType, entityId, details, ip);
        } catch (SQLException e) {
            System.err.println("[Audit] could not write audit log: " + e.getMessage());
        }
    }

    /** For events without a session (failed logins, registration): role and name given explicitly. */
    public static void logAnonymous(String roleLabel, String name, String action, String details, String ip) {
        try (Connection c = com.hostel.outpass.db.Database.getConnection()) {
            Jdbc.insert(c, "INSERT INTO audit_logs (actor_role, actor_id, actor_name, action, details, ip_address) "
                    + "VALUES (?,?,?,?,?,?)", roleLabel, null, clip(name, 100), action, clip(details, 500), clip(ip, 45));
        } catch (SQLException e) {
            System.err.println("[Audit] could not write audit log: " + e.getMessage());
        }
    }
}
