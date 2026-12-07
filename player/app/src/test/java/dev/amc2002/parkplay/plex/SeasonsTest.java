package dev.amc2002.parkplay.plex;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;

public class SeasonsTest {
    private static Item season(int index, int leaf, int viewed) throws Exception {
        return new Item(new JSONObject().put("ratingKey", "s" + index).put("type", "season").put("title", "Season " + index)
            .put("index", index).put("leafCount", leaf).put("viewedLeafCount", viewed));
    }

    @Test public void opensOnFirstSeasonWithUnwatchedEpisodes() throws Exception {
        List<Item> s = Arrays.asList(season(1, 10, 10), season(2, 8, 3), season(3, 8, 0));
        assertEquals(1, Seasons.initial(s));
    }

    @Test public void allWatchedOpensOnFirst() throws Exception {
        assertEquals(0, Seasons.initial(Arrays.asList(season(1, 6, 6), season(2, 6, 6))));
    }

    // Review Focus 2: a single season is still listed and chosen
    @Test public void singleSeasonIsChosen() throws Exception {
        assertEquals(0, Seasons.initial(Arrays.asList(season(1, 6, 2))));
    }

    @Test public void noSeasonsGivesMinusOne() {
        assertEquals(-1, Seasons.initial(new ArrayList<Item>()));
    }

    @Test public void onlySeasonsAreKept() throws Exception {
        Item extra = new Item(new JSONObject().put("ratingKey", "x").put("type", "episode").put("title", "Special"));
        List<Item> kept = Seasons.only(Arrays.asList(season(1, 3, 0), extra, season(2, 3, 0)));
        assertEquals(2, kept.size());
        assertEquals("Season 2", kept.get(1).title);
    }
}
