package dev.amc2002.plexprobe.plex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Map;
import org.junit.Test;

public class PlexHeadersTest {
    @Test public void noTokenBeforeSignIn() throws Exception {
        assertFalse(PlexHeaders.build("cid", null).containsKey("X-Plex-Token"));
    }

    @Test public void tokenAfterSignIn() throws Exception {
        assertEquals("tok", PlexHeaders.build("cid", "tok").get("X-Plex-Token"));
    }

    @Test public void clientHeadersMatchTheGlobalConstraints() throws Exception {
        Map<String, String> h = PlexHeaders.build("cid", null);
        assertEquals("EV6 Plex Probe", h.get("X-Plex-Product"));
        assertEquals("0.1.2", h.get("X-Plex-Version"));
        assertEquals("Android", h.get("X-Plex-Platform"));
        assertEquals("4.4.2", h.get("X-Plex-Platform-Version"));
        assertEquals("EV6 head unit", h.get("X-Plex-Device"));
        assertEquals("EV6", h.get("X-Plex-Device-Name"));
        assertEquals("cid", h.get("X-Plex-Client-Identifier"));
        assertEquals("application/json", h.get("Accept"));
    }
}
