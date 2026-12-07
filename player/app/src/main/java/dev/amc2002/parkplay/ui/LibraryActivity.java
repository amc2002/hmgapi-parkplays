package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.plex.Item;
import dev.amc2002.parkplay.plex.Page;
import dev.amc2002.parkplay.plex.PlexHeaders;
import dev.amc2002.parkplay.plex.Resume;
import org.json.JSONObject;

/** One library: a poster grid in pages of 60 with Load more. Movies play; shows open ShowActivity. */
public class LibraryActivity extends Activity {
    private Settings s;
    private Posters posters;
    private PosterGrid grid;
    private TextView status;
    private Button more;
    private String sectionKey, sectionTitle;
    private int nextStart;
    private boolean loading;
    private volatile boolean alive = true;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Settings(this);
        sectionKey = getIntent().getStringExtra("sectionKey");
        sectionTitle = getIntent().getStringExtra("sectionTitle");
        App.log.line("ui", "LibraryActivity " + sectionTitle + " (" + getIntent().getStringExtra("sectionType") + ")");
        if (s.serverBase() == null || sectionKey == null) { finish(); return; }
        Http.init(this);
        try {
            Http.installDefault(s.tlsMode(), this);
        } catch (Exception e) {
            App.log.line("library", "TLS setup: " + Errors.describe(e));
        }
        posters = new Posters(this, s, "library");
        buildUi();
        loadPage(0);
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
        TextView t = Style.text(this, "  " + sectionTitle, 26, Style.TEXT);
        bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        status = Style.text(this, "Loading...", 22, Style.DIM);
        bar.addView(status);
        root.addView(bar);
        grid = new PosterGrid(this, posters, this::open);
        root.addView(grid, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        more = Style.button(this, "Load more");
        more.setOnClickListener(v -> { if (nextStart >= 0) loadPage(nextStart); });
        setContentView(root);
    }

    private void loadPage(final int start) {
        if (loading) return;
        loading = true;
        status.setText("Loading...");
        more.setEnabled(false);
        new Thread(() -> {
            try {
                Http.Response r = Http.request("GET",
                    s.serverBase() + "/library/sections/" + sectionKey + "/all?" + Page.query(start),
                    PlexHeaders.build(s.clientId(), s.serverToken()), s.tlsMode());
                if (r.code == 401) { runOnUiThread(this::finish); return; } // Home sends the user to sign-in
                if (r.code / 100 != 2) throw new java.io.IOException(sectionTitle + ": HTTP " + r.code);
                final Page p = Page.parse(new JSONObject(r.body).getJSONObject("MediaContainer"), start);
                App.log.line("library", sectionTitle + " " + start + "+" + p.items.size() + " of " + p.totalSize);
                runOnUiThread(() -> show(p));
            } catch (Exception e) {
                App.log.line("library", "FAIL " + Errors.describe(e));
                final String reason = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
                runOnUiThread(() -> failed(start, reason));
            }
        }).start();
    }

    private void show(Page p) {
        loading = false;
        if (!alive) return;
        grid.add(p.items);
        nextStart = p.nextStart();
        status.setText(p.totalSize == 0 ? "This library is empty." : p.totalSize + " items");
        more.setText("Load more");
        more.setEnabled(true);
        grid.setFooter(nextStart >= 0 ? more : null);
    }

    private void failed(final int start, String reason) {
        loading = false;
        if (!alive) return;
        if (start == 0) {
            setContentView(new NoInternetView(this, reason, () -> { buildUi(); loadPage(0); }));
            return;
        }
        // a later page: keep what is shown and let Load more try again
        status.setText("");
        more.setText("Load more (failed, tap to retry)");
        more.setEnabled(true);
    }

    private void open(Item it) {
        if ("show".equals(it.type)) {
            App.log.line("library", "show " + it.title);
            startActivity(new Intent().setClassName(this, "dev.amc2002.parkplay.ui.ShowActivity")
                .putExtra("ratingKey", it.ratingKey).putExtra("title", it.title));
            return;
        }
        App.log.line("library", "play " + it.displayTitle());
        startActivity(new Intent().setClassName(this, "dev.amc2002.parkplay.ui.PlayerActivity")
            .putExtra("ratingKey", it.ratingKey)
            .putExtra("title", it.displayTitle())
            .putExtra("startMs", Resume.startMs(it.viewOffsetMs, it.durationMs))
            .putExtra("durationMs", it.durationMs));
    }

    @Override protected void onStop() { if (posters != null) posters.clearCache(); super.onStop(); }

    @Override protected void onDestroy() {
        alive = false;
        if (posters != null) posters.shutdown();
        super.onDestroy();
    }
}
