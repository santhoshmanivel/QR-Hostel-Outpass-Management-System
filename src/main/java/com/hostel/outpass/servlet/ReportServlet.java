package com.hostel.outpass.servlet;

import com.hostel.outpass.dao.GateLogDao;
import com.hostel.outpass.dao.OutpassDao;
import com.hostel.outpass.service.AuditService;
import com.hostel.outpass.service.ReportService;
import com.hostel.outpass.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Reports for wardens and administrators (AuthFilter blocks students and security staff). */
@WebServlet(name = "ReportServlet", urlPatterns = {"/reports/*"})
public class ReportServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate from = dateParam(req, "from", today.minusDays(29));
        LocalDate to = dateParam(req, "to", today);
        if (to.isBefore(from)) {
            to = from;
        }
        switch (path) {
            case "/", "/summary" -> {
                String q = param(req, "q");
                req.setAttribute("from", from);
                req.setAttribute("to", to);
                req.setAttribute("q", q);
                req.setAttribute("summary", ReportService.summary());
                req.setAttribute("days", ReportService.dateWise(from, to));
                if (!q.isEmpty()) {
                    req.setAttribute("appResults", OutpassDao.search("", q, null, null, false, 100));
                    req.setAttribute("gateResults", GateLogDao.search(q, "", null, null, 100));
                }
                render(req, resp, "reports");
            }
            case "/export" -> export(req, resp, from, to);
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void export(HttpServletRequest req, HttpServletResponse resp, LocalDate from, LocalDate to) throws Exception {
        String type = param(req, "type");
        String q = param(req, "q");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("text/csv; charset=UTF-8");
        PrintWriter w = new PrintWriter(new java.io.OutputStreamWriter(resp.getOutputStream(), StandardCharsets.UTF_8));
        if ("applications".equals(type)) {
            resp.setHeader("Content-Disposition", "attachment; filename=\"outpass_applications.csv\"");
            w.println("Outpass ID,Register No,Name,Purpose,Destination,Departure,Expected Return,Status,Created");
            List<Map<String, Object>> rows = OutpassDao.search("", q, from, to, false, 1000);
            for (Map<String, Object> r : rows) {
                w.println(String.join(",", cell(r, "outpass_code"), cell(r, "register_no"), cell(r, "full_name"),
                        cell(r, "purpose"), cell(r, "destination"), cell(r, "departure_time"),
                        cell(r, "expected_return_time"), cell(r, "status"), cell(r, "created_at")));
            }
        } else {
            resp.setHeader("Content-Disposition", "attachment; filename=\"gate_logs.csv\"");
            w.println("Event,Time,Outpass ID,Register No,Name,Destination,Late,Security Staff");
            List<Map<String, Object>> rows = GateLogDao.search(q, "", from, to, 2000);
            for (Map<String, Object> r : rows) {
                w.println(String.join(",", cell(r, "event_type"), cell(r, "event_time"), cell(r, "outpass_code"),
                        cell(r, "register_no"), cell(r, "full_name"), cell(r, "destination"),
                        Boolean.TRUE.equals(r.get("is_late")) || "1".equals(String.valueOf(r.get("is_late"))) ? "Yes" : "No",
                        cell(r, "security_name")));
            }
        }
        w.flush();
        AuditService.logQuiet(user(req), "REPORT_EXPORTED", "REPORT", type, from + " to " + to, ip(req));
    }

    private static String cell(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return ValidationUtil.csvSafe(v == null ? "" : v.toString());
    }
}
