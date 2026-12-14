package com.hostel.outpass.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/** Server-side input validation. Client-side checks are only a convenience. */
public final class ValidationUtil {

    private static final Pattern NAME = Pattern.compile("^[\\p{L}][\\p{L} .'-]{1,99}$");
    private static final Pattern REGISTER_NO = Pattern.compile("^[A-Za-z0-9]{5,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,190}\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{10,15}$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_.]{4,40}$");
    private static final Pattern PHOTO = Pattern.compile("^(https://[^\\s\"'<>]+|/assets/[^\\s\"'<>]+)$");
    private static final DateTimeFormatter DT_MIN = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter DT_SEC = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private ValidationUtil() {
    }

    public static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    public static boolean isValidName(String s) {
        return s != null && NAME.matcher(s).matches();
    }

    public static boolean isValidRegisterNo(String s) {
        return s != null && REGISTER_NO.matcher(s).matches();
    }

    public static boolean isValidEmail(String s) {
        return s != null && s.length() <= 120 && EMAIL.matcher(s).matches();
    }

    public static boolean isValidPhone(String s) {
        return s != null && PHONE.matcher(s).matches();
    }

    public static boolean isValidUsername(String s) {
        return s != null && USERNAME.matcher(s).matches();
    }

    /** 8-72 characters with at least one letter and one digit. */
    public static boolean isValidPassword(String s) {
        if (s == null || s.length() < 8 || s.length() > 72) {
            return false;
        }
        boolean letter = false;
        boolean digit = false;
        for (char c : s.toCharArray()) {
            if (Character.isLetter(c)) {
                letter = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            }
        }
        return letter && digit;
    }

    /** Empty is allowed (photo is optional). */
    public static boolean isValidPhotoUrl(String s) {
        return s == null || s.isEmpty() || (s.length() <= 255 && PHOTO.matcher(s).matches());
    }

    public static boolean lengthBetween(String s, int min, int max) {
        return s != null && s.length() >= min && s.length() <= max;
    }

    /** Parses the value of an HTML datetime-local input. Returns null if invalid. */
    public static LocalDateTime parseDateTimeLocal(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(s.trim(), s.trim().length() > 16 ? DT_SEC : DT_MIN);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Neutralises spreadsheet formula injection when exporting CSV. */
    public static String csvSafe(String s) {
        if (s == null) {
            return "";
        }
        String v = s;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
