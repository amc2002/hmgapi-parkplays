package dev.amc2002.parkplay.plex;

import java.util.ArrayList;
import java.util.List;

/** Season choice on the show screen. */
public final class Seasons {
    private Seasons() {}

    /** The seasons among a show's children, in server order. */
    public static List<Item> only(List<Item> children) {
        List<Item> out = new ArrayList<>();
        for (Item it : children) if ("season".equals(it.type)) out.add(it);
        return out;
    }

    /** Index of the first season with unwatched episodes, else 0; -1 when there are none. */
    public static int initial(List<Item> seasons) {
        if (seasons.isEmpty()) return -1;
        for (int i = 0; i < seasons.size(); i++) {
            Item s = seasons.get(i);
            if (s.viewedLeafCount < s.leafCount) return i;
        }
        return 0;
    }
}
