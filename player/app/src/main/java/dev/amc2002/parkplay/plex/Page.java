package dev.amc2002.parkplay.plex;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One page of a library or of a show's children (GET .../all?X-Plex-Container-Start=&X-Plex-Container-Size=). */
public final class Page {
    public static final int SIZE = 60;

    public final List<Item> items;
    public final int start;
    public final int totalSize;

    private Page(List<Item> items, int start, int totalSize) {
        this.items = items;
        this.start = start;
        this.totalSize = totalSize;
    }

    public static Page parse(JSONObject mediaContainer, int start) throws JSONException {
        List<Item> items = new ArrayList<>();
        JSONArray md = mediaContainer.optJSONArray("Metadata");
        for (int i = 0; md != null && i < md.length(); i++) items.add(new Item(md.getJSONObject(i)));
        int total = mediaContainer.optInt("totalSize", start + items.size());
        return new Page(items, start, total);
    }

    /** Where the next page starts, or -1 when this was the last one. */
    public int nextStart() {
        int next = start + items.size();
        return items.isEmpty() || next >= totalSize ? -1 : next;
    }

    public static String query(int start) {
        return "X-Plex-Container-Start=" + start + "&X-Plex-Container-Size=" + SIZE;
    }
}
