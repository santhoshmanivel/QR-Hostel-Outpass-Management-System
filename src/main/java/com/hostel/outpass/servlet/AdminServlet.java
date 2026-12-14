package com.hostel.outpass.servlet;

import com.hostel.outpass.dao.GateLogDao;
import com.hostel.outpass.dao.OutpassDao;
import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.model.Role;
import com.hostel.outpass.service.BusinessException;
import com.hostel.outpass.service.OutpassService;
import com.hostel.outpass.service.OverdueMonitor;
import com.hostel.outpass.service.OverdueService;
import com.hostel.outpass.service.ReportService;
import com.hostel.outpass.service.UserService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Administrator area: accounts, all applications, gate logs, overdue, audit log. */
@WebServlet(name = "AdminServlet", urlPatterns = {"/admin/*"})
public class AdminServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** Only student, warden and security accounts can be managed from the UI. */
    private Role managedRole(HttpServletRequest req) {
        Role r = Role.fromSlug(req.getParameter("type"));
        return (r == null || r == Role.ADMIN) ? Role.STUDENT : r;
    }

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        switch (path) {
            case "/dashboard" -> {
                req.setAttribute("summary", ReportService.summary());
                req.setAttribute("overdue", OutpassDao.overdueOpen(LocalDateTime.now()));
                req.setAttribute("monitorRunning", OverdueMonitor.isRunning());
                LocalDateTime lastRun = OverdueMonitor.getLastRunAt();
                req.setAttribute("monitorLastRun", lastRun == null ? null : java.sql.Timestamp.valueOf(lastRun));
                req.setAttribute("monitorLastResult", OverdueMonitor.getLastResult());
                render(req, resp, "admin/dashboard");
            }
            case "/users" -> {
                Role role = managedRole(req);
                String q = param(req, "q");
                req.setAttribute("type", role.getSlug());
                req.setAttribute("typeLabel", role.getLabel());
                req.setAttribute("q", q);
                req.setAttribute("users", UserDao.list(role, q));
                render(req, resp, "admin/users");
            }
            case "/users/new" -> {
                Role role = Role.STUDENT; // administrators can only create student accounts
                req.setAttribute("type", role.getSlug());
                req.setAttribute("typeLabel", role.getLabel());
                req.setAttribute("departments", UserService.DEPARTMENTS);
                render(req, resp, "admin/user-new");
            }
            case "/applications" -> {
                String status = WardenServlet.statusParam(req);
                String q = param(req, "q");
                LocalDate from = dateParam(req, "from", null);
                LocalDate to = dateParam(req, "to", null);
                req.setAttribute("status", status);
                req.setAttribute("q", q);
                req.setAttribute("from", from);
                req.setAttribute("to", to);
                req.setAttribute("rows", OutpassDao.search(status, q, from, to, false, 500));
                render(req, resp, "admin/applications");
            }
            case "/application" -> {
                Map<String, Object> o = OutpassDao.find(longParam(req, "id"));
                if (o == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Application not found.");
                    return;
                }
                req.setAttribute("o", o);
                req.setAttribute("gateLogs", GateLogDao.search(String.valueOf(o.get("outpass_code")), "", null, null, 10));
                req.setAttribute("canRevoke", "APPROVED".equals(o.get("status")) && o.get("actual_out_time") == null);
                render(req, resp, "admin/application");
            }
            case "/gate-logs" -> {
                String q = param(req, "q");
                String type = param(req, "type");
                LocalDate from = dateParam(req, "from", null);
                LocalDate to = dateParam(req, "to", null);
                req.setAttribute("q", q);
                req.setAttribute("type", type);
                req.setAttribute("from", from);
                req.setAttribute("to", to);
                req.setAttribute("rows", GateLogDao.search(q, type, from, to, 500));
                req.setAttribute("outside", GateLogDao.currentlyOutside());
                render(req, resp, "admin/gate-logs");
            }
            case "/overdue" -> {
                req.setAttribute("overdue", OutpassDao.overdueOpen(LocalDateTime.now()));
                render(req, resp, "admin/overdue");
            }
            case "/audit" -> {
                String action = param(req, "action");
                String q = param(req, "q");
                req.setAttribute("action", action);
                req.setAttribute("q", q);
                req.setAttribute("actions", ReportService.auditActions());
                req.setAttribute("rows", ReportService.auditLogs(action, q, 300));
                render(req, resp, "admin/audit");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        switch (path) {
            case "/users/new" -> createUser(req, resp);
            case "/users/status" -> {
                Role role = managedRole(req);
                boolean active = "true".equals(req.getParameter("active"));
                UserService.setStatus(user(req), role, longParam(req, "id"), active, ip(req));
                flash(req, "success", "Account " + (active ? "activated." : "deactivated."));
                redirect(req, resp, "/admin/users?type=" + role.getSlug());
            }
            case "/users/reset-password" -> {
                Role role = managedRole(req);
                UserService.resetPassword(user(req), role, longParam(req, "id"), req.getParameter("password"), ip(req));
                flash(req, "success", "Password reset. Share the new password with the user securely.");
                redirect(req, resp, "/admin/users?type=" + role.getSlug());
            }
            case "/overdue/run" -> {
                OverdueService.RunResult r = OverdueMonitor.runNow();
                flash(req, "success", "Overdue check finished: " + r.newlyOverdue() + " newly overdue, "
                        + r.expired() + " expired.");
                redirect(req, resp, "/admin/dashboard");
            }
            case "/revoke" -> {
                long id = longParam(req, "id");
                OutpassService.revoke(user(req), id, param(req, "reason"), ip(req));
                flash(req, "success", "Outpass revoked.");
                redirect(req, resp, "/admin/application?id=" + id);
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Administrators can only create STUDENT accounts (the "type" parameter is ignored on purpose). */
    private void createUser(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Role role = Role.STUDENT;
        try {
            UserService.registerStudent(user(req), param(req, "registerNo"), param(req, "fullName"),
                    param(req, "department"), param(req, "year"), param(req, "email"), param(req, "phone"),
                    req.getParameter("password"), req.getParameter("password"), ip(req));
            flash(req, "success", role.getLabel() + " account created.");
            redirect(req, resp, "/admin/users?type=" + role.getSlug());
        } catch (BusinessException e) {
            Map<String, String> form = new LinkedHashMap<>();
            for (String f : new String[]{"registerNo", "fullName", "department", "year", "email", "phone"}) {
                form.put(f, param(req, f));
            }
            req.setAttribute("form", form);
            req.setAttribute("type", role.getSlug());
            req.setAttribute("typeLabel", role.getLabel());
            req.setAttribute("departments", UserService.DEPARTMENTS);
            errorsOnRequest(req, e);
            render(req, resp, "admin/user-new");
        }
    }
}
