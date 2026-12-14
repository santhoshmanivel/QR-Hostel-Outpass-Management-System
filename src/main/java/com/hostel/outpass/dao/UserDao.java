package com.hostel.outpass.dao;

import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.Role;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Data access for the four account tables. Table and column names come from the Role enum
 * (never from user input); all values are bound parameters.
 */
public final class UserDao {

    private UserDao() {
    }

    public static Map<String, Object> findForLogin(Role role, String login) throws SQLException {
        return Jdbc.queryOne("SELECT id, " + role.getLoginColumn() + " AS login, full_name, password_hash, status FROM "
                + role.getTable() + " WHERE " + role.getLoginColumn() + " = ?", login);
    }

    public static boolean isActive(Role role, long id) throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM " + role.getTable() + " WHERE id = ? AND status = 'ACTIVE'", id) == 1;
    }

    public static Map<String, Object> findStudent(long id) throws SQLException {
        return Jdbc.queryOne("SELECT id, register_no, full_name, department, year_of_study, email, phone, photo_url, status, created_at "
                + "FROM students WHERE id = ?", id);
    }

    public static String getPasswordHash(Role role, long id) throws SQLException {
        Map<String, Object> row = Jdbc.queryOne("SELECT password_hash FROM " + role.getTable() + " WHERE id = ?", id);
        return row == null ? null : (String) row.get("password_hash");
    }

    public static void updatePassword(Role role, long id, String hash) throws SQLException {
        Jdbc.update("UPDATE " + role.getTable() + " SET password_hash = ? WHERE id = ?", hash, id);
    }

    public static boolean studentRegisterNoExists(String registerNo) throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM students WHERE register_no = ?", registerNo) > 0;
    }

    public static boolean studentEmailExists(String email, long exceptId) throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM students WHERE email = ? AND id <> ?", email, exceptId) > 0;
    }

    public static boolean staffExists(Role role, String username, String email) throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM " + role.getTable() + " WHERE username = ? OR email = ?", username, email) > 0;
    }

    public static long insertStudent(String registerNo, String fullName, String department, int year,
                                     String email, String phone, String passwordHash) throws SQLException {
        return Jdbc.insert("INSERT INTO students (register_no, full_name, department, year_of_study, email, phone, password_hash) "
                + "VALUES (?,?,?,?,?,?,?)", registerNo, fullName, department, year, email, phone, passwordHash);
    }

    public static long insertStaff(Role role, String username, String fullName, String email, String phone,
                                   String passwordHash) throws SQLException {
        return Jdbc.insert("INSERT INTO " + role.getTable() + " (username, full_name, email, phone, password_hash) VALUES (?,?,?,?,?)",
                username, fullName, email, phone, passwordHash);
    }

    public static void updateStudentProfile(long id, String email, String phone, String photoUrl) throws SQLException {
        Jdbc.update("UPDATE students SET email = ?, phone = ?, photo_url = ? WHERE id = ?",
                email, phone, (photoUrl == null || photoUrl.isEmpty()) ? null : photoUrl, id);
    }

    public static int setStatus(Role role, long id, String status) throws SQLException {
        return Jdbc.update("UPDATE " + role.getTable() + " SET status = ? WHERE id = ?", status, id);
    }

    public static Map<String, Object> findBasic(Role role, long id) throws SQLException {
        String login = role.getLoginColumn();
        return Jdbc.queryOne("SELECT id, " + login + " AS login, full_name, email, status FROM " + role.getTable()
                + " WHERE id = ?", id);
    }

    public static List<Map<String, Object>> list(Role role, String q) throws SQLException {
        String like = "%" + (q == null ? "" : q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")) + "%";
        if (role == Role.STUDENT) {
            return Jdbc.query("SELECT id, register_no AS login, full_name, department, year_of_study, email, phone, status, created_at "
                    + "FROM students WHERE register_no LIKE ? OR full_name LIKE ? OR email LIKE ? ORDER BY created_at DESC LIMIT 500",
                    like, like, like);
        }
        return Jdbc.query("SELECT id, username AS login, full_name, email, phone, status, created_at FROM " + role.getTable()
                + " WHERE username LIKE ? OR full_name LIKE ? OR email LIKE ? ORDER BY created_at DESC LIMIT 500",
                like, like, like);
    }

    public static long countAdmins() throws SQLException {
        return Jdbc.count("SELECT COUNT(*) FROM administrators");
    }

    public static long countAdminsIn(Connection c) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM administrators");
    }

    public static List<Long> activeIds(Connection c, Role role) throws SQLException {
        List<Long> ids = new ArrayList<>();
        for (Map<String, Object> r : Jdbc.query(c, "SELECT id FROM " + role.getTable() + " WHERE status = 'ACTIVE'")) {
            ids.add(Jdbc.toLong(r.get("id")));
        }
        return ids;
    }

    public static Map<String, Object> studentContact(Connection c, long id) throws SQLException {
        return Jdbc.queryOne(c, "SELECT full_name, email, register_no FROM students WHERE id = ?", id);
    }
}
