package com.hostel.outpass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class OutpassRequestValidationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 14, 10, 0);

    @Test
    void validRequestHasNoErrors() {
        List<String> e = OutpassService.validateRequest("Medical checkup", "City hospital",
                NOW.plusHours(2), NOW.plusHours(6), "", NOW, 15);
        assertTrue(e.isEmpty(), e.toString());
    }

    @Test
    void returnBeforeDepartureIsRejected() {
        List<String> e = OutpassService.validateRequest("Home visit", "Chennai",
                NOW.plusHours(5), NOW.plusHours(3), "", NOW, 15);
        assertEquals(1, e.size());
        assertTrue(e.get(0).contains("later than the departure"));
    }

    @Test
    void returnEqualToDepartureIsRejected() {
        assertEquals(1, OutpassService.validateRequest("Home visit", "Chennai",
                NOW.plusHours(5), NOW.plusHours(5), "", NOW, 15).size());
    }

    @Test
    void pastDepartureIsRejected() {
        List<String> e = OutpassService.validateRequest("Home visit", "Chennai",
                NOW.minusHours(1), NOW.plusHours(3), "", NOW, 15);
        assertTrue(e.stream().anyMatch(s -> s.contains("past")));
    }

    @Test
    void missingFieldsAreReported() {
        List<String> e = OutpassService.validateRequest("", "", null, null, "", NOW, 15);
        assertEquals(4, e.size());
    }

    @Test
    void tooLongOutpassIsRejected() {
        List<String> e = OutpassService.validateRequest("Vacation", "Goa",
                NOW.plusDays(1), NOW.plusDays(30), "", NOW, 15);
        assertTrue(e.stream().anyMatch(s -> s.contains("at most 15 days")));
    }

    @Test
    void parentPhoneMustBeValidAndDifferentFromStudentPhone() {
        assertEquals(null, OutpassService.validateParentPhone("9876543210", "9000000011"));
        assertEquals(null, OutpassService.validateParentPhone("+919876543210", "9000000011"));
        assertTrue(OutpassService.validateParentPhone("", "9000000011") != null);
        assertTrue(OutpassService.validateParentPhone("12345", "9000000011") != null);
        assertTrue(OutpassService.validateParentPhone("abc", "9000000011") != null);
        assertTrue(OutpassService.validateParentPhone("9000000011", "9000000011").contains("different"));
        assertTrue(OutpassService.validateParentPhone("+919000000011", "9000000011").contains("different"));
    }
}
