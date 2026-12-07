package dev.amc2002.parkplay.plex;

import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/** Progress reports: POST <server>/:/timeline (header X-Plex-Session-Identifier = the stream's session). */
public final class Timeline {
    public static final String PATH = "/:/timeline";

    private Timeline() {}

    public static Map<String, String> params(String ratingKey, String state, long timeMs, long durationMs) {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("ratingKey", ratingKey);
        p.put("key", "/library/metadata/" + ratingKey);
        p.put("time", String.valueOf(timeMs));
        p.put("state", state);
        p.put("duration", String.valueOf(durationMs));
        return p;
    }

    /** From an HTTP answer: only a successful JSON answer can say the session ended (a 400 answer is HTML). */
    public static boolean terminated(int httpCode, String body) {
        if (httpCode / 100 != 2 || body == null || !body.trim().startsWith("{")) return false;
        try {
            return terminated(new JSONObject(body));
        } catch (org.json.JSONException e) {
            return false;
        }
    }

    /** The server ended this session (admin stop, paused too long): stop reporting. */
    public static boolean terminated(JSONObject responseBody) {
        JSONObject mc = responseBody.optJSONObject("MediaContainer");
        return mc != null && mc.has("terminationCode");
    }
}
