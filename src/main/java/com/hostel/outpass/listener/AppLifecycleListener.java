package com.hostel.outpass.listener;

import com.hostel.outpass.db.Database;
import com.hostel.outpass.service.EmailService;
import com.hostel.outpass.service.OverdueMonitor;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Starts the overdue scheduler with the web application and stops everything cleanly on shutdown. */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            Database.init();
        } catch (RuntimeException e) {
            System.err.println("[Startup] Database pool could not be created: " + e.getMessage());
        }
        OverdueMonitor.start();
        System.out.println("[Startup] Hostel Outpass Management System started");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        OverdueMonitor.stop();
        EmailService.shutdown();
        Database.shutdown();
        System.out.println("[Shutdown] Hostel Outpass Management System stopped");
    }
}
