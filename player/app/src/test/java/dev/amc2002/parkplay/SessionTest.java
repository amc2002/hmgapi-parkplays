package dev.amc2002.parkplay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class SessionTest {

    /** SharedPreferences stand-in: what is "on the head unit's storage". */
    static final class Disk implements Session.Store {
        final Map<String, String> m = new HashMap<String, String>();
        @Override public String get(String k) { return m.get(k); }
        @Override public void put(String k, String v) { m.put(k, v); }
        @Override public void remove(String k) { m.remove(k); }
    }

    @Test public void unknownModeReadsDiskAndWritesMemoryOnly() {
        Disk d = new Disk();
        d.put("token", "a");
        Session s = new Session(d);
        assertEquals("a", s.get("token"));
        s.put("token", "b");
        assertEquals("b", s.get("token"));
        assertEquals("a", d.get("token"));
    }

    @Test public void memoryModeNeverWritesDisk() {
        Disk d = new Disk();
        Session s = new Session(d);
        s.apply(false);
        s.put("token", "t");
        assertNull(d.get("token"));
        assertEquals("t", s.get("token"));
        assertEquals(Session.Mode.MEMORY, s.mode());
    }

    @Test public void keepModeWritesDisk() {
        Disk d = new Disk();
        Session s = new Session(d);
        s.apply(true);
        s.put("serverToken", "s");
        assertEquals("s", d.get("serverToken"));
        assertEquals(Session.Mode.KEEP, s.mode());
    }

    @Test public void switchingOffMovesSavedSignInIntoMemoryAndDeletesItFromDisk() {
        Disk d = new Disk();
        for (String k : Session.KEYS) d.put(k, "v-" + k);
        Session s = new Session(d);
        assertEquals("saved sign-in moved to memory", s.apply(false));
        for (String k : Session.KEYS) {
            assertEquals("v-" + k, s.get(k));
            assertNull(k, d.get(k));
        }
    }

    @Test public void switchingOnSavesTheSignInFromMemory() {
        Disk d = new Disk();
        Session s = new Session(d);
        s.apply(false);
        s.put("token", "t");
        assertEquals("sign-in saved", s.apply(true));
        assertEquals("t", d.get("token"));
    }

    @Test public void applyWithNothingToMoveSaysNothing() {
        Session s = new Session(new Disk());
        assertEquals("", s.apply(false));
        assertEquals("", s.apply(true));
    }

    @Test public void memoryModeIgnoresStaleDiskValue() {
        Disk d = new Disk();
        Session s = new Session(d);
        s.apply(false);
        d.put("token", "x");
        assertNull(s.get("token"));
    }

    @Test public void clearForgetsBothPlaces() {
        Disk d = new Disk();
        Session s = new Session(d);
        s.apply(true);
        s.put("token", "t");
        s.clear();
        assertNull(s.get("token"));
        assertNull(d.get("token"));
    }
}
