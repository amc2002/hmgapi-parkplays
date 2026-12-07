package dev.amc2002.plexprobe.play;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PlaybackStatsTest {
    @Test public void summarisesAGoodRun() {
        PlaybackStats s = new PlaybackStats();
        s.started(1000);
        s.firstFrame(3400);
        s.rebuffer();
        s.dropped(3);
        s.dropped(2);
        assertEquals("ttff=2400 rebuffers=1 dropped=5 errors=0", s.summary());
    }

    @Test public void noFrameShowsDashAndFirstError() {
        PlaybackStats e = new PlaybackStats();
        e.started(0);
        e.error("Source error");
        e.error("x");
        assertEquals("ttff=- rebuffers=0 dropped=0 errors=2: Source error", e.summary());
    }

    @Test public void onlyFirstFrameCounts() {
        PlaybackStats s = new PlaybackStats();
        s.started(0);
        s.firstFrame(500);
        s.firstFrame(9000);
        assertEquals("ttff=500 rebuffers=0 dropped=0 errors=0", s.summary());
    }

    @Test public void bufferingBeforeFirstFrameIsNotARebuffer() {
        PlaybackStats s = new PlaybackStats();
        s.started(0);
        s.buffering();
        s.firstFrame(800);
        s.buffering();
        assertEquals("ttff=800 rebuffers=1 dropped=0 errors=0", s.summary());
    }

    @Test public void decoderCountersRaiseTheDroppedTotal() {
        PlaybackStats s = new PlaybackStats();
        s.started(0);
        s.firstFrame(100);
        s.dropped(3);
        s.decoderDropped(41);
        assertEquals("ttff=100 rebuffers=0 dropped=41 errors=0", s.summary());
        s.decoderDropped(10); // never lowers it
        assertEquals("ttff=100 rebuffers=0 dropped=41 errors=0", s.summary());
    }
}
