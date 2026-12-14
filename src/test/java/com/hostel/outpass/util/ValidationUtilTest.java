package com.hostel.outpass.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ValidationUtilTest {

    @Test
    void emailValidation() {
        assertTrue(ValidationUtil.isValidEmail("student1@example.edu"));
        assertFalse(ValidationUtil.isValidEmail("not-an-email"));
        assertFalse(ValidationUtil.isValidEmail("a@b"));
        assertFalse(ValidationUtil.isValidEmail("x'; DROP TABLE students;--@a.com"));
    }

    @Test
    void phoneRegisterNoAndNameValidation() {
        assertTrue(ValidationUtil.isValidPhone("9876543210"));
        assertTrue(ValidationUtil.isValidPhone("+919876543210"));
        assertFalse(ValidationUtil.isValidPhone("98765"));
        assertTrue(ValidationUtil.isValidRegisterNo("21CS001"));
        assertFalse(ValidationUtil.isValidRegisterNo("21 CS"));
        assertTrue(ValidationUtil.isValidName("Santhosh M"));
        assertFalse(ValidationUtil.isValidName("<script>alert(1)</script>"));
    }

    @Test
    void passwordPolicy() {
        assertTrue(ValidationUtil.isValidPassword("abcd1234"));
        assertFalse(ValidationUtil.isValidPassword("abcdefgh"));
        assertFalse(ValidationUtil.isValidPassword("12345678"));
        assertFalse(ValidationUtil.isValidPassword("a1"));
    }

    @Test
    void photoUrlOnlyAllowsHttpsOrLocalAssets() {
        assertTrue(ValidationUtil.isValidPhotoUrl(""));
        assertTrue(ValidationUtil.isValidPhotoUrl("https://example.com/a.jpg"));
        assertTrue(ValidationUtil.isValidPhotoUrl("/assets/images/a.png"));
        assertFalse(ValidationUtil.isValidPhotoUrl("javascript:alert(1)"));
        assertFalse(ValidationUtil.isValidPhotoUrl("http://example.com/a.jpg"));
    }

    @Test
    void dateTimeParsing() {
        assertEquals(LocalDateTime.of(2026, 10, 14, 17, 30), ValidationUtil.parseDateTimeLocal("2026-10-14T17:30"));
        assertEquals(LocalDateTime.of(2026, 10, 14, 17, 30, 5), ValidationUtil.parseDateTimeLocal("2026-10-14T17:30:05"));
        assertNull(ValidationUtil.parseDateTimeLocal("14/10/2026"));
        assertNull(ValidationUtil.parseDateTimeLocal(""));
        assertNull(ValidationUtil.parseDateTimeLocal(null));
    }

    @Test
    void csvFormulaInjectionIsNeutralised() {
        assertEquals("'=SUM(A1)", ValidationUtil.csvSafe("=SUM(A1)"));
        assertEquals("\"a,b\"", ValidationUtil.csvSafe("a,b"));
        assertNotNull(ValidationUtil.csvSafe(null));
    }
}
