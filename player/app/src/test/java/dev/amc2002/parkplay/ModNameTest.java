package dev.amc2002.parkplay;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.json.JSONObject;
import org.junit.Test;

/** The name shown in HMG-API and on the launcher tile (renamed 2026-12-03); renamed throughout 2026-12-03: mod id, package and stick folder (fresh install). */
public class ModNameTest {
    /** 0.13.0 (before going public): the mod id and stick folder follow the name, ParkPlays. The Android package
     *  stays dev.amc2002.parkplay (never shown; changing it would touch every source file). */
    @Test public void modAndLauncherAreNamedParkPlays() throws Exception {
        JSONObject m = new JSONObject(new String(Files.readAllBytes(new File("../mod/parkplays/mod.json").toPath()),
            StandardCharsets.UTF_8));
        assertEquals("ParkPlays", m.getString("name"));
        assertEquals("parkplays", m.getString("id"));
        assertEquals("dev.amc2002.parkplay", m.getJSONArray("apps").getJSONObject(0).getString("package"));
        assertEquals("ParkPlays", m.getJSONArray("usb").getString(0));
        assertEquals("parkplays", m.getJSONObject("provides").getJSONArray("launcher").getJSONObject(0).getString("id"));
        assertEquals("ParkPlays", m.getJSONObject("provides").getJSONArray("launcher").getJSONObject(0).getString("title"));
    }

    /** "Plex" only describes what it plays, with the disclaimer (the name itself carries no Plex). */
    @Test public void descriptionSaysItPlaysPlexAndIsNotAffiliated() throws Exception {
        JSONObject m = new JSONObject(new String(Files.readAllBytes(new File("../mod/parkplays/mod.json").toPath()),
            StandardCharsets.UTF_8));
        String d = m.getString("description");
        org.junit.Assert.assertTrue(d, d.startsWith("Plays your Plex library"));
        org.junit.Assert.assertTrue(d, d.contains("Not affiliated with Plex, Inc."));
        org.junit.Assert.assertFalse(m.getString("name"), m.getString("name").toLowerCase().contains("plex"));
    }
}
