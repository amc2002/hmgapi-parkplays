package dev.amc2002.parkplay.plex;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PresetTest {
    @Test public void fourPresetsMatchTheGlobalConstraints() {
        assertEquals("1280x720", Preset.P720_HIGH.resolution);
        assertEquals(4000, Preset.P720_HIGH.kbps);
        assertEquals(100, Preset.P720_HIGH.quality);
        assertEquals("1280x720", Preset.P720_STD.resolution);
        assertEquals(2500, Preset.P720_STD.kbps);
        assertEquals("720x480", Preset.P480_HIGH.resolution);
        assertEquals(2500, Preset.P480_HIGH.kbps);
        assertEquals("720x480", Preset.P480_STD.resolution);
        assertEquals(1500, Preset.P480_STD.kbps);
        assertEquals(100, Preset.P480_STD.quality);
    }

    @Test public void labels() {
        assertEquals("720p high", Preset.P720_HIGH.label);
        assertEquals("720p standard", Preset.P720_STD.label);
        assertEquals("480p high", Preset.P480_HIGH.label);
        assertEquals("480p standard", Preset.P480_STD.label);
    }
}
