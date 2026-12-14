package com.hostel.outpass.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TokenAndJsonTest {

    @Test
    void qrTokensAreUniqueAndWellFormed() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            String t = TokenUtil.newQrToken();
            assertTrue(TokenUtil.looksLikeQrToken(t), t);
            assertTrue(seen.add(t), "duplicate token");
        }
    }

    @Test
    void tokenFormatCheckRejectsGarbage() {
        assertFalse(TokenUtil.looksLikeQrToken("short"));
        assertFalse(TokenUtil.looksLikeQrToken("' OR 1=1 --"));
        assertFalse(TokenUtil.looksLikeQrToken(null));
    }

    @Test
    void outpassCodeFormat() {
        String c = TokenUtil.newOutpassCode(LocalDate.of(2026, 10, 14));
        assertTrue(c.matches("OP20261014-[A-Z2-9]{6}"), c);
    }

    @Test
    void constantTimeEquals() {
        assertTrue(TokenUtil.constantTimeEquals("abc", "abc"));
        assertFalse(TokenUtil.constantTimeEquals("abc", "abd"));
        assertFalse(TokenUtil.constantTimeEquals(null, "abc"));
    }

    @Test
    void jsonEscapesDangerousCharacters() {
        Map<String, Object> m = Json.obj();
        m.put("name", "<b>\"x\"</b>\n");
        m.put("ok", true);
        m.put("n", null);
        String j = Json.toJson(m);
        assertFalse(j.contains("<"));
        assertTrue(j.contains("\\\"x\\\""));
        assertTrue(j.contains("\\n"));
        assertEquals("{\"name\":\"\\u003cb\\u003e\\\"x\\\"\\u003c/b\\u003e\\n\",\"ok\":true,\"n\":null}", j);
    }

    @Test
    void loginThrottleBlocksAfterFiveFailures() {
        LoginThrottle t = new LoginThrottle();
        long now = 1_000_000L;
        for (int i = 0; i < 4; i++) {
            t.recordFailure("k", now);
        }
        assertFalse(t.isBlocked("k", now));
        t.recordFailure("k", now);
        assertTrue(t.isBlocked("k", now));
        assertFalse(t.isBlocked("k", now + LoginThrottle.WINDOW_MILLIS + 1), "window expires");
        t.recordFailure("k2", now);
        t.reset("k2");
        assertFalse(t.isBlocked("k2", now));
    }
}
