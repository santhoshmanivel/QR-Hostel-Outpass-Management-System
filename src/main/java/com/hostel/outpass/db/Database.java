package com.hostel.outpass.db;

import com.hostel.outpass.util.AppConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;

/** Connection pool (HikariCP). Credentials come from environment variables or outpass.properties. */
public final class Database {

    private static volatile HikariDataSource dataSource;

    private Database() {
    }

    public static synchronized void init() {
        if (dataSource != null) {
            return;
        }
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(AppConfig.get("db.url",
                "jdbc:mysql://localhost:3306/hostel_outpass_db?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"));
        cfg.setUsername(AppConfig.get("db.user", "outpass_app"));
        cfg.setPassword(AppConfig.get("db.password", ""));
        cfg.setDriverClassName("com.mysql.cj.jdbc.Driver");
        cfg.setPoolName("outpass-pool");
        cfg.setMaximumPoolSize(10);
        cfg.setMinimumIdle(1);
        cfg.setConnectionTimeout(5000);
        // Do not fail application start-up if MySQL is temporarily down.
        cfg.setInitializationFailTimeout(-1);
        dataSource = new HikariDataSource(cfg);
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            init();
        }
        return dataSource.getConnection();
    }

    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
