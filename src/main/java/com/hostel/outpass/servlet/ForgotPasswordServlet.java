package com.hostel.outpass.servlet;

import com.hostel.outpass.model.Role;
import com.hostel.outpass.service.BusinessException;
import com.hostel.outpass.service.UserService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Forgot-password pages: /forgot/student, /forgot/warden, /forgot/security, /forgot/admin. */
@WebServlet(name = "ForgotPasswordServlet", urlPatterns = {"/forgot/*"})
public class ForgotPasswordServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private Role roleOf(String path) {
        return path.length() > 1 ? Role.fromSlug(path.substring(1)) : null;
    }

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        Role role = roleOf(path);
        if (role == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        req.setAttribute("forgotRole", role);
        render(req, resp, "forgot");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        Role role = roleOf(path);
        if (role == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            UserService.requestPasswordReset(role, param(req, "login"), ip(req));
            flash(req, "info", "If that account exists, the admin has been told. The admin will verify you, reset your "
                    + "password and give you a temporary one. Change it after signing in.");
            redirect(req, resp, "/login/" + role.getSlug());
        } catch (BusinessException e) {
            req.setAttribute("forgotRole", role);
            req.setAttribute("loginValue", param(req, "login"));
            errorsOnRequest(req, e);
            render(req, resp, "forgot");
        }
    }
}
