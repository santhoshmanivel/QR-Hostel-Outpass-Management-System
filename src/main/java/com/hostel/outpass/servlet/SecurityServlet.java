package com.hostel.outpass.servlet;

import com.hostel.outpass.dao.GateLogDao;
import com.hostel.outpass.model.GateEvent;
import com.hostel.outpass.service.GateService;
import com.hostel.outpass.service.QrService;
import com.hostel.outpass.util.Json;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Security-gate area. /validate only reads; /record writes the OUT or IN event after the server
 * has validated the token again inside a transaction.
 */
@WebServlet(name = "SecurityServlet", urlPatterns = {"/security/*"})
@MultipartConfig(maxFileSize = 5 * 1024 * 1024, maxRequestSize = 6 * 1024 * 1024)
public class SecurityServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        switch (path) {
            case "/dashboard" -> {
                req.setAttribute("outside", GateLogDao.currentlyOutside());
                req.setAttribute("recent", GateLogDao.search("", "", null, null, 8));
                render(req, resp, "security/dashboard");
            }
            case "/history" -> {
                String q = param(req, "q");
                String type = param(req, "type");
                LocalDate from = dateParam(req, "from", null);
                LocalDate to = dateParam(req, "to", null);
                req.setAttribute("q", q);
                req.setAttribute("type", type);
                req.setAttribute("from", from);
                req.setAttribute("to", to);
                req.setAttribute("rows", GateLogDao.search(q, type, from, to, 300));
                req.setAttribute("outside", GateLogDao.currentlyOutside());
                render(req, resp, "security/history");
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp, String path) throws Exception {
        switch (path) {
            case "/validate" -> {
                GateService.ScanResult r = GateService.validate(req.getParameter("token"));
                json(resp, 200, toMap(r));
            }
            case "/record" -> {
                GateEvent expected = null;
                try {
                    expected = GateEvent.valueOf(param(req, "action").toUpperCase());
                } catch (IllegalArgumentException e) {
                    json(resp, 400, Map.of("valid", false, "error", "Missing or invalid action."));
                    return;
                }
                GateService.ScanResult r = GateService.record(req.getParameter("token"), expected, user(req), ip(req));
                json(resp, 200, toMap(r));
            }
            case "/decode" -> {
                Part file = req.getPart("image");
                Map<String, Object> out = Json.obj();
                if (file == null || file.getSize() == 0) {
                    out.put("found", false);
                    out.put("error", "No image uploaded.");
                    json(resp, 400, out);
                    return;
                }
                try (InputStream in = file.getInputStream()) {
                    BufferedImage img = ImageIO.read(in);
                    String text = QrService.decode(img);
                    out.put("found", text != null);
                    out.put("token", text);
                    json(resp, 200, out);
                }
            }
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Builds the JSON shown on the scanner screen. The token itself is never echoed back. */
    static Map<String, Object> toMap(GateService.ScanResult r) {
        Map<String, Object> m = Json.obj();
        m.put("valid", r.getDecision().valid());
        m.put("code", r.getDecision().code().name());
        m.put("message", r.getDecision().message());
        m.put("action", r.getDecision().action() == null ? null : r.getDecision().action().name());
        m.put("late", r.getDecision().late());
        m.put("recorded", r.isRecorded());
        m.put("campusStatus", r.getCampusStatus());
        m.put("eventTime", r.getEventTime());
        Map<String, Object> info = r.getInfo();
        if (info != null) {
            Map<String, Object> student = Json.obj();
            student.put("name", info.get("full_name"));
            student.put("registerNo", info.get("register_no"));
            student.put("department", info.get("department"));
            student.put("photoUrl", info.get("photo_url"));
            Map<String, Object> pass = Json.obj();
            pass.put("code", info.get("outpass_code"));
            pass.put("status", info.get("app_status"));
            pass.put("purpose", info.get("purpose"));
            pass.put("destination", info.get("destination"));
            pass.put("departure", info.get("departure_time"));
            pass.put("expectedReturn", info.get("expected_return_time"));
            m.put("student", student);
            m.put("outpass", pass);
        }
        return m;
    }
}
