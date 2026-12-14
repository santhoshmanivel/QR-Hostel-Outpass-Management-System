package com.hostel.outpass.filter;

import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.model.Role;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Authentication + role-based authorisation for every protected URL area.
 * This runs on the server for every request - hiding buttons in the UI is never the only protection.
 *
 *   /student/*       STUDENT
 *   /warden/*        WARDEN
 *   /admin/*         ADMIN
 *   /security/*      SECURITY
 *   /reports/*       WARDEN or ADMIN
 *   /notifications   any signed-in role
 *
 * The account's ACTIVE status is re-checked on every request, so deactivating a user takes
 * effect immediately even if the user still has an open session.
 */
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        HttpSession session = req.getSession(false);
        AuthUser user = session == null ? null : (AuthUser) session.getAttribute("user");
        boolean ajax = "XMLHttpRequest".equals(req.getHeader("X-Requested-With"));

        if (user == null) {
            deny(req, resp, ajax, HttpServletResponse.SC_UNAUTHORIZED, loginUrlFor(req, path));
            return;
        }
        if (!isAllowed(user.getRole(), path)) {
            if (ajax) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden");
            } else {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "You are not allowed to open this page.");
            }
            return;
        }
        try {
            if (!UserDao.isActive(user.getRole(), user.getId())) {
                session.invalidate();
                deny(req, resp, ajax, HttpServletResponse.SC_UNAUTHORIZED, loginUrlFor(req, path));
                return;
            }
        } catch (SQLException e) {
            throw new ServletException("Could not verify the account", e);
        }
        chain.doFilter(request, response);
    }

    static boolean isAllowed(Role role, String path) {
        if (path.startsWith("/student")) {
            return role == Role.STUDENT;
        }
        if (path.startsWith("/warden")) {
            return role == Role.WARDEN;
        }
        if (path.startsWith("/admin")) {
            return role == Role.ADMIN;
        }
        if (path.startsWith("/security")) {
            return role == Role.SECURITY;
        }
        if (path.startsWith("/reports")) {
            return role == Role.WARDEN || role == Role.ADMIN;
        }
        if (path.startsWith("/notifications")) {
            return true;
        }
        return false;
    }

    private static String loginUrlFor(HttpServletRequest req, String path) {
        String slug = "student";
        if (path.startsWith("/warden") || path.startsWith("/reports")) {
            slug = "warden";
        } else if (path.startsWith("/admin")) {
            slug = "admin";
        } else if (path.startsWith("/security")) {
            slug = "security";
        }
        return req.getContextPath() + "/login/" + slug;
    }

    private static void deny(HttpServletRequest req, HttpServletResponse resp, boolean ajax, int status, String loginUrl)
            throws IOException {
        if (ajax) {
            resp.sendError(status, "Session expired. Please sign in again.");
        } else {
            resp.sendRedirect(loginUrl);
        }
    }
}
