package com.hostel.outpass.service;

import com.hostel.outpass.dao.OutpassDao;
import com.hostel.outpass.dao.UserDao;
import com.hostel.outpass.db.Jdbc;
import com.hostel.outpass.model.AuthUser;
import com.hostel.outpass.model.OutpassStatus;
import com.hostel.outpass.model.Role;
import com.hostel.outpass.util.AppConfig;
import com.hostel.outpass.util.TokenUtil;
import com.hostel.outpass.util.ValidationUtil;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Outpass lifecycle: submit, cancel, approve, reject, revoke. Every decision runs in one transaction. */
public final class OutpassService {

    private static final DateTimeFormatter HUMAN = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private OutpassService() {
    }

    /** Validates the request values. Pure function (unit tested). Returns the list of error messages. */
    public static List<String> validateRequest(String purpose, String destination, LocalDateTime dep,
                                               LocalDateTime ret, String remarks, LocalDateTime now, int maxDays) {
        List<String> errors = new ArrayList<>();
        if (!ValidationUtil.lengthBetween(purpose, 3, 200)) {
            errors.add("Purpose is required (3-200 characters).");
        }
        if (!ValidationUtil.lengthBetween(destination, 3, 150)) {
            errors.add("Destination is required (3-150 characters).");
        }
        if (remarks != null && remarks.length() > 500) {
            errors.add("Remarks must be at most 500 characters.");
        }
        if (dep == null) {
            errors.add("Enter a valid departure date and time.");
        }
        if (ret == null) {
            errors.add("Enter a valid expected return date and time.");
        }
        if (dep != null && ret != null) {
            if (dep.isBefore(now.minusMinutes(5))) {
                errors.add("Departure time cannot be in the past.");
            }
            if (!ret.isAfter(dep)) {
                errors.add("Return time must be later than the departure time.");
            } else if (ret.isAfter(dep.plusDays(maxDays))) {
                errors.add("An outpass can be at most " + maxDays + " days long.");
            }
        }
        return errors;
    }

    /** Parent/guardian number rules. Pure function (unit tested). Returns an error message or null. */
    public static String validateParentPhone(String parentPhone, String studentPhone) {
        if (!ValidationUtil.isValidPhone(parentPhone)) {
            return "Enter your parent or guardian's phone number (10-15 digits).";
        }
        if (studentPhone != null && lastDigits(parentPhone).equals(lastDigits(studentPhone))) {
            return "The parent number must be different from your own phone number.";
        }
        return null;
    }

    private static String lastDigits(String phone) {
        String d = phone.replaceAll("[^0-9]", "");
        return d.length() > 10 ? d.substring(d.length() - 10) : d;
    }

