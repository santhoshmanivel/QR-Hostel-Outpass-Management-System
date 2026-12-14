package com.hostel.outpass.servlet;

import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.service.AuditService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** POST /logout destroys the server-side session (CSRF-protected so other sites cannot log users out). */
@WebServlet(name = "LogoutServlet", urlPatterns = {"/logout"})
public class LogoutServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        redirect(req, resp, "/");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        HttpSession session = req.getSession(false);
        if (session != null) {
            AuthUser u = (AuthUser) session.getAttribute("user");
            if (u != null) {
                AuditService.logQuiet(u, "LOGOUT", u.getRole().name(), String.valueOf(u.getId()), null, ip(req));
            }
            session.invalidate();
        }
        redirect(req, resp, "/?loggedout=1");
    }
}
