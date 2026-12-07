package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import dev.amc2002.parkplay.plex.Timeline;
import org.junit.Test;

public class CarRun4FixesTest {
    // Car run 4: after offset=1160743 the first frame was at stream position 1160000: Plex's playlist is absolute.
    @Test public void positionIsMedia3sAbsolutePosition() {
        assertEquals(1_176_000, Position.of(1_160_743, 1_176_000));
    }

    @Test public void positionJustBeforeTheOffsetIsStillAbsolute() {
        // the server starts at a keyframe up to a few seconds before the requested offset
        assertEquals(2_140_000, Position.of(2_143_810, 2_140_000));
    }

    @Test public void aZeroBasedStreamStillWorks() {
        // if a server ever sends a zero-based playlist, add the offset (positions far below the offset)
        assertEquals(1_160_743 + 16_000, Position.of(1_160_743, 16_000));
    }

    @Test public void fromTheStart() {
        assertEquals(5_000, Position.of(0, 5_000));
    }

    // Car run 4: a 400 answer to a timeline report is HTML, not JSON; it must not be parsed or treated as "ended".
    @Test public void htmlErrorAnswerIsNotATermination() {
        assertFalse(Timeline.terminated(400, "<html><head><title>Bad Request</title></head></html>"));
    }

    @Test public void terminationNeedsASuccessfulJsonAnswer() {
        assertTrue(Timeline.terminated(200, "{\"MediaContainer\":{\"terminationCode\":2}}"));
        assertFalse(Timeline.terminated(200, "{\"MediaContainer\":{\"size\":0}}"));
        assertFalse(Timeline.terminated(200, ""));
    }

    // Radio on Back (car run 4): hold audio focus while any of the app's screens is in the foreground.
    @Test public void foregroundCounterReportsWhenTheAppIsLeft() {
        final StringBuilder events = new StringBuilder();
        ForegroundCounter c = new ForegroundCounter(new ForegroundCounter.Listener() {
            @Override public void entered() { events.append("in "); }
            @Override public void left() { events.append("out "); }
        });
        c.started();      // Home
        c.started();      // Player opens (Home stops after)
        c.stopped();      // Home stopped
        c.stopped();      // Player stopped ... and Home starts again:
        c.started();
        c.stopped();      // leaving the app
        assertEquals("in out in out ", events.toString());
    }
}
