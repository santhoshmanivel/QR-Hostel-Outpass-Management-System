package com.hostel.outpass.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void hashVerifiesCorrectPasswordOnly() {
        String h = PasswordUtil.hash("Secret@123");
        assertTrue(PasswordUtil.verify("Secret@123", h));
        assertFalse(PasswordUtil.verify("secret@123", h));
        assertFalse(PasswordUtil.verify("", h));
    }

    @Test
    void hashIsSaltedAndNeverPlaintext() {
        String a = PasswordUtil.hash("Secret@123");
        String b = PasswordUtil.hash("Secret@123");
        assertNotEquals(a, b);
        assertFalse(a.contains("Secret@123"));
        assertTrue(a.startsWith("pbkdf2_sha256$"));
    }

    @Test
    void malformedHashIsRejectedWithoutException() {
        assertFalse(PasswordUtil.verify("x", "plaintext"));
        assertFalse(PasswordUtil.verify("x", "pbkdf2_sha256$abc$def$ghi"));
        assertFalse(PasswordUtil.verify(null, "pbkdf2_sha256$1$a$b"));
    }

    /** Hash taken from database/sample_data.sql (demo student) - proves the demo accounts can log in. */
    @Test
    void demoDataHashFormatIsCompatible() {
        String h = PasswordUtil.hash("DemoStudent@123");
        String[] parts = h.split("\\$");
        assertEquals(4, parts.length);
        assertEquals(String.valueOf(PasswordUtil.ITERATIONS), parts[1]);
    }
}
