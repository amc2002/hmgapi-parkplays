package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Car run 7: the first frame arrived while the player was still in its first buffering, then nothing more came
 * (~1 Mb/s for a 4.3 Mb/s stream). One long wait must step quality down; 3-stalls-in-120-s never fired.
 */
public class LongStallTest {
    @Test public void stuckAfterFirstFrameTriggersOnce() {
        StallWatch w = new StallWatch();
        w.stall(0);                 // prepare: buffering, before the first frame
        w.firstFrame(5_000);        // picture shows, still buffering
        assertFalse(w.longStall(12_999));
        assertTrue(w.longStall(13_000));   // 8 s after the first frame (0.12.0; was 10 s)
        assertFalse(w.longStall(14_000));  // once per wait
    }

    @Test public void readyEndsTheWait() {
        StallWatch w = new StallWatch();
        w.stall(0);
        w.firstFrame(1_000);
        w.ready();
        assertFalse(w.longStall(20_000));
    }

    @Test public void rebufferWhilePlayingCountsFromItsStart() {
        StallWatch w = new StallWatch();
        w.stall(0);
        w.firstFrame(1_000);
        w.ready();
        w.stall(30_000);
        assertFalse(w.longStall(37_999));
        assertTrue(w.longStall(38_000));
    }

    // 0.12.0, car run 13: a 30 s wait after a seek never stepped down. A wait before the first frame now counts at 15 s.
    @Test public void longWaitBeforeFirstFrameCountsAt15s() {
        StallWatch w = new StallWatch();
        w.stall(0);
        w.loaded();                        // the playlist came back: the network is up, the start is just slow
        assertFalse(w.longStall(14_999));
        assertTrue(w.longStall(15_000));
        assertFalse(w.longStall(20_000)); // once per wait
    }

    // Normal starts and seeks (4-10 s in runs 12-13) stay well under it.
    @Test public void normalStartDoesNotCount() {
        StallWatch w = new StallWatch();
        w.stall(0);
        assertFalse(w.longStall(10_000));
        w.firstFrame(10_000);
        w.ready();
        assertFalse(w.longStall(30_000));
    }

    @Test public void resetForgetsTheWait() {
        StallWatch w = new StallWatch();
        w.stall(0);
        w.firstFrame(1_000);
        w.reset();
        assertFalse(w.longStall(20_000));
    }

    @Test public void eachNewWaitCanTriggerAgain() {
        StallWatch w = new StallWatch();
        w.firstFrame(0);
        w.stall(10_000);
        assertTrue(w.longStall(18_000));
        w.ready();
        w.stall(30_000);
        assertFalse(w.longStall(34_999));
        assertTrue(w.longStall(35_000)); // after a long stall in this title, 5 s
    }

    // 0.12.0 review: during a dropout nothing loads; a dead network is not a slow start, so it never drops quality.
    @Test public void deadNetworkBeforeFirstFrameDoesNotCount() {
        StallWatch w = new StallWatch();
        w.stall(0);
        assertFalse(w.longStall(60_000));
    }

    @Test public void aNewStreamNeedsItsOwnLoad() {
        StallWatch w = new StallWatch();
        w.loaded();
        w.reset();                         // a retry after an error, a seek, a quality change
        w.stall(0);
        assertFalse(w.longStall(20_000));
        w.loaded();
        assertTrue(w.longStall(20_001));
    }

    @Test public void afterAQualityDropTheNextIsQuicker() {
        StallWatch w = new StallWatch();
        w.qualityDropped();
        w.reset();                       // the new stream after the drop
        w.stall(0);
        w.firstFrame(1_000);
        assertFalse(w.longStall(5_999));
        assertTrue(w.longStall(6_000));  // 5 s from the first frame
    }

    @Test public void quickerSurvivesANewStream() {
        StallWatch w = new StallWatch();
        w.firstFrame(0);
        w.stall(0);
        assertTrue(w.longStall(8_000));
        w.reset();                       // e.g. a seek
        w.firstFrame(20_000);
        w.stall(30_000);
        assertTrue(w.longStall(35_000));
    }

    @Test public void beforeFirstFrameStays15sEvenWhenQuicker() {
        StallWatch w = new StallWatch();
        w.qualityDropped();
        w.reset();
        w.stall(0);
        w.loaded();
        assertFalse(w.longStall(14_999));
        assertTrue(w.longStall(15_000));
    }

    @Test public void throughputLine() {
        assertEquals("1.37 Mb/s", Throughput.mbps(1_758_364, 10_300));
        assertEquals("? Mb/s", Throughput.mbps(1_000, 0));
    }
}
