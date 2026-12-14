package com.hostel.outpass.servlet;

import com.hostel.outpass.dao.OutpassDao;
import com.hostel.outpass.model.OutpassStatus;
import com.hostel.outpass.service.OutpassService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.Map;

/** Warden area: review, approve, reject, revoke, history and overdue list. Access is restricted by AuthFilter. */
@WebServlet(name = "WardenServlet", urlPatterns = {"/warden/*"})
public class WardenServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        switch (path) {
            case "/dashboard" -> {
                req.setAttribute("counts", OutpassDao.statusCounts());
                req.setAttribute("pending", OutpassDao.pending());
                req.setAttribute("overdue", OutpassDao.overdueOpen(LocalDateTime.now()));
                render(req, resp, "warden/dashboard");
            }
            case "/review" -> {
                Map<String, Object> o = OutpassDao.find(longParam(req, "id"));
                if (o == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Application not found.");
                    return;
                }
                req.setAttribute("o", o);
                req.setAttribute("studentHistory", OutpassDao.listByStudent(((Number) o.get("student_id")).longValue()));
                req.setAttribute("canRevoke", "APPROVED".equals(o.get("status")) && o.get("actual_out_time") == null);
                render(req, resp, "warden/review");
            }
            case "/history" -> {
                String status = statusParam(req);
                String q = param(req, "q");
                req.setAttribute("status", status);
                req.setAttribute("q", q);
                req.setAttribute("rows", OutpassDao.search(status, q, null, null, true, 300));
                render(req, resp, "warden/history");
            }
            case "/overdue" -> {
                req.setAttribute("overdue", OutpassDao.overdueOpen(LocalDateTime.now()));
                render(req, resp, "warden/overdue");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        long id = longParam(req, "id");
        switch (path) {
            case "/approve" -> {
                OutpassService.approve(user(req), id, param(req, "remarks"), ip(req));
                flash(req, "success", "Outpass approved. A QR code was generated for the student.");
                redirect(req, resp, "/warden/dashboard");
            }
            case "/verify-parent" -> {
                OutpassService.verifyParent(user(req), id, param(req, "note"), ip(req));
                flash(req, "success", "Parent verified. You can now approve this outpass.");
                redirect(req, resp, "/warden/review?id=" + id);
            }
            case "/reject" -> {
                OutpassService.reject(user(req), id, param(req, "reason"), ip(req));
                flash(req, "success", "Outpass rejected and the student was notified.");
                redirect(req, resp, "/warden/dashboard");
            }
            case "/revoke" -> {
                OutpassService.revoke(user(req), id, param(req, "reason"), ip(req));
                flash(req, "success", "Outpass revoked. Its QR code no longer works.");
                redirect(req, resp, "/warden/review?id=" + id);
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Only known status names are accepted (anything else means "all"). */
    static String statusParam(HttpServletRequest req) {
        String s = req.getParameter("status");
        if (s == null) {
            return "";
        }
        try {
            return OutpassStatus.valueOf(s.trim().toUpperCase()).name();
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
