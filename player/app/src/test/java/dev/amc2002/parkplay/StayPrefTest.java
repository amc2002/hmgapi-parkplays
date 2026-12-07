package dev.amc2002.parkplay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class StayPrefTest {

    private static StayPref.Source answering(final String json) {
        return new StayPref.Source() {
            @Override public JSONObject settings() throws Exception { return new JSONObject(json); }
        };
    }

    @Test public void trueWhenSavedTrue() {
        StringBuilder why = new StringBuilder();
        assertTrue(StayPref.read(answering("{\"stay_signed_in\":true}"), why));
        assertEquals("on (HMG-API)", why.toString());
    }

    @Test public void trueWhenSavedAsString() {
        StringBuilder why = new StringBuilder();
        assertTrue(StayPref.read(answering("{\"stay_signed_in\":\"true\"}"), why));
        assertEquals("on (HMG-API)", why.toString());
    }

    @Test public void falseWhenSavedFalse() {
        StringBuilder why = new StringBuilder();
        assertFalse(StayPref.read(answering("{\"stay_signed_in\":false}"), why));
        assertEquals("off (HMG-API)", why.toString());
    }

    @Test public void falseWhenNothingSaved() {
        StringBuilder why = new StringBuilder();
        assertFalse(StayPref.read(answering("{}"), why));
        assertEquals("off (not set)", why.toString());
    }

    private static final StayPref.Source MISSING = new StayPref.Source() {
        @Override public JSONObject settings() { return null; }
    };

    @Test public void notReadWhenHmgApiMissing() {
        StringBuilder why = new StringBuilder();
        assertNull(StayPref.read(MISSING, why));
        assertEquals("not read (HMG-API not reachable)", why.toString());
    }

    @Test public void notReadWhenSourceThrows() {
        StringBuilder why = new StringBuilder();
        assertNull(StayPref.read(new StayPref.Source() {
            @Override public JSONObject settings() throws Exception { throw new IOException("busy"); }
        }, why));
        assertTrue(why.toString(), why.toString().startsWith("not read (HMG-API error"));
    }

    /** Records what the setting was applied as. */
    static final class Applied implements StayPref.Applier {
        final List<Boolean> calls = new ArrayList<Boolean>();
        @Override public String apply(boolean stay) { calls.add(stay); return stay ? "sign-in saved" : ""; }
    }

    @Test public void refreshLeavesSignInAloneWhenNotRead() {
        Applied a = new Applied();
        String log = StayPref.refresh(MISSING, a);
        assertTrue(a.calls.isEmpty());
        assertEquals("stay signed in: not read (HMG-API not reachable), sign-in left as it was", log);
    }

    @Test public void refreshAppliesWhatWasRead() {
        Applied a = new Applied();
        String log = StayPref.refresh(answering("{\"stay_signed_in\":true}"), a);
        assertEquals(1, a.calls.size());
        assertTrue(a.calls.get(0));
        assertEquals("stay signed in: on (HMG-API), sign-in saved", log);
    }

    @Test public void refreshAppliesOffWhenNotSet() {
        Applied a = new Applied();
        assertEquals("stay signed in: off (not set)", StayPref.refresh(answering("{}"), a));
        assertFalse(a.calls.get(0));
    }

    @Test public void exitCancelsOnlyWhenTheSettingIsKnownOff() {
        assertTrue(StayPref.exitCancels(Session.Mode.MEMORY));
        assertFalse(StayPref.exitCancels(Session.Mode.KEEP));
        assertFalse(StayPref.exitCancels(Session.Mode.UNKNOWN));
    }

    @Test public void modSettingsFileMatchesSpec() throws Exception {
        // unit tests run in player/app
        String text = new String(Files.readAllBytes(new File("../mod/parkplays/settings.json").toPath()),
            StandardCharsets.UTF_8);
        JSONArray list = new JSONObject(text).getJSONArray("settings");
        assertEquals(1, list.length());
        JSONObject s = list.getJSONObject(0);
        assertEquals(StayPref.KEY, s.getString("key"));
        assertEquals("stay_signed_in", s.getString("key"));
        assertEquals("toggle", s.getString("type"));
        assertFalse(s.getBoolean("default"));
        assertEquals("Stay signed in", s.getString("title"));
        String d = s.getString("description");
        assertTrue(d, d.contains("slight security risk"));
        assertTrue(d, d.contains("never saved"));
    }
}
