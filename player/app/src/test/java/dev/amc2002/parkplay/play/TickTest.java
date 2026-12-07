package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The player's once-a-second tick. Car run 12 (0.11.1): a long stall stepped quality down, stepDown released the
 * player, and the same tick then asked the released player isPlaying(): NullPointerException, app restart, twice.
 */
public class TickTest {

    /** A player host whose step-down releases the player, as PlayerActivity's does (startStream -> releasePlayer). */
    static final class Host implements Tick.Host {
        boolean hasPlayer = true, playing = true, longStall, reportDue = true;
        int overlays, stepDowns, reports;
        @Override public boolean hasPlayer() { return hasPlayer; }
        @Override public boolean isPlaying() {
            if (!hasPlayer) throw new NullPointerException("player released");
            return playing;
        }
        @Override public void updateOverlay() { overlays++; }
        @Override public boolean longStall(long elapsedMs) { return longStall; }
        @Override public void stepDown() { stepDowns++; hasPlayer = false; }
        @Override public boolean reportDue(long wallMs) { return reportDue; }
        @Override public void report() { reports++; }
    }

    @Test public void stepDownThatReleasesThePlayerDoesNotCrashTheTick() {
        Host h = new Host();
        h.longStall = true;
        Tick.run(h, 1_000, 2_000);
        assertEquals(1, h.stepDowns);
        assertEquals(0, h.reports); // no "playing" report for a player that is gone
    }

    @Test public void normalTickReportsWhenDue() {
        Host h = new Host();
        Tick.run(h, 1_000, 2_000);
        assertEquals(1, h.overlays);
        assertEquals(1, h.reports);
        assertEquals(0, h.stepDowns);
    }

    @Test public void noPlayerNoWork() {
        Host h = new Host();
        h.hasPlayer = false;
        Tick.run(h, 1_000, 2_000);
        assertEquals(0, h.overlays);
        assertEquals(0, h.reports);
    }

    @Test public void pausedDoesNotReport() {
        Host h = new Host();
        h.playing = false;
        Tick.run(h, 1_000, 2_000);
        assertEquals(0, h.reports);
        assertTrue(h.overlays == 1);
        assertFalse(h.stepDowns > 0);
    }
}
