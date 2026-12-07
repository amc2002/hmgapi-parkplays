package dev.amc2002.plexprobe.plex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import org.json.JSONObject;
import org.junit.Test;

public class PinTest {
    private static final String UNCLAIMED =
        "{\"id\":7,\"code\":\"K7Q2\",\"authToken\":null,\"expiresAt\":\"2026-12-01T09:10:00Z\"}";

    @Test public void parsesUnclaimedPin() throws Exception {
        Pin p = Pin.parse(new JSONObject(UNCLAIMED));
        assertEquals(7, p.id);
        assertEquals("K7Q2", p.code);
        assertNull(p.authToken);
    }

    @Test public void expiresAtTheGivenInstant() throws Exception {
        Pin p = Pin.parse(new JSONObject(UNCLAIMED));
        assertFalse(p.isExpired(Instant.parse("2026-12-01T09:09:59Z").toEpochMilli()));
        assertTrue(p.isExpired(Instant.parse("2026-12-01T09:10:00Z").toEpochMilli()));
    }

    @Test public void claimedPinCarriesToken() throws Exception {
        Pin p = Pin.parse(new JSONObject(
            "{\"id\":7,\"code\":\"K7Q2\",\"authToken\":\"tok\",\"expiresAt\":\"2026-12-01T09:10:00Z\"}"));
        assertEquals("tok", p.authToken);
    }

    @Test public void fractionalSecondsInExpiry() throws Exception {
        Pin p = Pin.parse(new JSONObject(
            "{\"id\":7,\"code\":\"K7Q2\",\"expiresAt\":\"2026-12-01T09:10:00.123Z\"}"));
        assertEquals(Instant.parse("2026-12-01T09:10:00Z").toEpochMilli(), p.expiresAtMillis);
    }

    @Test public void missingExpiryFallsBackToExpiresIn() throws Exception {
        long before = System.currentTimeMillis();
        Pin p = Pin.parse(new JSONObject("{\"id\":7,\"code\":\"K7Q2\",\"expiresIn\":900}"));
        long after = System.currentTimeMillis();
        assertTrue(p.expiresAtMillis >= before + 900_000L && p.expiresAtMillis <= after + 900_000L);
    }

    @Test public void expiresInUsesTheLocalClockOverExpiresAt() throws Exception {
        // Head unit clock is wrong by days: expiry must follow expiresIn from the local "now".
        Pin p = Pin.parse(new JSONObject(
            "{\"id\":7,\"code\":\"K7Q2\",\"expiresIn\":900,\"expiresAt\":\"2030-01-01T00:00:00Z\"}"), 1_000_000L);
        assertEquals(1_000_000L + 900_000L, p.expiresAtMillis);
    }

    @Test public void noExpiryAtAllIsExpiredAtOnce() throws Exception {
        Pin p = Pin.parse(new JSONObject("{\"id\":7,\"code\":\"K7Q2\"}"), 5_000L);
        assertTrue(p.isExpired(5_000L));
    }
}
