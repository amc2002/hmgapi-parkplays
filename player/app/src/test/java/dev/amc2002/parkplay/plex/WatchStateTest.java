package dev.amc2002.parkplay.plex;

import static org.junit.Assert.assertEquals;

import org.json.JSONObject;
import org.junit.Test;

/** Watched / in progress / unwatched, as Plezy decides it (viewCount > 0; 0 < viewOffset < duration). */
public class WatchStateTest {
    private static Item ep(Integer viewCount, long offset, long duration) throws Exception {
        JSONObject o = new JSONObject().put("ratingKey", "1").put("type", "episode").put("title", "T")
            .put("parentIndex", 1).put("index", 1).put("duration", duration);
        if (viewCount != null) o.put("viewCount", viewCount);
        if (offset > 0) o.put("viewOffset", offset);
        return new Item(o);
    }

    @Test public void noViewCountIsUnwatched() throws Exception {
        assertEquals(Item.Watch.UNWATCHED, ep(null, 0, 1_000_000).watch());
    }

    @Test public void viewCountMeansWatched() throws Exception {
        assertEquals(Item.Watch.WATCHED, ep(1, 0, 1_000_000).watch());
        assertEquals(Item.Watch.WATCHED, ep(3, 0, 1_000_000).watch());
    }

    @Test public void partOffsetIsInProgress() throws Exception {
        assertEquals(Item.Watch.IN_PROGRESS, ep(null, 300_000, 1_000_000).watch());
    }

    @Test public void rewatchInProgressShowsProgress() throws Exception {
        assertEquals(Item.Watch.IN_PROGRESS, ep(1, 300_000, 1_000_000).watch());
    }

    @Test public void offsetWithoutDurationIsNotProgress() throws Exception {
        assertEquals(Item.Watch.UNWATCHED, ep(null, 300_000, 0).watch());
    }
}
