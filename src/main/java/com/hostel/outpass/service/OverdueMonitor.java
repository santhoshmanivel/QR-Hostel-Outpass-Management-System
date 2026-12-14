package com.hostel.outpass.service;

import com.hostel.outpass.util.AppConfig;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Periodically runs OverdueService. Started and stopped by AppLifecycleListener so the thread
 * never outlives the web application (important when redeploying in Tomcat).
 */
public final class OverdueMonitor {

    private static ScheduledExecutorService scheduler;
    private static volatile LocalDateTime lastRunAt;
    private static volatile String lastResult = "Not run yet";

    private OverdueMonitor() {
    }

    public static synchronized void start() {
        if (scheduler != null) {
            return;
        }
        int interval = Math.max(10, AppConfig.getInt("overdue.interval.seconds", 60));
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "outpass-overdue-monitor");
            t.setDaemon(true);
            return t;
        });
        // fixed DELAY: a slow run can never overlap the next one
        scheduler.scheduleWithFixedDelay(OverdueMonitor::runSafely, 10, interval, TimeUnit.SECONDS);
        System.out.println("[OverdueMonitor] started, interval " + interval + "s");
    }

    public static synchronized void stop() {
        if (scheduler == null) {
            return;
        }
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        scheduler = null;
        System.out.println("[OverdueMonitor] stopped");
    }

    /** Never lets an exception escape: an uncaught exception would silently cancel all future runs. */
    static void runSafely() {
        try {
            runNow();
        } catch (Throwable t) {
            lastRunAt = LocalDateTime.now();
            lastResult = "ERROR: " + t.getMessage();
            System.err.println("[OverdueMonitor] run failed: " + t);
        }
    }

    /** Runs a check immediately (also used by the admin "Run check now" button). */
    public static synchronized OverdueService.RunResult runNow() throws java.sql.SQLException {
        LocalDateTime now = LocalDateTime.now();
        OverdueService.RunResult r = OverdueService.runOnce(now);
        lastRunAt = now;
        lastResult = r.newlyOverdue() + " newly overdue, " + r.expired() + " expired";
        return r;
    }

    public static LocalDateTime getLastRunAt() {
        return lastRunAt;
    }

    public static String getLastResult() {
        return lastResult;
    }

    public static boolean isRunning() {
        return scheduler != null && !scheduler.isShutdown();
    }
}
