package com.hostel.outpass.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/** Generators for unpredictable identifiers. Everything uses SecureRandom. */
public final class TokenUtil {

    private static final SecureRandom RANDOM = new SecureRandom();
    /** No 0/O/1/I so codes can be read out loud and typed without confusion. */
    private static final char[] CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private TokenUtil() {
    }

    /** 256-bit random value, URL-safe Base64 (43 characters). This is the content of the QR code. */
    public static String newQrToken() {
        return randomBase64Url(32);
    }

    public static String newCsrfToken() {
        return randomBase64Url(24);
    }

    /** Example: OP20261014-7KQ2MX */
    public static String newOutpassCode(LocalDate date) {
        StringBuilder sb = new StringBuilder("OP")
                .append(date.format(DateTimeFormatter.BASIC_ISO_DATE)).append('-');
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS[RANDOM.nextInt(CODE_CHARS.length)]);
        }
        return sb.toString();
    }

    public static boolean looksLikeQrToken(String s) {
        return s != null && s.matches("[A-Za-z0-9_-]{43}");
    }

    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                b.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String randomBase64Url(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
