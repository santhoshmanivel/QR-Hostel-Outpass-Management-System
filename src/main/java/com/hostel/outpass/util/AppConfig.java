package com.hostel.outpass.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Central configuration. Lookup order for a key such as "db.url":
 * 1. environment variable OUTPASS_DB_URL
 * 2. JVM system property  (-Ddb.url=...)
 * 3. classpath file outpass.properties (copied from outpass.properties.template)
 * 4. the supplied default
 * No credentials are hard-coded anywhere in the source code.
 */
public final class AppConfig {

    private static final Properties FILE = new Properties();

    static {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("outpass.properties")) {
            if (in != null) {
                FILE.load(in);
            }
        } catch (IOException e) {
            System.err.println("[AppConfig] Could not read outpass.properties: " + e.getMessage());
        }
    }

    private AppConfig() {
    }

    public static String envName(String key) {
        return "OUTPASS_" + key.toUpperCase().replace('.', '_');
    }

    public static String get(String key, String defaultValue) {
        String v = System.getenv(envName(key));
        if (v == null || v.isBlank()) {
            v = System.getProperty(key);
        }
        if (v == null || v.isBlank()) {
            v = FILE.getProperty(key);
        }
        return (v == null || v.isBlank()) ? defaultValue : v.trim();
    }

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static boolean getBool(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }
}
