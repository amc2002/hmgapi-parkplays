package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * 0.12.0: drop quality before a stall when the link cannot keep up: 3 media segments in a row, after the first frame,
 * that took longer to load than they play. (Review: comparing Mb/s with the requested bitrate misjudged small
 * variable-bitrate segments and the transcoder's own wait; load time against play time is what "keeping up" means.)
 */
public class SpeedWatchTest {

    @Test public void threeSegmentsSlowerThanRealTimeDrop() {
        SpeedWatch w = new SpeedWatch();
        w.firstFrame();
        assertFalse(w.segment(2500, 2000)); // 2.5 s to load 2 s of video
        assertFalse(w.segment(2500, 2000));
        assertTrue(w.segment(2500, 2000));
    }

    @Test public void keepingUpBreaksTheRun() {
        SpeedWatch w = new SpeedWatch();
        w.firstFrame();
        w.segment(2500, 2000);
        w.segment(2500, 2000);
        assertFalse(w.segment(1500, 2000)); // faster than real time
        assertFalse(w.segment(2500, 2000));
        assertFalse(w.segment(2500, 2000));
        assertTrue(w.segment(2500, 2000));
    }

    @Test public void exactlyRealTimeIsKeepingUp() {
        SpeedWatch w = new SpeedWatch();
        w.firstFrame();
        for (int i = 0; i < 5; i++) assertFalse(w.segment(2000, 2000));
    }

    @Test public void segmentsBeforeTheFirstFrameDoNotCount() {
        // the transcoder is still starting up then: slow first segments are normal
        SpeedWatch w = new SpeedWatch();
        assertFalse(w.segment(4000, 2000));
        assertFalse(w.segment(4000, 2000));
        assertFalse(w.segment(4000, 2000));
        w.firstFrame();
        assertFalse(w.segment(4000, 2000));
        assertFalse(w.segment(4000, 2000));
        assertTrue(w.segment(4000, 2000));
    }

    @Test public void aNewStreamStartsOver() {
        SpeedWatch w = new SpeedWatch();
        w.firstFrame();
        w.segment(2500, 2000);
        w.segment(2500, 2000);
        w.reset();
        w.firstFrame();
        assertFalse(w.segment(2500, 2000));
    }

    @Test public void onceItFiresTheRunStartsOver() {
        SpeedWatch w = new SpeedWatch();
        w.firstFrame();
        w.segment(2500, 2000);
        w.segment(2500, 2000);
        assertTrue(w.segment(2500, 2000));
        assertFalse(w.segment(2500, 2000));
    }

    @Test public void unknownLengthsAreIgnored() {
        SpeedWatch w = new SpeedWatch();
        w.firstFrame();
        assertFalse(w.segment(0, 2000));     // no load time measured
        assertFalse(w.segment(2500, 0));     // media length unknown (C.TIME_UNSET is passed as 0 or less)
        assertFalse(w.segment(2500, -1));
        assertFalse(w.segment(2500, 2000));
        assertFalse(w.segment(2500, 2000));
        assertTrue(w.segment(2500, 2000));   // the ignored ones neither count nor break the run
    }
}
