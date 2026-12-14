package com.hostel.outpass.service;

import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.model.Role;
import com.hostel.outpass.util.LoginThrottle;
import com.hostel.outpass.util.PasswordUtil;
import com.hostel.outpass.util.ValidationUtil;
import java.sql.SQLException;
import java.util.Map;

/** Authentication for all four roles. */
public final class AuthService {

    private static final LoginThrottle THROTTLE = new LoginThrottle();

    private AuthService() {
    }

    public static AuthUser login(Role role, String rawLogin, String password, String ip) throws SQLException {
        String login = ValidationUtil.trim(rawLogin);
        if (role == Role.STUDENT) {
            login = login.toUpperCase();
        }
        if (login.isEmpty() || password == null || password.isEmpty()) {
            throw new BusinessException("Enter your " + (role == Role.STUDENT ? "register number" : "username") + " and password.");
        }
        String key = role.name() + ":" + login.toLowerCase() + "@" + ip;
        long now = System.currentTimeMillis();
        if (THROTTLE.isBlocked(key, now)) {
            AuditService.logAnonymous(role.name(), login, "LOGIN_BLOCKED", "Too many failed attempts", ip);
            throw new BusinessException("Too many failed attempts. Please wait 15 minutes and try again.");
        }
        Map<String, Object> row = UserDao.findForLogin(role, login);
        if (row == null) {
            PasswordUtil.verifyDummy(password);
            fail(role, login, key, now, ip);
        }
        if (!PasswordUtil.verify(password, (String) row.get("password_hash"))) {
            fail(role, login, key, now, ip);
        }
        if (!"ACTIVE".equals(row.get("status"))) {
            AuditService.logAnonymous(role.name(), login, "LOGIN_INACTIVE", "Inactive account tried to sign in", ip);
            throw new BusinessException("This account is inactive. Please contact the admin.");
        }
        THROTTLE.reset(key);
        AuthUser user = new AuthUser(((Number) row.get("id")).longValue(), role, (String) row.get("login"),
                (String) row.get("full_name"));
        AuditService.logQuiet(user, "LOGIN_SUCCESS", role.name(), String.valueOf(user.getId()), null, ip);
        return user;
    }

    private static void fail(Role role, String login, String key, long now, String ip) {
        THROTTLE.recordFailure(key, now);
        AuditService.logAnonymous(role.name(), login, "LOGIN_FAILED", "Invalid credentials", ip);
        throw new BusinessException("Invalid credentials. Check your details and try again.");
    }
}
