package com.hostel.outpass.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tiny JDBC helper. Every statement is a PreparedStatement with bound parameters,
 * so user input is never concatenated into SQL. Rows are returned as
 * Map<column label, value> which JSP EL can read directly (${row.full_name}).
 */
public final class Jdbc {

    public interface TxWork<T> {
        T run(Connection c) throws SQLException;
    }

    private Jdbc() {
    }

    // ---- helpers that borrow their own connection --------------------------------------

    public static List<Map<String, Object>> query(String sql, Object... params) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return query(c, sql, params);
        }
    }

    public static Map<String, Object> queryOne(String sql, Object... params) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return queryOne(c, sql, params);
        }
    }

    public static long count(String sql, Object... params) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return count(c, sql, params);
        }
    }

    public static int update(String sql, Object... params) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return update(c, sql, params);
        }
    }

    public static long insert(String sql, Object... params) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return insert(c, sql, params);
        }
    }

    // ---- helpers that use a caller-supplied connection (for transactions) ----------------

    public static List<Map<String, Object>> query(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= n; i++) {
                        row.put(md.getColumnLabel(i), normalise(rs.getObject(i)));
                    }
                    rows.add(row);
                }
                return rows;
            }
        }
    }

    public static Map<String, Object> queryOne(Connection c, String sql, Object... params) throws SQLException {
        List<Map<String, Object>> rows = query(c, sql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public static long count(Connection c, String sql, Object... params) throws SQLException {
        Map<String, Object> row = queryOne(c, sql, params);
        if (row == null) {
            return 0;
        }
        Object v = row.values().iterator().next();
        return v == null ? 0 : ((Number) v).longValue();
    }

    public static int update(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    public static long insert(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : 0L;
            }
        }
    }

    /** Runs the work in a transaction: commit on success, rollback on any exception. */
    public static <T> T inTransaction(TxWork<T> work) throws SQLException {
        try (Connection c = Database.getConnection()) {
            boolean previous = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            } finally {
                c.setAutoCommit(previous);
            }
        }
    }

    // ---- value helpers -------------------------------------------------------------------

    public static LocalDateTime toLocalDateTime(Object v) {
        if (v instanceof Timestamp t) {
            return t.toLocalDateTime();
        }
        if (v instanceof LocalDateTime l) {
            return l;
        }
        return null;
    }

    public static long toLong(Object v) {
        return v == null ? 0L : ((Number) v).longValue();
    }

    public static boolean isDuplicateKey(SQLException e) {
        SQLException cur = e;
        while (cur != null) {
            if (cur.getErrorCode() == 1062 || "23000".equals(cur.getSQLState())) {
                return true;
            }
            cur = cur.getNextException();
        }
        return false;
    }

    private static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof LocalDateTime ldt) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(ldt));
            } else if (p instanceof LocalDate ld) {
                ps.setDate(i + 1, java.sql.Date.valueOf(ld));
            } else if (p instanceof Enum<?> en) {
                ps.setString(i + 1, en.name());
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    /** Converts java.time values to java.sql types (JSTL fmt:formatDate) and booleans to 0/1. */
    private static Object normalise(Object v) {
        if (v instanceof Boolean b) {
            return b ? 1 : 0; // TINYINT(1) flags: keep numeric so JSP EL comparisons are safe
        }
        if (v instanceof LocalDateTime ldt) {
            return Timestamp.valueOf(ldt);
        }
        if (v instanceof LocalDate ld) {
            return java.sql.Date.valueOf(ld);
        }
        return v;
    }
}
