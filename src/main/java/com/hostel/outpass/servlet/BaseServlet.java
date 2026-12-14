package com.hostel.outpass.servlet;

import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.service.BusinessException;
import com.hostel.outpass.service.NotificationService;
import com.hostel.outpass.service.ValidationException;
import com.hostel.outpass.util.Json;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * Shared behaviour for all controllers: routing by path, flash messages, JSON replies and
 * uniform error handling. Subclasses implement get() / post() and may throw checked exceptions.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    protected abstract void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception;

    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    @Override
    protected final void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        dispatch(req, resp, false);
    }

    @Override
    protected final void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        dispatch(req, resp, true);
    }

    private void dispatch(HttpServletRequest req, HttpServletResponse resp, boolean isPost)
            throws ServletException, IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if (isPost) {
                post(req, resp, path);
            } else {
                get(req, resp, path);
            }
        } catch (BusinessException e) {
            if (wantsJson(req)) {
                json(resp, 400, errorBody(e.getMessage()));
            } else {
                flashError(req, e);
                redirectBack(req, resp);
            }
        } catch (SQLException e) {
            log("Database error on " + req.getRequestURI(), e);
            if (wantsJson(req)) {
                json(resp, 500, errorBody("A database error occurred. Please try again."));
            } else {
                flash(req, "danger", "A database error occurred. Please try again or contact the admin.");
                redirectBack(req, resp);
            }
        } catch (ServletException | IOException e) {
            throw e;
        } catch (Exception e) {
            log("Unexpected error on " + req.getRequestURI(), e);
            throw new ServletException(e);
        }
    }

    // ---- helpers ------------------------------------------------------------------------------

    private static Map<String, Object> errorBody(String message) {
        Map<String, Object> m = Json.obj();
        m.put("valid", false);
        m.put("error", message);
        return m;
    }

    protected boolean wantsJson(HttpServletRequest req) {
        return "XMLHttpRequest".equals(req.getHeader("X-Requested-With"));
    }

    protected AuthUser user(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (AuthUser) s.getAttribute("user");
    }

    protected String ip(HttpServletRequest req) {
        return req.getRemoteAddr();
    }

    protected void render(HttpServletRequest req, HttpServletResponse resp, String view) throws Exception {
        AuthUser u = user(req);
        if (u != null) {
            req.setAttribute("unreadCount", NotificationService.unreadCount(u.getRole(), u.getId()));
        }
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, resp);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String contextPath) throws IOException {
        resp.sendRedirect(req.getContextPath() + contextPath);
    }

    /** Where to go after an unexpected failure: the page the user came from (same site only) or home. */
    protected void redirectBack(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String referer = req.getHeader("Referer");
        String base = req.getScheme() + "://" + req.getServerName();
        if (referer != null && referer.startsWith(base) && !referer.contains("\n") && !referer.contains("\r")) {
            resp.sendRedirect(referer);
            return;
        }
        AuthUser u = user(req);
        redirect(req, resp, u == null ? "/" : u.getRole().getHome());
    }

    protected void flash(HttpServletRequest req, String type, String message) {
        HttpSession s = req.getSession(true);
        Map<String, Object> f = Json.obj();
        f.put("type", type);
        f.put("msg", message);
        s.setAttribute("flash", f);
    }

    protected void flashError(HttpServletRequest req, BusinessException e) {
        HttpSession s = req.getSession(true);
        Map<String, Object> f = Json.obj();
        f.put("type", "danger");
        f.put("msg", e.getMessage());
        if (e instanceof ValidationException ve) {
            f.put("list", ve.getErrors());
            f.put("msg", "Please fix the following:");
        }
        s.setAttribute("flash", f);
    }

    /** Puts validation errors on the request so a form page can redisplay them (no redirect). */
    protected void errorsOnRequest(HttpServletRequest req, BusinessException e) {
        if (e instanceof ValidationException ve) {
            req.setAttribute("errors", ve.getErrors());
        } else {
            req.setAttribute("errors", List.of(e.getMessage()));
        }
    }

    protected void json(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getOutputStream().write(Json.toJson(body).getBytes(StandardCharsets.UTF_8));
    }

    protected long longParam(HttpServletRequest req, String name) {
        try {
            return Long.parseLong(req.getParameter(name).trim());
        } catch (RuntimeException e) {
            return -1L;
        }
    }

    protected String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    protected LocalDate dateParam(HttpServletRequest req, String name, LocalDate fallback) {
        String v = req.getParameter(name);
        if (v == null || v.isBlank()) {
            return fallback;
        }
        try {
            return LocalDate.parse(v.trim());
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }
}
