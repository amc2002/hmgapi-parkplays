package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PlayerLogicTest {
    // ---- Fit (screen 1920x720 = 2.667:1, wider than every source: height-limited, pillarboxed)
    @Test public void fitScopeMovie() {
        assertArrayEquals(new int[] {97, 0, 1726, 720}, Fit.box(1280, 534, 1f, 1920, 720));
    }

    @Test public void fitSixteenByNine() {
        assertArrayEquals(new int[] {320, 0, 1280, 720}, Fit.box(1280, 720, 1f, 1920, 720));
    }

    @Test public void fitAnamorphicUsesPixelRatio() {
        assertArrayEquals(new int[] {320, 0, 1280, 720}, Fit.box(720, 480, 1.1852f, 1920, 720));
    }

    @Test public void fitTallerScreenLetterboxes() {
        // 16:9 source on a 4:3 area 960x720 -> width-limited: w=960, h=540, y=90
        assertArrayEquals(new int[] {0, 90, 960, 540}, Fit.box(1280, 720, 1f, 960, 720));
    }

    @Test public void fitUnknownSizeFillsTheScreen() {
        assertArrayEquals(new int[] {0, 0, 1920, 720}, Fit.box(0, 0, 1f, 1920, 720));
    }

    // ---- RetryPolicy
    @Test public void ioErrorRetries() {
        assertEquals(RetryPolicy.Decision.RETRY, new RetryPolicy().onError(-1, 0));
    }

    @Test public void serverErrorRetriesButClientErrorGivesUp() {
        RetryPolicy p = new RetryPolicy();
        assertEquals(RetryPolicy.Decision.RETRY, p.onError(503, 0));
        assertEquals(RetryPolicy.Decision.GIVE_UP_TERMINAL, p.onError(400, 1000));
        assertEquals(RetryPolicy.Decision.GIVE_UP_TERMINAL, new RetryPolicy().onError(404, 0));
    }

    @Test public void playingAgainResetsTheCount() {
        RetryPolicy p = new RetryPolicy();
        for (int i = 0; i < 10; i++) p.onError(-1, i * 1_000L);
        p.onPlaying();
        assertEquals(RetryPolicy.Decision.RETRY, p.onError(-1, 11_000));
    }

    // ---- AudioStages
    @Test public void audioStopsBeforeTheTrack() {
        AudioStages a = new AudioStages();
        a.enabled();
        a.decoder("OMX.google.aac.decoder");
        a.format("audio/mp4a-latm", 48000, 2);
        assertEquals("enabled>decoder(OMX.google.aac.decoder)>format(audio/mp4a-latm 48000Hz 2ch) | stopped before: track",
            a.summary());
    }

    @Test public void audioAllStagesErrorsAndMusicActive() {
        AudioStages a = new AudioStages();
        a.enabled();
        a.decoder("d");
        a.format("audio/mp4a-latm", 44100, 2);
        a.track();
        a.advancing();
        a.error("sink", "boom");
        a.musicActive(false);
        assertEquals("enabled>decoder(d)>format(audio/mp4a-latm 44100Hz 2ch)>track>advancing | all stages reached"
            + " | musicActive=false | errors: sink: boom", a.summary());
    }

    @Test public void audioNothingYet() {
        assertEquals(" | stopped before: enabled", new AudioStages().summary());
    }

    // ---- ReportClock
    @Test public void reportsAtMostEveryTenSeconds() {
        ReportClock c = new ReportClock();
        assertTrue(c.due(0));
        assertFalse(c.due(5_000));
        assertTrue(c.due(10_000));
        assertFalse(c.due(19_999));
        assertTrue(c.due(20_000));
    }
}
