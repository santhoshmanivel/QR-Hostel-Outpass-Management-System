package com.hostel.outpass.servlet;

import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.model.Role;
import com.hostel.outpass.service.AuthService;
import com.hostel.outpass.service.BusinessException;
import com.hostel.outpass.util.TokenUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Login pages and authentication: /login/student, /login/warden, /login/admin, /login/security. */
@WebServlet(name = "AuthServlet", urlPatterns = {"/login/*"})
public class AuthServlet extends BaseServlet {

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
        AuthUser existing = user(req);
        if (existing != null) {
            redirect(req, resp, existing.getRole().getHome());
            return;
        }
        req.setAttribute("loginRole", role);
        render(req, resp, "login");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        Role role = roleOf(path);
        if (role == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String login = param(req, "login");
        try {
            AuthUser u = AuthService.login(role, login, req.getParameter("password"), ip(req));
            req.changeSessionId(); // prevents session fixation
            HttpSession session = req.getSession(true);
            session.setAttribute("user", u);
            session.setAttribute("csrf", TokenUtil.newCsrfToken());
            redirect(req, resp, role.getHome());
        } catch (BusinessException e) {
            req.setAttribute("loginRole", role);
            req.setAttribute("loginValue", login);
            errorsOnRequest(req, e);
            render(req, resp, "login");
        }
    }
}
