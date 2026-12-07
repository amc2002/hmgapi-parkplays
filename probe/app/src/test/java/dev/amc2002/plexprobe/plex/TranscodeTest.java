package dev.amc2002.plexprobe.plex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TranscodeTest {
    private static String url480() {
        return Transcode.url("https://1-2-3-4.abc.plex.direct:32400", "/video/:/transcode/universal/start.m3u8", "123",
            Preset.P480_2500, "sess", 90500, PlexHeaders.build("cid", "tok"));
    }

    @Test public void presetsMatchTheDesign() throws Exception {
        assertEquals("1280x720", Preset.P720_4000.resolution);
        assertEquals(4000, Preset.P720_4000.kbps);
        assertEquals(100, Preset.P720_4000.quality);
        assertEquals("720x480", Preset.P480_2500.resolution);
        assertEquals(2500, Preset.P480_2500.kbps);
        assertEquals(100, Preset.P480_2500.quality);
    }

    @Test public void profileExtraCapsBitrateAndAsksForH264InTs() throws Exception {
        assertEquals("add-settings(DirectPlayStreamSelection=true)"
            + "+add-limitation(scope=videoCodec&scopeName=*&type=upperBound&name=video.bitrate&value=2500&replace=true)"
            + "+add-transcode-target(type=videoProfile&context=streaming&protocol=hls&container=mpegts&videoCodec=h264&audioCodec=aac)",
            Transcode.profileExtra(2500));
    }

    @Test public void startUrlHasBaseAndEndpoint() throws Exception {
        assertTrue(url480().startsWith("https://1-2-3-4.abc.plex.direct:32400/video/:/transcode/universal/start.m3u8?"));
    }

    @Test public void startUrlCarriesTheTranscodeParameters() throws Exception {
        String u = url480();
        assertTrue(u.contains("path=%2Flibrary%2Fmetadata%2F123"));
        assertTrue(u.contains("videoResolution=720x480"));
        assertTrue(u.contains("videoQuality=100"));
        assertTrue(u.contains("offset=90"));
        assertTrue(u.contains("directPlay=0"));
        assertTrue(u.contains("directStream=0"));
        assertTrue(u.contains("protocol=hls"));
        assertTrue(u.contains("subtitles=none"));
        assertTrue(u.contains("session=sess"));
        assertTrue(u.contains("value%3D2500"));
    }

    @Test public void headersRideAsQueryParameters() throws Exception {
        String u = url480();
        assertTrue(u.contains("X-Plex-Token=tok"));
        assertTrue(u.contains("X-Plex-Client-Identifier=cid"));
        assertTrue(u.contains("X-Plex-Product=EV6+Plex+Probe"));
    }
}
