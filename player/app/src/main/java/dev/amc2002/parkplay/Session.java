package dev.amc2002.parkplay;

import java.util.HashMap;
import java.util.Map;

/**
 * Where the sign-in (account token and server) lives. With "Stay signed in" off (MEMORY) it is kept in memory only and
 * never written to storage; with it on (KEEP) it is also saved. Until the setting is read (UNKNOWN) a saved sign-in can
 * still be read, but nothing new is written to storage.
 */
public final class Session {

    /** The storage behind the session (SharedPreferences in the app, a map in tests). */
    public interface Store {
        String get(String k);
        void put(String k, String v);
        void remove(String k);
    }

    public enum Mode { UNKNOWN, KEEP, MEMORY }

    /** Everything that makes up a sign-in. */
    public static final String[] KEYS = {"token", "serverBase", "serverToken", "serverName", "serverKind"};

    private final Store disk;
    private final Map<String, String> memory = new HashMap<String, String>();
    private Mode mode = Mode.UNKNOWN;

    public Session(Store disk) { this.disk = disk; }

    public synchronized Mode mode() { return mode; }

    public synchronized String get(String key) {
        String v = memory.get(key);
        if (v != null || mode == Mode.MEMORY) return v;
        return disk.get(key);
    }

    public synchronized void put(String key, String value) {
        if (value == null) memory.remove(key);
        else memory.put(key, value);
        if (mode == Mode.KEEP) {
            if (value == null) disk.remove(key);
            else disk.put(key, value);
        }
    }

    /** Sets the mode from the setting; returns a short note for the log when the sign-in moved, else "". */
    public synchronized String apply(boolean stay) {
        boolean moved = false;
        if (stay) {
            mode = Mode.KEEP;
            for (String k : KEYS) {
                String v = memory.get(k);
                if (v != null && !v.equals(disk.get(k))) {
                    disk.put(k, v);
                    moved = true;
                }
            }
            return moved ? "sign-in saved" : "";
        }
        mode = Mode.MEMORY;
        for (String k : KEYS) {
            String v = disk.get(k);
            if (v == null) continue;
            if (!memory.containsKey(k)) memory.put(k, v);
            disk.remove(k);
            moved = true;
        }
        return moved ? "saved sign-in moved to memory" : "";
    }

    /** Forgets the sign-in in memory and in storage. */
    public synchronized void clear() {
        for (String k : KEYS) {
            memory.remove(k);
            disk.remove(k);
        }
    }
}
