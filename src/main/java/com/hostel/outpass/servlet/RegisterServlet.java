package com.hostel.outpass.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Public self-registration is disabled: student logins are created only by the admin
 * (Admin > Accounts > Add student). The /register URL is kept so old links do not 404;
 * it explains this and sends the visitor to the student sign-in page.
 */
@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        notAvailable(req, resp);
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        notAvailable(req, resp);
    }

    private void notAvailable(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        flash(req, "info", "Student logins are created by the admin. Please contact the hostel office.");
        redirect(req, resp, "/login/student");
    }
}
