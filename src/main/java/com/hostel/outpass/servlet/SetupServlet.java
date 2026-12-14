package com.hostel.outpass.servlet;

import com.hostel.outpass.service.BusinessException;
import com.hostel.outpass.service.UserService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * One-time creation of the first administrator. Only works while no administrator exists AND a
 * setup token has been configured (OUTPASS_SETUP_TOKEN). No default credentials exist in the code.
 */
@WebServlet(name = "SetupServlet", urlPatterns = {"/setup"})
public class SetupServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        req.setAttribute("setupAvailable", UserService.setupAvailable());
        render(req, resp, "setup");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        try {
            UserService.setupFirstAdmin(req.getParameter("token"), param(req, "username"), param(req, "fullName"),
                    param(req, "email"), param(req, "phone"), req.getParameter("password"),
                    req.getParameter("confirm"), ip(req));
            flash(req, "success", "Admin created. Remove the setup token from your configuration and sign in.");
            redirect(req, resp, "/login/admin");
        } catch (BusinessException e) {
            req.setAttribute("setupAvailable", UserService.setupAvailable());
            req.setAttribute("form", java.util.Map.of("username", param(req, "username"), "fullName", param(req, "fullName"),
                    "email", param(req, "email"), "phone", param(req, "phone")));
            errorsOnRequest(req, e);
            render(req, resp, "setup");
        }
    }
}
