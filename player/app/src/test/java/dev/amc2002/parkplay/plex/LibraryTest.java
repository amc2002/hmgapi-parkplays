package dev.amc2002.parkplay.plex;

import static org.junit.Assert.assertEquals;

import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class LibraryTest {
    /** A MediaContainer with n movies and the given totalSize. */
    private static JSONObject mcWith(int n, int total) throws Exception {
        JSONArray md = new JSONArray();
        for (int i = 0; i < n; i++) {
            md.put(new JSONObject().put("ratingKey", String.valueOf(100 + i)).put("type", "movie").put("title", "M" + i));
        }
        return new JSONObject().put("Metadata", md).put("totalSize", total).put("size", n);
    }

    private static Item episode(String title, int season, int index) throws Exception {
        return new Item(new JSONObject().put("ratingKey", "9").put("type", "episode").put("title", title)
            .put("grandparentTitle", "Fear the Walking Dead").put("parentIndex", season).put("index", index));
    }

    private static Item season(String title, int leaf, int viewed) throws Exception {
        return new Item(new JSONObject().put("ratingKey", "8").put("type", "season").put("title", title)
            .put("index", 2).put("leafCount", leaf).put("viewedLeafCount", viewed));
    }

    @Test public void sectionsKeepMoviesAndShowsInOrder() throws Exception {
        List<Section> s = Section.parse(new JSONObject("{\"Directory\":["
            + "{\"key\":\"1\",\"title\":\"Movies\",\"type\":\"movie\"},"
            + "{\"key\":\"2\",\"title\":\"TV Shows\",\"type\":\"show\"},"
            + "{\"key\":\"3\",\"title\":\"Music\",\"type\":\"artist\"}]}"));
        assertEquals(2, s.size());
        assertEquals("1", s.get(0).key);
        assertEquals("Movies", s.get(0).title);
        assertEquals("TV Shows", s.get(1).title);
        assertEquals("show", s.get(1).type);
    }

    @Test public void noSectionsGivesEmptyList() throws Exception {
        assertEquals(0, Section.parse(new JSONObject("{\"size\":0}")).size());
    }

    @Test public void pagingContinuesUntilTotalSize() throws Exception {
        Page p = Page.parse(mcWith(60, 130), 60);
        assertEquals(60, p.items.size());
        assertEquals(60, p.start);
        assertEquals(130, p.totalSize);
        assertEquals(120, p.nextStart());
    }

    @Test public void lastPageHasNoNext() throws Exception {
        assertEquals(-1, Page.parse(mcWith(10, 130), 120).nextStart());
        assertEquals(-1, Page.parse(mcWith(0, 0), 0).nextStart());
    }

    @Test public void missingTotalSizeMeansThisIsAll() throws Exception {
        JSONObject mc = mcWith(5, 0);
        mc.remove("totalSize");
        assertEquals(-1, Page.parse(mc, 0).nextStart());
    }

    @Test public void pageQuery() {
        assertEquals("X-Plex-Container-Start=60&X-Plex-Container-Size=60", Page.query(60));
    }

    @Test public void episodeLabel() throws Exception {
        assertEquals("S2E1 - Monster", episode("Monster", 2, 1).episodeLabel());
    }

    @Test public void seasonCounts() throws Exception {
        Item s2 = season("Season 2", 6, 2);
        assertEquals("Season 2", s2.title);
        assertEquals(6, s2.leafCount);
        assertEquals(2, s2.viewedLeafCount);
        assertEquals("Season 2", s2.episodeLabel()); // not an episode: plain title
    }
}
