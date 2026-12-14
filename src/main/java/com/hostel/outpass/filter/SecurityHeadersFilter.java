package com.hostel.outpass.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Adds defensive HTTP headers. The Content-Security-Policy allows the two CDN-hosted libraries
 * used by the UI (Bootstrap and html5-qrcode from cdn.jsdelivr.net). If you self-host those files
 * you can tighten script-src/style-src. Camera access is permitted for this origin only.
 */
public class SecurityHeadersFilter implements Filter {

    private static final String CSP = "default-src 'self'; "
            + "script-src 'self' https://cdn.jsdelivr.net; "
            + "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; "
            + "img-src 'self' data: blob: https:; "
            + "font-src 'self' https://cdn.jsdelivr.net; "
            + "media-src 'self' blob:; "
            + "connect-src 'self'; "
            + "form-action 'self'; "
            + "frame-ancestors 'none'; base-uri 'self'";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
        resp.setHeader("Permissions-Policy", "camera=(self), microphone=(), geolocation=()");
        resp.setHeader("Content-Security-Policy", CSP);
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (!path.startsWith("/assets/")) {
            // Dynamic pages must not be served from the browser cache after logout (back button).
            resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            resp.setHeader("Pragma", "no-cache");
            resp.setDateHeader("Expires", 0);
        }
        chain.doFilter(request, response);
    }
}
