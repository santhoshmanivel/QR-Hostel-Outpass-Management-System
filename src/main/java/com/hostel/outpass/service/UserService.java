package com.hostel.outpass.service;

import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.model.Role;
import com.hostel.outpass.util.AppConfig;
import com.hostel.outpass.util.LoginThrottle;
import com.hostel.outpass.util.PasswordUtil;
import com.hostel.outpass.util.TokenUtil;
import com.hostel.outpass.util.ValidationUtil;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Registration, account management, profile and first-administrator setup. */
public final class UserService {

    public static final List<String> DEPARTMENTS = List.of(
            "Computer Science and Engineering",
            "Information Technology",
            "Artificial Intelligence and Data Science",
            "Electronics and Communication Engineering",
            "Electrical and Electronics Engineering",
            "Mechanical Engineering",
            "Civil Engineering",
            "Biomedical Engineering",
            "Other");

    private static final LoginThrottle RESET_THROTTLE = new LoginThrottle();

    private UserService() {
    }

    /**
     * "Forgot password": there is no e-mail reset. The request is sent to every active admin as an in-app
     * alert (at most one per account per day); the admin verifies the person and resets the password in
     * Admin > Accounts. The caller always shows the same message, so nobody can learn which accounts exist.
     */
    public static void requestPasswordReset(Role role, String rawLogin, String ip) throws SQLException {
        if (role == Role.ADMIN) {
            throw new BusinessException("Admin passwords cannot be reset here. Ask the project owner (see docs/setup_guide.md).");
        }
        String entered = ValidationUtil.trim(rawLogin);
        if (role == Role.STUDENT) {
            entered = entered.toUpperCase();
        }
        final String login = entered;
        if (login.isEmpty() || login.length() > 40) {
            throw new BusinessException("Enter your " + (role == Role.STUDENT ? "register number." : "username."));
        }
        long now = System.currentTimeMillis();
        String throttleKey = "RESET@" + ip;
        if (RESET_THROTTLE.isBlocked(throttleKey, now)) {
            throw new BusinessException("Too many requests. Please try again in 15 minutes.");
        }
        RESET_THROTTLE.recordFailure(throttleKey, now); // every request counts
        java.util.Map<String, Object> row = UserDao.findForLogin(role, login);
        if (row != null && "ACTIVE".equals(row.get("status"))) {
            final long id = Jdbc.toLong(row.get("id"));
            final String name = String.valueOf(row.get("full_name"));
            Jdbc.inTransaction(c -> NotificationService.createForAllActive(c, Role.ADMIN, "Password reset requested",
                    name + " (" + login + ", " + role.getLabel() + ") asked for a password reset. Verify the person, then use "
                            + "Accounts > Reset.", null, "PWRESET:" + role.name() + ":" + id + ":" + LocalDate.now()));
        }
        AuditService.logAnonymous(role.name(), login, "PASSWORD_RESET_REQUESTED", null, ip);
    }

    // ---- students --------------------------------------------------------------------------

