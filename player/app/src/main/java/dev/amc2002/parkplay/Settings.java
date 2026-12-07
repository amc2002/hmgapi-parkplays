package dev.amc2002.parkplay;

import android.content.Context;
import android.content.SharedPreferences;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.plex.Preset;
import java.util.UUID;

/** Everything the app saves (a few KB in SharedPreferences "player"). */
public final class Settings {
    private final SharedPreferences p;
    private final Session session;

    /** One sign-in per process: memory only, or memory + storage, as "Stay signed in" says (see Session). */
    private static Session shared;

    public Settings(Context c) {
        p = c.getApplicationContext().getSharedPreferences("player", Context.MODE_PRIVATE);
        session = shared(p);
    }

    private static synchronized Session shared(final SharedPreferences prefs) {
        if (shared == null) {
            shared = new Session(new Session.Store() {
                @Override public String get(String k) { return prefs.getString(k, null); }
                @Override public void put(String k, String v) { prefs.edit().putString(k, v).commit(); }
                @Override public void remove(String k) { prefs.edit().remove(k).commit(); }
            });
        }
        return shared;
    }

    /** Applies the "Stay signed in" setting; returns a note for the log when the sign-in moved, else "". */
    public String applyStay(boolean stay) { return session.apply(stay); }

    /** True when the setting was read as on (the sign-in is saved on the head unit). */
    public boolean staysSignedIn() { return session.mode() == Session.Mode.KEEP; }

    /** KEEP (setting on), MEMORY (off) or UNKNOWN (not read yet, or HMG-API could not be asked). */
    public Session.Mode stayMode() { return session.mode(); }

    public String clientId() {
        String id = p.getString("clientId", null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            p.edit().putString("clientId", id).commit();
        }
        return id;
    }

    public String token() { return session.get("token"); }
    public void setToken(String t) { session.put("token", t); }

    public String serverBase() {
        String b = session.get("serverBase");
        dev.amc2002.parkplay.log.Redact.serverUrl(b); // 0.14.0: a saved server is masked in the log too
        return b;
    }
    public String serverToken() { return session.get("serverToken"); }
    public String serverName() { return orEmpty(session.get("serverName")); }
    public String serverKind() { return orEmpty(session.get("serverKind")); }

    private static String orEmpty(String v) { return v == null ? "" : v; }

    public void setServer(String base, String token, String name, String kind) {
        session.put("serverBase", base);
        session.put("serverToken", token);
        session.put("serverName", name);
        session.put("serverKind", kind);
    }

    public Http.Mode tlsMode() {
        try {
            return Http.Mode.valueOf(p.getString("tlsMode", Http.Mode.SYSTEM.name()));
        } catch (IllegalArgumentException e) {
            return Http.Mode.SYSTEM;
        }
    }

    public void setTlsMode(Http.Mode m) { p.edit().putString("tlsMode", m.name()).commit(); }

    public Preset quality() {
        try {
            return Preset.valueOf(p.getString("quality", Preset.P720_HIGH.name()));
        } catch (IllegalArgumentException e) {
            return Preset.P720_HIGH;
        }
    }

    public void setQuality(Preset q) { p.edit().putString("quality", q.name()).commit(); }

    /** Sync button: how much earlier the picture shows than the audio clock, in ms (kept across sign-out). */
    public int syncMs() { return p.getInt("syncMs", 0); }
    public void setSyncMs(int ms) { p.edit().putInt("syncMs", ms).commit(); }

    /** Sign out: forget the account and server (memory and storage), keep the client id and the quality choice. */
    public void clear() {
        session.clear();
        p.edit().remove("tlsMode").commit();
    }
}
