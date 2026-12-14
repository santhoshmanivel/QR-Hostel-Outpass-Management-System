package com.hostel.outpass.service;

import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.Role;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * In-app notifications. One row per recipient so read state is private.
 * A non-null dedupeKey makes creation idempotent (UNIQUE key + INSERT IGNORE).
 */
public final class NotificationService {

    private NotificationService() {
    }

    /** @return true when a new row was created, false when the dedupe key already existed. */
    public static boolean create(Connection c, Role role, long recipientId, String title, String message,
                                 Long outpassId, String dedupeKey) throws SQLException {
        return Jdbc.update(c, "INSERT IGNORE INTO notifications (recipient_role, recipient_id, title, message, outpass_id, dedupe_key) "
                        + "VALUES (?,?,?,?,?,?)", role.name(), recipientId, title, message, outpassId, dedupeKey) == 1;
    }

    /** Sends the same notification to every ACTIVE account of the role (e.g. all wardens). */
    public static int createForAllActive(Connection c, Role role, String title, String message,
                                         Long outpassId, String dedupeBase) throws SQLException {
        int created = 0;
        List<Long> ids = UserDao.activeIds(c, role);
        for (long id : ids) {
            String key = dedupeBase == null ? null : dedupeBase + ":" + role.name() + ":" + id;
            if (create(c, role, id, title, message, outpassId, key)) {
                created++;
            }
        }
        return created;
    }

    public static List<Map<String, Object>> list(Role role, long userId, int limit) throws SQLException {
        return Jdbc.query("SELECT id, title, message, outpass_id, is_read, created_at FROM notifications "
                + "WHERE recipient_role = ? AND recipient_id = ? ORDER BY created_at DESC, id DESC LIMIT "
                + Math.max(1, Math.min(limit, 200)), role.name(), userId);
    }

    public static long unreadCount(Role role, long userId) throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM notifications WHERE recipient_role = ? AND recipient_id = ? AND is_read = 0",
                role.name(), userId);
    }

    public static void markAllRead(Role role, long userId) throws SQLException {
        Jdbc.update("UPDATE notifications SET is_read = 1 WHERE recipient_role = ? AND recipient_id = ? AND is_read = 0",
                role.name(), userId);
    }
}