    /** Used both for self-registration and for admin-created students. Returns the new student id. */
    public static long registerStudent(AuthUser actor, String registerNo, String fullName, String department,
                                       String yearText, String email, String phone, String password,
                                       String confirm, String ip) throws SQLException {
        registerNo = ValidationUtil.trim(registerNo).toUpperCase();
        fullName = ValidationUtil.trim(fullName);
        department = ValidationUtil.trim(department);
        email = ValidationUtil.trim(email).toLowerCase();
        phone = ValidationUtil.trim(phone).replace(" ", "");
        List<String> errors = new ArrayList<>();
        if (!ValidationUtil.isValidName(fullName)) {
            errors.add("Enter a valid full name (letters, spaces, . ' -).");
        }
        if (!ValidationUtil.isValidRegisterNo(registerNo)) {
            errors.add("Register number must be 5-20 letters or digits.");
        }
        if (!DEPARTMENTS.contains(department)) {
            errors.add("Choose a department from the list.");
        }
        int year = 0;
        try {
            year = Integer.parseInt(ValidationUtil.trim(yearText));
        } catch (NumberFormatException e) {
            // handled below
        }
        if (year < 1 || year > 4) {
            errors.add("Year of study must be between 1 and 4.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            errors.add("Enter a valid email address.");
        }
        if (!ValidationUtil.isValidPhone(phone)) {
            errors.add("Phone number must be 10-15 digits (optional leading +).");
        }
        if (!ValidationUtil.isValidPassword(password)) {
            errors.add("Password must be 8-72 characters and contain at least one letter and one digit.");
        } else if (!password.equals(confirm)) {
            errors.add("Password and confirmation do not match.");
        }
        if (errors.isEmpty()) {
            if (UserDao.studentRegisterNoExists(registerNo)) {
                errors.add("This register number is already registered.");
            }
            if (UserDao.studentEmailExists(email, 0)) {
                errors.add("This email address is already registered.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        try {
            long id = UserDao.insertStudent(registerNo, fullName, department, year, email, phone, PasswordUtil.hash(password));
            if (actor == null) {
                AuditService.logAnonymous("STUDENT", registerNo, "STUDENT_REGISTERED", "Self registration", ip);
            } else {
                AuditService.logQuiet(actor, "STUDENT_CREATED", "STUDENT", String.valueOf(id), registerNo, ip);
            }
            return id;
        } catch (SQLException e) {
            if (Jdbc.isDuplicateKey(e)) {
                throw new BusinessException("This register number or email address is already registered.");
            }
            throw e;
        }
    }

    public static void updateProfile(AuthUser student, String email, String phone, String photoUrl, String ip)
            throws SQLException {
        email = ValidationUtil.trim(email).toLowerCase();
        phone = ValidationUtil.trim(phone).replace(" ", "");
        photoUrl = ValidationUtil.trim(photoUrl);
        List<String> errors = new ArrayList<>();
        if (!ValidationUtil.isValidEmail(email)) {
            errors.add("Enter a valid email address.");
        }
        if (!ValidationUtil.isValidPhone(phone)) {
            errors.add("Phone number must be 10-15 digits (optional leading +).");
        }
        if (!ValidationUtil.isValidPhotoUrl(photoUrl)) {
            errors.add("Photo URL must start with https:// or /assets/ (or be left empty).");
        }
        if (errors.isEmpty() && UserDao.studentEmailExists(email, student.getId())) {
            errors.add("This email address belongs to another student.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        UserDao.updateStudentProfile(student.getId(), email, phone, photoUrl);
        AuditService.logQuiet(student, "PROFILE_UPDATED", "STUDENT", String.valueOf(student.getId()), null, ip);
    }

    // ---- passwords ---------------------------------------------------------------------------

    public static void changePassword(AuthUser user, String current, String next, String confirm, String ip)
            throws SQLException {
        String stored = UserDao.getPasswordHash(user.getRole(), user.getId());
        if (!PasswordUtil.verify(current, stored)) {
            throw new BusinessException("Current password is incorrect.");
        }
        if (!ValidationUtil.isValidPassword(next)) {
            throw new BusinessException("New password must be 8-72 characters and contain a letter and a digit.");
        }
        if (!next.equals(confirm)) {
            throw new BusinessException("New password and confirmation do not match.");
        }
        UserDao.updatePassword(user.getRole(), user.getId(), PasswordUtil.hash(next));
        AuditService.logQuiet(user, "PASSWORD_CHANGED", user.getRole().name(), String.valueOf(user.getId()), null, ip);
    }

    // ---- administrator functions -------------------------------------------------------------

    private static void requireManageable(Role role) {
        if (role == Role.ADMIN) {
            throw new BusinessException("Admin accounts cannot be managed from this screen.");
        }
    }

    public static void createStaff(AuthUser admin, Role role, String username, String fullName, String email,
                                   String phone, String password, String ip) throws SQLException {
        requireManageable(role);
        createStaffInternal(admin, role, username, fullName, email, phone, password, ip);
    }

    private static void createStaffInternal(AuthUser actor, Role role, String username, String fullName, String email,
                                            String phone, String password, String ip) throws SQLException {
        username = ValidationUtil.trim(username);
        fullName = ValidationUtil.trim(fullName);
        email = ValidationUtil.trim(email).toLowerCase();
        phone = ValidationUtil.trim(phone).replace(" ", "");
        List<String> errors = new ArrayList<>();
        if (!ValidationUtil.isValidUsername(username)) {
            errors.add("Username must be 4-40 characters: letters, digits, '_' or '.'.");
        }
        if (!ValidationUtil.isValidName(fullName)) {
            errors.add("Enter a valid full name.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            errors.add("Enter a valid email address.");
        }
        if (!ValidationUtil.isValidPhone(phone)) {
            errors.add("Phone number must be 10-15 digits.");
        }
        if (!ValidationUtil.isValidPassword(password)) {
            errors.add("Password must be 8-72 characters and contain a letter and a digit.");
        }
        if (errors.isEmpty() && UserDao.staffExists(role, username, email)) {
            errors.add("This username or email is already in use.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        try {
            long id = UserDao.insertStaff(role, username, fullName, email, phone, PasswordUtil.hash(password));
            AuditService.logQuiet(actor, role.name() + "_CREATED", role.name(), String.valueOf(id), username, ip);
        } catch (SQLException e) {
            if (Jdbc.isDuplicateKey(e)) {
                throw new BusinessException("This username or email is already in use.");
            }
            throw e;
        }
    }

    public static void setStatus(AuthUser admin, Role role, long id, boolean active, String ip) throws SQLException {
        requireManageable(role);
        if (UserDao.setStatus(role, id, active ? "ACTIVE" : "INACTIVE") == 0) {
            throw new BusinessException("Account not found.");
        }
        AuditService.logQuiet(admin, active ? "ACCOUNT_ACTIVATED" : "ACCOUNT_DEACTIVATED", role.name(), String.valueOf(id), null, ip);
    }

    public static void resetPassword(AuthUser admin, Role role, long id, String newPassword, String ip) throws SQLException {
        requireManageable(role);
        if (!ValidationUtil.isValidPassword(newPassword)) {
            throw new BusinessException("Password must be 8-72 characters and contain a letter and a digit.");
        }
        if (UserDao.findBasic(role, id) == null) {
            throw new BusinessException("Account not found.");
        }
        UserDao.updatePassword(role, id, PasswordUtil.hash(newPassword));
        AuditService.logQuiet(admin, "PASSWORD_RESET", role.name(), String.valueOf(id), "Reset by admin", ip);
    }

    // ---- first administrator -----------------------------------------------------------------

    /** True while the one-time setup page may be used. */
    public static boolean setupAvailable() throws SQLException {
        return !AppConfig.get("setup.token", "").isEmpty() && UserDao.countAdmins() == 0;
    }

    public static void setupFirstAdmin(String suppliedToken, String username, String fullName, String email,
                                       String phone, String password, String confirm, String ip) throws SQLException {
        if (!setupAvailable()) {
            throw new BusinessException("Setup is not available: an admin already exists or no setup token is configured.");
        }
        if (!TokenUtil.constantTimeEquals(AppConfig.get("setup.token", ""), ValidationUtil.trim(suppliedToken))) {
            AuditService.logAnonymous("SYSTEM", username, "SETUP_BAD_TOKEN", "Wrong setup token", ip);
            throw new BusinessException("The setup token is incorrect.");
        }
        if (!password.equals(confirm)) {
            throw new BusinessException("Password and confirmation do not match.");
        }
        createStaffInternal(null, Role.ADMIN, username, fullName, email, phone, password, ip);
        AuditService.logAnonymous("SYSTEM", username, "SETUP_ADMIN_CREATED", "First admin created via /setup", ip);
    }
}
