package dev.amc2002.parkplay.log;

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
    // 0.14.0 (going public): logs may be posted in public issues, so server addresses are masked too
    private static final String ID = "0123456789abcdef0123456789abcdef";

    @Test public void plexDirectHostIsMasked() {
        assertEquals("[server] PLEX9 remote <server>.plex.direct HTTP 200",
            Redact.text("[server] PLEX9 remote 198-51-100-7." + ID + ".plex.direct HTTP 200"));
    }
    @Test public void ipv6PlexDirectHostIsMasked() {
        assertEquals("<server>.plex.direct", Redact.text("2001-db8-0-0-0-0-0-1." + ID + ".plex.direct"));
    }
    @Test public void ipv4InExceptionIsMasked() {
        assertEquals("failed to connect to <server>.plex.direct/<ip> (port 32400)",
            Redact.text("failed to connect to <server>.plex.direct/198.51.100.7 (port 32400)"));
    }
    @Test public void ipv4UrlAndLanAreMasked() {
        assertEquals("http://<ip>:32400/x", Redact.text("http://192.168.1.20:32400/x"));
    }
    @Test public void ipv6IsMasked() {
        assertEquals("http://[<ip>]:32400", Redact.text("http://[2001:db8::1]:32400"));
    }
    @Test public void lookAlikesAreKept() {
        for (String s : new String[] {"ParkPlays 0.13.0 started", "CVEV.USA.0000.V015.012.260507",
                "22:31:36.670 [load] 1470KB in 2958ms", "1280x720 4000kbps", "avc1.64001F"}) {
            assertEquals(s, Redact.text(s));
        }
    }
    @Test public void tokenAndHostTogether() {
        assertEquals("https://<server>.plex.direct:32400/x?X-Plex-Token=<redacted>",
            Redact.text("https://198-51-100-7." + ID + ".plex.direct:32400/x?X-Plex-Token=abc"));
    }

    // final review: an address that ends a sentence, and servers on their own domain names
    @Test public void ipv4BeforeAFullStopIsMasked() {
        assertEquals("connected to <ip>.", Redact.text("connected to 192.168.1.20."));
    }
    @Test public void registeredServerHostIsMasked() {
        Redact.server("media.example.com");
        assertEquals("[server] PLEX9 remote <server> HTTP 200", Redact.text("[server] PLEX9 remote media.example.com HTTP 200"));
        assertEquals("Unable to resolve host \"<server>\": No address", Redact.text("Unable to resolve host \"media.example.com\": No address"));
    }
    @Test public void serverUrlRegistersItsHost() {
        Redact.serverUrl("https://movies.example.org:32400");
        assertEquals("failed to connect to <server>/<ip> (port 32400)",
            Redact.text("failed to connect to movies.example.org/198.51.100.7 (port 32400)"));
    }
    @Test public void blankOrPlaceholderHostsAreNotRegistered() {
        Redact.server(null);
        Redact.server("");
        Redact.server("lan");
        Redact.serverUrl("not a url");
        assertEquals("lan ok", Redact.text("lan ok"));
    }

    @Test public void nothingToRedact() {
        assertEquals("no secrets", Redact.text("no secrets"));
    }
    @Test public void nullStaysNull() {
        assertEquals("null", Redact.text(null));
    }
}
