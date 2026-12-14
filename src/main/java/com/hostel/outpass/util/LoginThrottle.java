package com.hostel.outpass.util;

import java.util.concurrent.ConcurrentHashMap;

/** In-memory brute-force protection: 5 failures per key within 15 minutes blocks further attempts. */
public final class LoginThrottle {

    public static final int MAX_FAILURES = 5;
    public static final long WINDOW_MILLIS = 15 * 60 * 1000L;

    private static final class Entry {
        int failures;
        long windowStart;
    }

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    public boolean isBlocked(String key, long nowMillis) {
        Entry e = entries.get(key);
        if (e == null) {
            return false;
        }
        synchronized (e) {
            if (nowMillis - e.windowStart > WINDOW_MILLIS) {
                entries.remove(key, e);
                return false;
            }
            return e.failures >= MAX_FAILURES;
        }
    }

    public void recordFailure(String key, long nowMillis) {
        Entry e = entries.computeIfAbsent(key, k -> {
            Entry n = new Entry();
            n.windowStart = nowMillis;
            return n;
        });
        synchronized (e) {
            if (nowMillis - e.windowStart > WINDOW_MILLIS) {
                e.failures = 0;
                e.windowStart = nowMillis;
            }
            e.failures++;
        }
    }

    public void reset(String key) {
        entries.remove(key);
    }
}
