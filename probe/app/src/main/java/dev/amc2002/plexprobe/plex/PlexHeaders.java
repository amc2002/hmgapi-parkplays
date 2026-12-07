package dev.amc2002.plexprobe.plex;

import java.util.LinkedHashMap;
import java.util.Map;

/** The X-Plex-* client headers sent with every Plex request. */
public final class PlexHeaders {
    private PlexHeaders() {}

    public static Map<String, String> build(String clientId, String tokenOrNull) {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("X-Plex-Product", "EV6 Plex Probe");
        h.put("X-Plex-Version", "0.1.2");
        h.put("X-Plex-Platform", "Android");
        h.put("X-Plex-Platform-Version", "4.4.2");
        h.put("X-Plex-Device", "EV6 head unit");
        h.put("X-Plex-Device-Name", "EV6");
        h.put("X-Plex-Client-Identifier", clientId);
        h.put("Accept", "application/json");
        if (tokenOrNull != null) h.put("X-Plex-Token", tokenOrNull);
        return h;
    }
}
