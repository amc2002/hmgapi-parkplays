package dev.amc2002.parkplay.plex;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A movie or TV library on the server, from GET <server>/library/sections. */
public final class Section {
    public final String key;
    public final String title;
    public final String type; // "movie" or "show"

    Section(String key, String title, String type) {
        this.key = key;
        this.title = title;
        this.type = type;
    }

    public static List<Section> parse(JSONObject mediaContainer) throws JSONException {
        List<Section> out = new ArrayList<>();
        JSONArray d = mediaContainer.optJSONArray("Directory");
        for (int i = 0; d != null && i < d.length(); i++) {
            JSONObject o = d.getJSONObject(i);
            String type = o.optString("type", "");
            if (!"movie".equals(type) && !"show".equals(type)) continue;
            out.add(new Section(o.optString("key", ""), o.optString("title", ""), type));
        }
        return out;
    }
}
