package com.hostel.outpass.filter;

import com.hostel.outpass.util.TokenUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Synchroniser-token CSRF protection. Every state-changing request (anything except GET/HEAD/OPTIONS)
 * must carry the session's token in the "_csrf" form field or the "X-CSRF-Token" header.
 * JSP forms read it from the request attribute "csrfToken".
 */
public class CsrfFilter implements Filter {

    public static final String SESSION_KEY = "csrf";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute(SESSION_KEY);
        if (token == null) {
            token = TokenUtil.newCsrfToken();
            session.setAttribute(SESSION_KEY, token);
        }
        req.setAttribute("csrfToken", token);

        String method = req.getMethod();
        boolean safe = "GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method);
        if (!safe) {
            // must be set before any getParameter() call, otherwise non-ASCII form values are decoded wrongly
            req.setCharacterEncoding("UTF-8");
            String supplied = req.getHeader("X-CSRF-Token");
            if (supplied == null) {
                supplied = req.getParameter("_csrf");
            }
            if (!TokenUtil.constantTimeEquals(token, supplied)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Your session expired or the form is invalid. Go back, reload the page and try again.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
