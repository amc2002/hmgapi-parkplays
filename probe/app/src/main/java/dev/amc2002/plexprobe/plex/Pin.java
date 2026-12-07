package dev.amc2002.plexprobe.plex;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * A plex.tv sign-in PIN. Created with POST https://plex.tv/api/v2/pins (not "strong", so the code works at
 * plex.tv/link) and polled with GET https://plex.tv/api/v2/pins/{id} until authToken is set.
 */
public final class Pin {
    public final long id;
    public final String code;
    public final String authToken; // null until the user enters the code
    public final long expiresAtMillis;

    private Pin(long id, String code, String authToken, long expiresAtMillis) {
        this.id = id;
        this.code = code;
        this.authToken = authToken;
        this.expiresAtMillis = expiresAtMillis;
    }

    public static Pin parse(JSONObject o) throws JSONException {
        return parse(o, System.currentTimeMillis());
    }

    /**
     * Expiry follows expiresIn from the local clock, so a wrong head unit clock cannot keep a dead code on screen
     * or expire every new one at once; expiresAt (server clock) is only a fallback.
     */
    public static Pin parse(JSONObject o, long nowMillis) throws JSONException {
        String token = o.isNull("authToken") ? null : o.optString("authToken", null);
        if (token != null && token.isEmpty()) token = null;
        long expires;
        if (o.has("expiresIn")) expires = nowMillis + o.optLong("expiresIn", 0) * 1000L;
        else expires = parseIsoUtc(o.optString("expiresAt", ""));
        if (expires < 0) expires = nowMillis;
        return new Pin(o.getLong("id"), o.getString("code"), token, expires);
    }

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtMillis;
    }

    /** "2026-12-01T09:10:00Z", optionally with fractional seconds (dropped); -1 when unparseable. */
    static long parseIsoUtc(String s) {
        if (s == null || s.length() < 20) return -1;
        String whole = s.substring(0, 19) + "Z";
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            return f.parse(whole).getTime();
        } catch (ParseException e) {
            return -1;
        }
    }
}
