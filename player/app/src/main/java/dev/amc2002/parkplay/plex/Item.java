package dev.amc2002.parkplay.plex;

import org.json.JSONObject;

/** A movie or episode as the home screen and player need it. */
public final class Item {
    /** Watched state of a movie or episode (Plezy's rule: viewCount > 0; 0 < viewOffset < duration). */
    public enum Watch { UNWATCHED, IN_PROGRESS, WATCHED }

    public final String ratingKey;
    public final String type;      // "movie", "episode", "show" or "season"
    public final String title;
    public final String showTitle; // episodes only, else null
    public final String thumb;     // the show's poster for episodes
    public final long viewOffsetMs;
    public final long durationMs;
    public final int season;       // -1 when not an episode
    public final int episode;      // -1 when not an episode
    public final int leafCount;       // shows and seasons: episodes
    public final int viewedLeafCount; // shows and seasons: watched episodes
    public final int viewCount;       // movies and episodes: times watched (0 when absent)

    Item(JSONObject o) {
        ratingKey = o.optString("ratingKey", "");
        type = o.optString("type", "");
        title = o.optString("title", "");
        showTitle = o.has("grandparentTitle") ? o.optString("grandparentTitle") : null;
        String gt = o.optString("grandparentThumb", "");
        thumb = "episode".equals(type) && !gt.isEmpty() ? gt : o.optString("thumb", "");
        viewOffsetMs = o.optLong("viewOffset", 0);
        durationMs = o.optLong("duration", 0);
        season = o.optInt("parentIndex", -1);
        episode = o.optInt("index", -1);
        leafCount = o.optInt("leafCount", 0);
        viewedLeafCount = o.optInt("viewedLeafCount", 0);
        viewCount = o.optInt("viewCount", 0);
    }

    /** In progress wins over watched, so a rewatch shows its progress. */
    public Watch watch() {
        if (viewOffsetMs > 0 && viewOffsetMs < durationMs) return Watch.IN_PROGRESS;
        return viewCount > 0 ? Watch.WATCHED : Watch.UNWATCHED;
    }

    /** "S2E1 - Monster" for episodes (lists inside a show), else the title. */
    public String episodeLabel() {
        if (!"episode".equals(type)) return title;
        return "S" + season + "E" + episode + " - " + title;
    }

    public String displayTitle() {
        if (showTitle == null) return title;
        return showTitle + " S" + season + "E" + episode + " - " + title;
    }
}
