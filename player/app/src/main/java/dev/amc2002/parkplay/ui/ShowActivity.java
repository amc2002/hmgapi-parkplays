package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.plex.Item;
import dev.amc2002.parkplay.plex.Page;
import dev.amc2002.parkplay.plex.PlexHeaders;
import dev.amc2002.parkplay.plex.Resume;
import dev.amc2002.parkplay.plex.Seasons;
import java.util.List;
import org.json.JSONObject;

/** One show: seasons as buttons along the top, the chosen season's episodes below. Tap an episode to play. */
public class ShowActivity extends Activity {
    private interface Loaded { void done(List<Item> children); }

    private Settings s;
    private String ratingKey, showTitle;
    private LinearLayout seasonRow, episodes;
    private TextView status;
    private List<Item> seasons;
    private int chosen = -1;
    private int request; // only the latest season request may fill the list
    private volatile boolean alive = true;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Settings(this);
        ratingKey = getIntent().getStringExtra("ratingKey");
        showTitle = getIntent().getStringExtra("title");
        App.log.line("ui", "ShowActivity " + showTitle);
        if (s.serverBase() == null || ratingKey == null) { finish(); return; }
        Http.init(this);
        try {
            Http.installDefault(s.tlsMode(), this);
        } catch (Exception e) {
            App.log.line("show", "TLS setup: " + Errors.describe(e));
        }
        start();
    }

    private void start() {
        buildUi();
        children(ratingKey, kids -> {
            seasons = Seasons.only(kids);
            App.log.line("show", showTitle + ": " + seasons.size() + " seasons");
            seasonButtons();
            int first = Seasons.initial(seasons);
            if (first < 0) status.setText("No seasons on the server.");
            else choose(first);
        });
    }

    private void seasonButtons() {
        seasonRow.removeAllViews();
        for (int i = 0; i < seasons.size(); i++) {
            final int idx = i;
            Button sb = Style.button(this, seasons.get(i).title);
            sb.setOnClickListener(v -> choose(idx));
            seasonRow.addView(sb);
        }
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Style.BG);
        root.setPadding(32, 16, 32, 16);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Button back = Style.button(this, "Back");
        back.setOnClickListener(v -> finish());
        bar.addView(back);
        bar.addView(Style.text(this, "  " + showTitle, 26, Style.TEXT),
            new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        status = Style.text(this, "Loading...", 22, Style.DIM);
        bar.addView(status);
        root.addView(bar);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        seasonRow = new LinearLayout(this);
        seasonRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(seasonRow);
        root.addView(hs);
        ScrollView sv = new ScrollView(this);
        episodes = new LinearLayout(this);
        episodes.setOrientation(LinearLayout.VERTICAL);
        sv.addView(episodes);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private void choose(int idx) {
        chosen = idx;
        for (int i = 0; i < seasonRow.getChildCount(); i++) {
            ((Button) seasonRow.getChildAt(i)).setTextColor(i == idx ? Style.ACCENT : Style.TEXT);
        }
        episodes.removeAllViews();
        final Item season = seasons.get(idx);
        final int mine = ++request;
        children(season.ratingKey, eps -> {
            if (mine != request) return; // another season was chosen meanwhile
            status.setText(season.title + ": " + eps.size() + " episodes");
            for (Item ep : eps) episodes.addView(row(ep));
        });
    }

    private static final int DOT_PX = 18;

    /**
     * One episode: a cream dot when not finished, the label, and "Watched" / "In progress" on the right. Watched rows
     * are dimmed. The dot is a drawn shape, not a text symbol, so it does not depend on the head unit's fonts.
     */
    private LinearLayout row(final Item ep) {
        final Item.Watch w = ep.watch();
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(8, 12, 8, 12);
        r.setMinimumHeight(Style.MIN_TOUCH_PX);
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        if (w != Item.Watch.WATCHED) {
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(Style.ACCENT);
            dot.setBackgroundDrawable(d);
        }
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(DOT_PX, DOT_PX);
        dp.rightMargin = 16;
        line.addView(dot, dp);
        line.addView(Style.text(this, ep.episodeLabel(), 22, w == Item.Watch.WATCHED ? Style.DIM : Style.TEXT),
            new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (w != Item.Watch.UNWATCHED) {
            line.addView(Style.text(this, w == Item.Watch.WATCHED ? "Watched" : "In progress", 18, Style.DIM));
        }
        r.addView(line);
        if (w == Item.Watch.IN_PROGRESS) {
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(1000);
            pb.setProgress((int) (1000 * ep.viewOffsetMs / ep.durationMs));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(600, 12);
            pp.leftMargin = DOT_PX + 16;
            r.addView(pb, pp);
        }
        r.setOnClickListener(v -> play(ep));
        return r;
    }

    private void play(Item ep) {
        String title = showTitle + " " + ep.episodeLabel();
        App.log.line("show", "play " + title);
        startActivity(new Intent().setClassName(this, "dev.amc2002.parkplay.ui.PlayerActivity")
            .putExtra("ratingKey", ep.ratingKey)
            .putExtra("title", title)
            .putExtra("startMs", Resume.startMs(ep.viewOffsetMs, ep.durationMs))
            .putExtra("durationMs", ep.durationMs));
    }

    /** GET <server>/library/metadata/<key>/children off the UI thread; No internet with Retry on failure. */
    private void children(final String key, final Loaded then) {
        status.setText("Loading...");
        new Thread(() -> {
            try {
                Http.Response r = Http.request("GET", s.serverBase() + "/library/metadata/" + key + "/children",
                    PlexHeaders.build(s.clientId(), s.serverToken()), s.tlsMode());
                if (r.code == 401) { runOnUiThread(this::finish); return; } // Home sends the user to sign-in
                if (r.code / 100 != 2) throw new java.io.IOException(showTitle + ": HTTP " + r.code);
                final List<Item> kids = Page.parse(new JSONObject(r.body).getJSONObject("MediaContainer"), 0).items;
                runOnUiThread(() -> { if (alive) then.done(kids); });
            } catch (Exception e) {
                App.log.line("show", "FAIL " + Errors.describe(e));
                final String reason = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
                runOnUiThread(() -> { if (alive) setContentView(new NoInternetView(this, reason, this::retry)); });
            }
        }).start();
    }

    private void retry() {
        if (seasons == null || chosen < 0) { start(); return; }
        // seasons were already listed: rebuild them and reload the chosen one
        final int keep = chosen;
        buildUi();
        seasonButtons();
        choose(keep);
    }

    /** Back from the player: reload the season so the watched marks and progress are current. */
    @Override protected void onRestart() {
        super.onRestart();
        if (seasons != null && chosen >= 0 && chosen < seasons.size()) choose(chosen);
    }

    @Override protected void onDestroy() { alive = false; super.onDestroy(); }
}
