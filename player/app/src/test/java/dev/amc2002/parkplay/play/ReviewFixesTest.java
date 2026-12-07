package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReviewFixesTest {
    // Final review Important 1: a retry scheduled before the server ended the stream must not restart it.
    @Test public void stopMakesAPendingRetryStale() {
        StreamGen g = new StreamGen();
        int retryFor = g.next();          // stream 1 starts; an IO error schedules a retry for it
        g.stop();                         // the server ends the stream
        assertFalse(g.isCurrent(retryFor)); // the retry must not start a new stream
    }

    @Test public void aNewerStreamMakesOlderRetriesStale() {
        StreamGen g = new StreamGen();
        int first = g.next();
        int second = g.next();            // a seek or quality change started a newer stream
        assertFalse(g.isCurrent(first));
        assertTrue(g.isCurrent(second));
    }

    @Test public void startingAgainAfterAStopIsCurrent() {
        StreamGen g = new StreamGen();
        g.next();
        g.stop();
        int again = g.next();             // he presses play again after a "lost connection" message
        assertTrue(g.isCurrent(again));
    }

    // Final review Important 2: only re-place the picture when the box actually changes.
    @Test public void sameBoxNeedsNoNewLayout() {
        assertTrue(Fit.same(new int[] {97, 0, 1726, 720}, 97, 0, 1726, 720));
        assertFalse(Fit.same(new int[] {97, 0, 1726, 720}, 0, 0, 1920, 720));
    }
}
