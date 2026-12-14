package com.hostel.outpass.model;

/** The four user roles. Each role has its own table, login column and URL area. */
public enum Role {
    STUDENT("students", "register_no", "/student"),
    WARDEN("wardens", "username", "/warden"),
    ADMIN("administrators", "username", "/admin"),
    SECURITY("security_staff", "username", "/security");

    private final String table;
    private final String loginColumn;
    private final String home;

    Role(String table, String loginColumn, String home) {
        this.table = table;
        this.loginColumn = loginColumn;
        this.home = home;
    }

    public String getTable() {
        return table;
    }

    public String getLoginColumn() {
        return loginColumn;
    }

    /** Context-relative landing URL, e.g. "/warden/dashboard". */
    public String getHome() {
        return home + "/dashboard";
    }

    public String getPrefix() {
        return home;
    }

    public String getLabel() {
        return switch (this) {
            case STUDENT -> "Student";
            case WARDEN -> "Warden";
            case ADMIN -> "Admin";
            case SECURITY -> "Security Staff";
        };
    }

    public static Role fromSlug(String s) {
        if (s == null) {
            return null;
        }
        return switch (s.toLowerCase()) {
            case "student" -> STUDENT;
            case "warden" -> WARDEN;
            case "admin" -> ADMIN;
            case "security" -> SECURITY;
            default -> null;
        };
    }

    public String getSlug() {
        return name().toLowerCase();
    }
}
