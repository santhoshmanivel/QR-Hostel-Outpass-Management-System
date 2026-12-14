package com.hostel.outpass.model;

import java.io.Serializable;

/** The authenticated principal stored in the HTTP session (never contains the password hash). */
public class AuthUser implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long id;
    private final Role role;
    private final String login;
    private final String fullName;

    public AuthUser(long id, Role role, String login, String fullName) {
        this.id = id;
        this.role = role;
        this.login = login;
        this.fullName = fullName;
    }

    public long getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    public String getLogin() {
        return login;
    }

    public String getFullName() {
        return fullName;
    }

    /** Used by JSP: ${user.roleSlug}. */
    public String getRoleSlug() {
        return role.getSlug();
    }

    public String getRoleLabel() {
        return role.getLabel();
    }
}
