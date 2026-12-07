package dev.amc2002.parkplay;

import hmgapi.client.HmgApi;
import org.json.JSONObject;

/**
 * The mod's "Stay signed in" setting (settings.json, key stay_signed_in), read through HMG-API. HMG-API answers only
 * saved values ({} before the first save), so nothing saved means off. When HMG-API can't be asked at all the answer
 * is "not read" (null): the sign-in is then left as it is (final review: a slow start must not delete a saved one).
 */
public final class StayPref {

    public static final String KEY = "stay_signed_in";

    /** The mod's settings as HMG-API answers them, or null when HMG-API isn't there. */
    public interface Source {
        JSONObject settings() throws Exception;
    }

    /** Puts the setting into effect (Settings.applyStay); returns a note for the log, or "". */
    public interface Applier {
        String apply(boolean stay);
    }

    private StayPref() {}

    /**
     * TRUE when saved as on, FALSE when saved as off or never saved, null when HMG-API could not be asked;
     * {@code why} gets a short reason for the log.
     */
    public static Boolean read(Source src, StringBuilder why) {
        JSONObject s;
        try {
            s = src.settings();
        } catch (Exception e) {
            why.append("not read (HMG-API error: ").append(e.getMessage()).append(')');
            return null;
        }
        if (s == null) {
            why.append("not read (HMG-API not reachable)");
            return null;
        }
        if (!s.has(KEY)) {
            why.append("off (not set)");
            return false;
        }
        Object v = s.opt(KEY);
        boolean on = Boolean.TRUE.equals(v) || "true".equals(String.valueOf(v));
        why.append(on ? "on (HMG-API)" : "off (HMG-API)");
        return on;
    }

    /** Reads the setting and applies it when it was read; returns the log line. Blocks: off the UI thread. */
    public static String refresh(Source src, Applier applier) {
        StringBuilder why = new StringBuilder();
        Boolean stay = read(src, why);
        if (stay == null) return "stay signed in: " + why + ", sign-in left as it was";
        String note = applier.apply(stay);
        return "stay signed in: " + why + (note.isEmpty() ? "" : ", " + note);
    }

    /** Exit signs out first only when the setting is known to be off. */
    public static boolean exitCancels(Session.Mode mode) {
        return mode == Session.Mode.MEMORY;
    }

    /** HMG-API's answer for this app's mod (3 s timeout). Blocks: call it off the UI thread. */
    public static Source hmgapi() {
        return new Source() {
            @Override public JSONObject settings() throws Exception {
                HmgApi api = HmgApi.connect().timeout(3000);
                if (!api.available() || api.mod() == null) return null;
                return api.settings();
            }
        };
    }
}
