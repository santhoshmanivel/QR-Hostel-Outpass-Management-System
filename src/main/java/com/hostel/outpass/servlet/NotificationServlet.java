package com.hostel.outpass.servlet;

import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.service.NotificationService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** In-app notifications for the signed-in user (always scoped to the session user's id). */
@WebServlet(name = "NotificationServlet", urlPatterns = {"/notifications"})
public class NotificationServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        AuthUser u = user(req);
        req.setAttribute("notifications", NotificationService.list(u.getRole(), u.getId(), 100));
        render(req, resp, "notifications");
        // Opening the page marks everything as read; the list above was loaded first so new items still show as new.
        NotificationService.markAllRead(u.getRole(), u.getId());
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        AuthUser u = user(req);
        NotificationService.markAllRead(u.getRole(), u.getId());
        redirect(req, resp, "/notifications");
    }
}
