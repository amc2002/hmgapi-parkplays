package dev.amc2002.parkplay.plex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;
import org.json.JSONObject;
import org.junit.Test;

public class HubsTest {
    // Episode 5 appears in both hubs (on deck first with viewOffset 0, then in-progress at 120 s); movie 7 once.
    private static final String HUBS = "{\"MediaContainer\":{\"Hub\":["
        + "{\"hubIdentifier\":\"home.ondeck\",\"Metadata\":["
        + "  {\"ratingKey\":\"5\",\"type\":\"episode\",\"title\":\"Off-Hour\",\"grandparentTitle\":\"Star Trek: Strange New Worlds\","
        + "   \"parentIndex\":3,\"index\":10,\"thumb\":\"/library/metadata/5/thumb/2\",\"grandparentThumb\":\"/library/metadata/9/thumb/1\","
        + "   \"duration\":3000000},"
        + "  {\"ratingKey\":\"7\",\"type\":\"movie\",\"title\":\"A Movie\",\"thumb\":\"/library/metadata/7/thumb/3\",\"duration\":7000000}]},"
        + "{\"hubIdentifier\":\"home.continue\",\"Metadata\":["
        + "  {\"ratingKey\":\"5\",\"type\":\"episode\",\"title\":\"Off-Hour\",\"grandparentTitle\":\"Star Trek: Strange New Worlds\","
        + "   \"parentIndex\":3,\"index\":10,\"thumb\":\"/library/metadata/5/thumb/2\",\"grandparentThumb\":\"/library/metadata/9/thumb/1\","
        + "   \"viewOffset\":120000,\"duration\":3000000}]}"
        + "]}}";

    private static List<Item> items() throws Exception {
        return Hubs.continueWatching(new JSONObject(HUBS).getJSONObject("MediaContainer"));
    }

    @Test public void deduplicatesKeepingTheInProgressCopyInFirstSeenOrder() throws Exception {
        List<Item> l = items();
        assertEquals(2, l.size());
        assertEquals("5", l.get(0).ratingKey);
        assertEquals(120000, l.get(0).viewOffsetMs);
        assertEquals("7", l.get(1).ratingKey);
    }

    @Test public void episodeFields() throws Exception {
        Item e = items().get(0);
        assertEquals("episode", e.type);
        assertEquals("Star Trek: Strange New Worlds", e.showTitle);
        assertEquals(3, e.season);
        assertEquals(10, e.episode);
        assertEquals(3000000, e.durationMs);
        assertEquals("/library/metadata/9/thumb/1", e.thumb); // the show's poster for episodes
        assertEquals("Star Trek: Strange New Worlds S3E10 - Off-Hour", e.displayTitle());
    }

    @Test public void movieFields() throws Exception {
        Item m = items().get(1);
        assertNull(m.showTitle);
        assertEquals(-1, m.season);
        assertEquals(0, m.viewOffsetMs);
        assertEquals("/library/metadata/7/thumb/3", m.thumb);
        assertEquals("A Movie", m.displayTitle());
    }

    @Test public void noHubsGivesEmptyList() throws Exception {
        assertEquals(0, Hubs.continueWatching(new JSONObject("{\"size\":0}")).size());
    }
}
