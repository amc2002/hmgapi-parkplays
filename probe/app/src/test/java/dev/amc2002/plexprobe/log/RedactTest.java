package dev.amc2002.plexprobe.log;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RedactTest {
    @Test public void tokenInQuery() {
        assertEquals("https://h/x?a=1&X-Plex-Token=<redacted>&b=2", Redact.text("https://h/x?a=1&X-Plex-Token=abcDEF123&b=2"));
    }
    @Test public void tokenAtEndOfQuery() {
        assertEquals("https://h/x?X-Plex-Token=<redacted>", Redact.text("https://h/x?X-Plex-Token=abc-DEF_123"));
    }
    @Test public void tokenInHeaderForm() {
        assertEquals("X-Plex-Token: <redacted>", Redact.text("X-Plex-Token: abcDEF123"));
    }
    @Test public void authTokenInJson() {
        assertEquals("{\"authToken\":\"<redacted>\",\"id\":5}", Redact.text("{\"authToken\":\"abc\",\"id\":5}"));
    }
    @Test public void accessTokenInJson() {
        assertEquals("{\"accessToken\": \"<redacted>\"}", Redact.text("{\"accessToken\": \"abc\"}"));
    }
    @Test public void caseInsensitive() {
        assertEquals("x-plex-token=<redacted>", Redact.text("x-plex-token=abc"));
    }
    @Test public void urlEncodedTokenParamName() {
        assertEquals("X-Plex-Token%3D<redacted>", Redact.text("X-Plex-Token%3Dabc"));
    }
    @Test public void nothingToRedact() {
        assertEquals("no secrets", Redact.text("no secrets"));
    }
    @Test public void nullStaysNull() {
        assertEquals("null", Redact.text(null));
    }
}
