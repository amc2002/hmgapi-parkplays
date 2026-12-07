package dev.amc2002.parkplay.plex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;

public class ResumeTimelineImagesTest {
    @Test public void resumeFromTheSavedPosition() {
        assertEquals(600_000, Resume.startMs(600_000, 3_000_000));
    }

    @Test public void notStartedStartsAtZero() {
        assertEquals(0, Resume.startMs(0, 3_000_000));
    }

    @Test public void withinTheLastMinuteStartsOver() {
        assertEquals(0, Resume.startMs(2_950_000, 3_000_000));
    }

    @Test public void unknownDurationStartsAtZero() {
        assertEquals(0, Resume.startMs(600_000, 0));
    }

    @Test public void timelineParams() {
        Map<String, String> p = Timeline.params("123", "playing", 61_000, 3_000_000);
        assertEquals("123", p.get("ratingKey"));
        assertEquals("/library/metadata/123", p.get("key"));
        assertEquals("61000", p.get("time"));
        assertEquals("playing", p.get("state"));
        assertEquals("3000000", p.get("duration"));
    }

    @Test public void timelineTerminated() throws Exception {
        assertTrue(Timeline.terminated(new JSONObject("{\"MediaContainer\":{\"terminationCode\":2,\"terminationText\":\"x\"}}")));
        assertFalse(Timeline.terminated(new JSONObject("{\"MediaContainer\":{\"size\":0}}")));
        assertFalse(Timeline.terminated(new JSONObject("{}")));
    }

    @Test public void posterUrl() {
        assertEquals("https://s:32400/photo/:/transcode?width=240&height=360&minSize=1&upscale=0"
                + "&url=%2Flibrary%2Fmetadata%2F9%2Fthumb%2F1&X-Plex-Token=t",
            Images.poster("https://s:32400", "/library/metadata/9/thumb/1", 240, 360, "t"));
    }
}