    /** @return the generated outpass code */
    public static String submit(AuthUser student, String purpose, String destination, String depText, String retText,
                                String remarks, String parentPhoneText, String ip) throws SQLException {
        purpose = ValidationUtil.trim(purpose);
        destination = ValidationUtil.trim(destination);
        remarks = ValidationUtil.trim(remarks);
        LocalDateTime dep = ValidationUtil.parseDateTimeLocal(depText);
        LocalDateTime ret = ValidationUtil.parseDateTimeLocal(retText);
        LocalDateTime now = LocalDateTime.now();
        List<String> errors = validateRequest(purpose, destination, dep, ret, remarks, now,
                AppConfig.getInt("outpass.max.days", 15));
        final String parentPhone = ValidationUtil.trim(parentPhoneText).replace(" ", "").replace("-", "");
        Map<String, Object> me = UserDao.findStudent(student.getId());
        String parentError = validateParentPhone(parentPhone, me == null ? null : (String) me.get("phone"));
        if (parentError != null) {
            errors.add(parentError);
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        if (OutpassDao.hasOverdue(student.getId())) {
            throw new BusinessException("You have an overdue outpass. Return to campus before applying again.");
        }
        final String p = purpose;
        final String d = destination;
        final String r = remarks;
        final LocalDateTime fdep = dep;
        final LocalDateTime fret = ret;
        return Jdbc.inTransaction(c -> {
            if (OutpassDao.hasOverlap(c, student.getId(), fdep, fret)) {
                throw new BusinessException("You already have a pending or approved outpass overlapping this period.");
            }
            long id = 0;
            String code = null;
            for (int attempt = 0; attempt < 5 && id == 0; attempt++) {
                code = TokenUtil.newOutpassCode(now.toLocalDate());
                try {
                    id = OutpassDao.insert(c, code, student.getId(), p, d, fdep, fret, r, parentPhone);
                } catch (SQLException e) {
                    if (!Jdbc.isDuplicateKey(e) || attempt == 4) {
                        throw e;
                    }
                }
            }
            NotificationService.createForAllActive(c, Role.WARDEN, "New outpass request",
                    student.getFullName() + " requested outpass " + code + " to " + d + ".", id, "NEW:" + id);
            AuditService.log(c, student, "OUTPASS_SUBMITTED", "OUTPASS", String.valueOf(id), code + " to " + d, ip);
            return code;
        });
    }

    public static void cancel(AuthUser student, long outpassId, String ip) throws SQLException {
        Jdbc.inTransaction(c -> {
            int n = Jdbc.update(c, "UPDATE outpass_applications SET status = 'CANCELLED' "
                    + "WHERE id = ? AND student_id = ? AND status = 'PENDING'", outpassId, student.getId());
            if (n == 0) {
                throw new BusinessException("Only your own pending applications can be cancelled.");
            }
            AuditService.log(c, student, "OUTPASS_CANCELLED", "OUTPASS", String.valueOf(outpassId), null, ip);
            return null;
        });
    }

    public static void approve(AuthUser warden, long outpassId, String remarks, String ip) throws SQLException {
        final String note = ValidationUtil.trim(remarks);
        if (note.length() > 500) {
            throw new BusinessException("Remarks must be at most 500 characters.");
        }
        final AtomicReference<Map<String, Object>> contact = new AtomicReference<>();
        Jdbc.inTransaction(c -> {
            Map<String, Object> row = OutpassDao.lockForUpdate(c, outpassId);
            if (row == null) {
                throw new BusinessException("Outpass not found.");
            }
            if (!"PENDING".equals(row.get("status"))) {
                throw new BusinessException("This application was already decided (status: " + row.get("status") + ").");
            }
            if (row.get("parent_phone") != null && Jdbc.toLong(row.get("parent_verified")) != 1) {
                throw new BusinessException("Verify the parent by phone call before approving this outpass.");
            }
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime ret = Jdbc.toLocalDateTime(row.get("expected_return_time"));
            if (!ret.isAfter(now)) {
                throw new BusinessException("The expected return time has already passed, so this request cannot be approved.");
            }
            Jdbc.update(c, "UPDATE outpass_applications SET status = 'APPROVED', decided_by_warden_id = ?, "
                    + "decision_remarks = ?, decided_at = ? WHERE id = ?",
                    warden.getId(), note.isEmpty() ? null : note, now, outpassId);
            Jdbc.insert(c, "INSERT INTO outpass_qr_tokens (outpass_id, token, status, expires_at) VALUES (?,?, 'ACTIVE', ?)",
                    outpassId, TokenUtil.newQrToken(), ret);
            long studentId = Jdbc.toLong(row.get("student_id"));
            NotificationService.create(c, Role.STUDENT, studentId, "Outpass approved",
                    "Outpass " + row.get("outpass_code") + " was approved. Your QR code is ready on your dashboard.",
                    outpassId, "APPROVED:" + outpassId);
            AuditService.log(c, warden, "OUTPASS_APPROVED", "OUTPASS", String.valueOf(outpassId),
                    String.valueOf(row.get("outpass_code")), ip);
            contact.set(UserDao.studentContact(c, studentId));
            return null;
        });
        emailStudent(contact.get(), "Outpass approved", "Your outpass was approved. Open your dashboard to show the QR code at the gate.");
    }

    /** The warden has phoned the parent/guardian and records the result. Approval is blocked until this is done. */
    public static void verifyParent(AuthUser warden, long outpassId, String note, String ip) throws SQLException {
        final String text = ValidationUtil.trim(note);
        if (!ValidationUtil.lengthBetween(text, 3, 200)) {
            throw new BusinessException("Write who you spoke to and what they confirmed (3-200 characters).");
        }
        Jdbc.inTransaction(c -> {
            Map<String, Object> row = OutpassDao.lockForUpdate(c, outpassId);
            if (row == null) {
                throw new BusinessException("Outpass not found.");
            }
            if (!"PENDING".equals(row.get("status"))) {
                throw new BusinessException("Only pending applications can be parent-verified.");
            }
            if (row.get("parent_phone") == null) {
                throw new BusinessException("This older request has no parent number to verify.");
            }
            if (Jdbc.toLong(row.get("parent_verified")) == 1) {
                throw new BusinessException("The parent was already verified.");
            }
            Jdbc.update(c, "UPDATE outpass_applications SET parent_verified = 1, parent_verified_by = ?, "
                    + "parent_verified_at = ?, parent_verify_note = ? WHERE id = ?",
                    warden.getId(), LocalDateTime.now(), text, outpassId);
            NotificationService.create(c, Role.STUDENT, Jdbc.toLong(row.get("student_id")), "Parent verified",
                    "The warden has called your parent for outpass " + row.get("outpass_code") + ".", outpassId,
                    "PARENT:" + outpassId);
            AuditService.log(c, warden, "PARENT_VERIFIED", "OUTPASS", String.valueOf(outpassId), text, ip);
            return null;
        });
    }

    public static void reject(AuthUser warden, long outpassId, String reason, String ip) throws SQLException {
        final String why = ValidationUtil.trim(reason);
        if (!ValidationUtil.lengthBetween(why, 3, 500)) {
            throw new BusinessException("A rejection reason (3-500 characters) is required.");
        }
        final AtomicReference<Map<String, Object>> contact = new AtomicReference<>();
        Jdbc.inTransaction(c -> {
            Map<String, Object> row = OutpassDao.lockForUpdate(c, outpassId);
            if (row == null) {
                throw new BusinessException("Outpass not found.");
            }
            if (!"PENDING".equals(row.get("status"))) {
                throw new BusinessException("This application was already decided (status: " + row.get("status") + ").");
            }
            Jdbc.update(c, "UPDATE outpass_applications SET status = 'REJECTED', decided_by_warden_id = ?, "
                    + "decision_remarks = ?, decided_at = ? WHERE id = ?", warden.getId(), why, LocalDateTime.now(), outpassId);
            long studentId = Jdbc.toLong(row.get("student_id"));
            NotificationService.create(c, Role.STUDENT, studentId, "Outpass rejected",
                    "Outpass " + row.get("outpass_code") + " was rejected. Reason: " + why, outpassId, "REJECTED:" + outpassId);
            AuditService.log(c, warden, "OUTPASS_REJECTED", "OUTPASS", String.valueOf(outpassId), why, ip);
            contact.set(UserDao.studentContact(c, studentId));
            return null;
        });
        emailStudent(contact.get(), "Outpass rejected", "Your outpass was rejected. Reason: " + why);
    }

    /** Warden or administrator withdraws an approved outpass that has not been used to leave yet. */
    public static void revoke(AuthUser actor, long outpassId, String reason, String ip) throws SQLException {
        final String why = ValidationUtil.trim(reason);
        if (!ValidationUtil.lengthBetween(why, 3, 400)) {
            throw new BusinessException("A revocation reason (3-400 characters) is required.");
        }
        Jdbc.inTransaction(c -> {
            Map<String, Object> row = OutpassDao.lockForUpdate(c, outpassId);
            if (row == null) {
                throw new BusinessException("Outpass not found.");
            }
            if (!OutpassStatus.APPROVED.name().equals(row.get("status"))) {
                throw new BusinessException("Only approved outpasses can be revoked.");
            }
            if (Jdbc.count(c, "SELECT COUNT(*) FROM gate_logs WHERE outpass_id = ?", outpassId) > 0) {
                throw new BusinessException("The student has already left campus; this outpass can no longer be revoked.");
            }
            Jdbc.update(c, "UPDATE outpass_applications SET status = 'REVOKED', decision_remarks = ? WHERE id = ?",
                    "Revoked: " + why, outpassId);
            Jdbc.update(c, "UPDATE outpass_qr_tokens SET status = 'REVOKED' WHERE outpass_id = ?", outpassId);
            NotificationService.create(c, Role.STUDENT, Jdbc.toLong(row.get("student_id")), "Outpass revoked",
                    "Outpass " + row.get("outpass_code") + " was revoked. Reason: " + why, outpassId, "REVOKED:" + outpassId);
            AuditService.log(c, actor, "OUTPASS_REVOKED", "OUTPASS", String.valueOf(outpassId), why, ip);
            return null;
        });
    }

    /** Returns the application only when it belongs to the given student (students see only their own records). */
    public static Map<String, Object> findForStudent(long studentId, long outpassId) throws SQLException {
        Map<String, Object> row = OutpassDao.find(outpassId);
        if (row == null || Jdbc.toLong(row.get("student_id")) != studentId) {
            return null;
        }
        return row;
    }

    public static String humanTime(LocalDateTime t) {
        return t == null ? "" : t.format(HUMAN);
    }

    private static void emailStudent(Map<String, Object> contact, String subject, String body) {
        if (contact != null && EmailService.isEnabled()) {
            EmailService.sendAsync((String) contact.get("email"), "[Hostel Outpass] " + subject, body);
        }
    }
}
