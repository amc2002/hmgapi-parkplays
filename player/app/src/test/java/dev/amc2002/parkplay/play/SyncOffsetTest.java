package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Car run 8: audio slightly ahead of the picture on the head unit. Car run 9: perfect at 0 that day. 0.10.4: the
 * button goes both ways (the tester: "come back to -300 ... so we can do the negative as well").
 */
public class SyncOffsetTest {
    /** 0.12.0: negative first (runs 10-12 settled at -50 to -150; -150 took 10 taps, now 3). */
    @Test public void stepsDownTo300ThenWrapsToPlus300AndBackToZero() {
        assertEquals(-50, SyncOffset.next(0));
        assertEquals(-150, SyncOffset.next(SyncOffset.next(SyncOffset.next(0))));
        assertEquals(-300, SyncOffset.next(-250));
        assertEquals(300, SyncOffset.next(-300));
        assertEquals(250, SyncOffset.next(300));
        assertEquals(0, SyncOffset.next(50));
    }

    @Test public void oddOrOutOfRangeValuesSnapToTheSteps() {
        assertEquals(-50, SyncOffset.next(10));    // 10 -> 0 -> next -50
        assertEquals(-300, SyncOffset.clamp(-999));
        assertEquals(300, SyncOffset.clamp(999));
        assertEquals(100, SyncOffset.clamp(120));
        assertEquals(-100, SyncOffset.clamp(-120)); // toward 0
        assertEquals(0, SyncOffset.clamp(-40));
    }

    @Test public void positiveShowsThePictureEarlierNegativeLater() {
        assertEquals(1_100_000L, SyncOffset.shiftUs(1_000_000L, 100));
        assertEquals(700_000L, SyncOffset.shiftUs(1_000_000L, -300));
    }

    @Test public void theShiftedClockNeverGoesBelowZero() {
        assertEquals(0L, SyncOffset.shiftUs(100_000L, -300));
        assertEquals(Long.MIN_VALUE, SyncOffset.shiftUs(Long.MIN_VALUE, -300)); // CURRENT_POSITION_NOT_SET passes through
        assertEquals(Long.MIN_VALUE, SyncOffset.shiftUs(Long.MIN_VALUE, 100));
    }

    @Test public void labelShowsTheSign() {
        assertEquals("Sync 0 ms", SyncOffset.label(0));
        assertEquals("Sync +150 ms", SyncOffset.label(150));
        assertEquals("Sync -250 ms", SyncOffset.label(-250));
    }
}
