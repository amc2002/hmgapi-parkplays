package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import dev.amc2002.parkplay.plex.Preset;
import org.junit.Test;

public class StepDownTest {
    @Test public void orderPrefersLowerResolutionAtHealthyBitrate() {
        assertEquals(Preset.P480_HIGH, StepDown.next(Preset.P720_HIGH));
        assertEquals(Preset.P480_HIGH, StepDown.next(Preset.P720_STD));
        assertEquals(Preset.P480_STD, StepDown.next(Preset.P480_HIGH));
    }

    // Review Focus 4: at the lowest preset there is nothing to step to.
    @Test public void lowestPresetHasNoNextStep() {
        assertNull(StepDown.next(Preset.P480_STD));
    }

    // Review Focus 3: buffering before the first frame (after a seek or quality change) is not counted.
    @Test public void stallBeforeFirstFrameNotCounted() {
        StallWatch w = new StallWatch();
        assertFalse(w.stall(0));
        assertFalse(w.stall(1_000));
        w.firstFrame(0);
        assertFalse(w.stall(10_000));
        assertFalse(w.stall(20_000));
        assertTrue(w.stall(30_000));
    }

    @Test public void thirdStallWithin120sTriggersThenResets() {
        StallWatch w = new StallWatch();
        w.firstFrame(0);
        assertFalse(w.stall(10_000));
        assertFalse(w.stall(20_000));
        assertTrue(w.stall(30_000));
        assertFalse(w.stall(31_000));
        assertFalse(w.stall(32_000));
        assertTrue(w.stall(33_000));
    }

    @Test public void firstStallAgesOutAfter120s() {
        StallWatch slow = new StallWatch();
        slow.firstFrame(0);
        assertFalse(slow.stall(0));
        assertFalse(slow.stall(100_000));
        assertFalse(slow.stall(130_000));
        // window now starts at 100 000: 100k, 130k, 150k are within 120 s
        assertTrue(slow.stall(150_000));
    }

    @Test public void resetForgetsFirstFrameAndStalls() {
        StallWatch w = new StallWatch();
        w.firstFrame(0);
        w.stall(1_000);
        w.stall(2_000);
        w.reset();
        assertFalse(w.stall(3_000)); // no first frame yet on the new stream
        w.firstFrame(0);
        assertFalse(w.stall(4_000));
        assertFalse(w.stall(5_000));
        assertTrue(w.stall(6_000));
    }
}
