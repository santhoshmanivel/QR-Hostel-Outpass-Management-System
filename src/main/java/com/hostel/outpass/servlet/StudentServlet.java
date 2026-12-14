package com.hostel.outpass.servlet;

import com.hostel.outpass.dao.GateLogDao;
import com.hostel.outpass.dao.OutpassDao;
import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.service.BusinessException;
import com.hostel.outpass.service.NotificationService;
import com.hostel.outpass.service.OutpassService;
import com.hostel.outpass.service.QrService;
import com.hostel.outpass.service.UserService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Student area. Every query is scoped to the signed-in student's own id taken from the session -
 * never from a request parameter - so students cannot read other students' records.
 */
@WebServlet(name = "StudentServlet", urlPatterns = {"/student/*"})
public class StudentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        AuthUser u = user(req);
        long sid = u.getId();
        switch (path) {
            case "/dashboard" -> {
                List<Map<String, Object>> apps = OutpassDao.listByStudent(sid);
                List<Map<String, Object>> active = new ArrayList<>();
                List<Map<String, Object>> overdue = new ArrayList<>();
                for (Map<String, Object> a : apps) {
                    Object st = a.get("status");
                    if ("APPROVED".equals(st) || "OVERDUE".equals(st)) {
                        active.add(a);
                    }
                    if ("OVERDUE".equals(st)) {
                        overdue.add(a);
                    }
                }
                req.setAttribute("profile", UserDao.findStudent(sid));
                req.setAttribute("counts", OutpassDao.studentCounts(sid));
                req.setAttribute("apps", apps);
                req.setAttribute("activePasses", active);
                req.setAttribute("overduePasses", overdue);
                req.setAttribute("notifications", NotificationService.list(u.getRole(), sid, 5));
                req.setAttribute("gateLogs", GateLogDao.forStudent(sid, 5));
                req.setAttribute("campusStatus", GateLogDao.campusStatus(sid));
                render(req, resp, "student/dashboard");
            }
            case "/apply" -> {
                req.setAttribute("minDateTime", LocalDateTime.now().withSecond(0).withNano(0).format(INPUT));
                render(req, resp, "student/apply");
            }
            case "/history" -> {
                req.setAttribute("apps", OutpassDao.listByStudent(sid));
                req.setAttribute("gateLogs", GateLogDao.forStudent(sid, 200));
                render(req, resp, "student/history");
            }
            case "/pass" -> {
                Map<String, Object> o = OutpassService.findForStudent(sid, longParam(req, "id"));
                if (o == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Outpass not found.");
                    return;
                }
                Map<String, Object> token = OutpassDao.qrToken(((Number) o.get("id")).longValue());
                boolean hasQr = token != null && "ACTIVE".equals(token.get("status"))
                        && ("APPROVED".equals(o.get("status")) || "OVERDUE".equals(o.get("status")));
                req.setAttribute("o", o);
                req.setAttribute("hasQr", hasQr);
                render(req, resp, "student/pass");
            }
            case "/qr" -> {
                byte[] png = QrService.pngForStudent(sid, longParam(req, "id"), 360);
                if (png == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                resp.setContentType("image/png");
                resp.setHeader("Cache-Control", "no-store");
                resp.setContentLength(png.length);
                resp.getOutputStream().write(png);
            }
            case "/profile" -> {
                req.setAttribute("profile", UserDao.findStudent(sid));
                render(req, resp, "student/profile");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        AuthUser u = user(req);
        switch (path) {
            case "/apply" -> {
                try {
                    String code = OutpassService.submit(u, param(req, "purpose"), param(req, "destination"),
                            param(req, "departure"), param(req, "expectedReturn"), param(req, "remarks"),
                            param(req, "parentPhone"), ip(req));
                    flash(req, "success", "Outpass request " + code + " submitted. Waiting for warden approval.");
                    redirect(req, resp, "/student/dashboard");
                } catch (BusinessException e) {
                    Map<String, String> form = new LinkedHashMap<>();
                    for (String f : new String[]{"purpose", "destination", "departure", "expectedReturn", "remarks", "parentPhone"}) {
                        form.put(f, param(req, f));
                    }
                    req.setAttribute("form", form);
                    req.setAttribute("minDateTime", LocalDateTime.now().withSecond(0).withNano(0).format(INPUT));
                    errorsOnRequest(req, e);
                    render(req, resp, "student/apply");
                }
            }
            case "/cancel" -> {
                OutpassService.cancel(u, longParam(req, "id"), ip(req));
                flash(req, "success", "Your outpass request was cancelled.");
                redirect(req, resp, "/student/dashboard");
            }
            case "/profile" -> {
                UserService.updateProfile(u, param(req, "email"), param(req, "phone"), param(req, "photoUrl"), ip(req));
                flash(req, "success", "Profile updated.");
                redirect(req, resp, "/student/profile");
            }
            case "/password" -> {
                UserService.changePassword(u, req.getParameter("current"), req.getParameter("password"),
                        req.getParameter("confirm"), ip(req));
                flash(req, "success", "Password changed.");
                redirect(req, resp, "/student/profile");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
}
