package dev.amc2002.parkplay.plex;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Continue Watching from GET <server>/hubs?identifier=home.continue,home.ondeck&count=20 (MediaContainer). */
public final class Hubs {
    private Hubs() {}

    public static List<Item> continueWatching(JSONObject mediaContainer) throws JSONException {
        Map<String, Item> byKey = new LinkedHashMap<>();
        JSONArray hubs = mediaContainer.optJSONArray("Hub");
        for (int h = 0; hubs != null && h < hubs.length(); h++) {
            JSONArray md = hubs.getJSONObject(h).optJSONArray("Metadata");
            for (int i = 0; md != null && i < md.length(); i++) {
                Item it = new Item(md.getJSONObject(i));
                if (it.ratingKey.isEmpty()) continue;
                Item seen = byKey.get(it.ratingKey);
                if (seen == null || it.viewOffsetMs > seen.viewOffsetMs) byKey.put(it.ratingKey, it); // keeps first-seen order
            }
        }
        return new ArrayList<>(byKey.values());
    }
}
