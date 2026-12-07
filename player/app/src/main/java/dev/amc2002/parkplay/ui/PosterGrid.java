package dev.amc2002.parkplay.ui;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.amc2002.parkplay.plex.Item;
import java.util.List;

/** A 6-column grid of posters (240x360) with the title under each and a progress bar when partly watched. */
final class PosterGrid extends ScrollView {
    interface Listener { void open(Item it); }

    static final int COLUMNS = 6;

    private final LinearLayout rows;
    private final Posters posters;
    private final Listener listener;
    private LinearLayout current;
    private int inRow = COLUMNS;
    private View footer;

    PosterGrid(Context c, Posters posters, Listener listener) {
        super(c);
        this.posters = posters;
        this.listener = listener;
        rows = new LinearLayout(c);
        rows.setOrientation(LinearLayout.VERTICAL);
        addView(rows);
    }

    /** Appends items after those already shown (Load more). */
    void add(List<Item> items) {
        if (footer != null) rows.removeView(footer);
        for (Item it : items) {
            if (inRow == COLUMNS) {
                current = new LinearLayout(getContext());
                current.setOrientation(LinearLayout.HORIZONTAL);
                rows.addView(current);
                inRow = 0;
            }
            current.addView(tile(it));
            inRow++;
        }
        if (footer != null) rows.addView(footer);
    }

    /** A view kept under the last row (the Load more button), or null to remove it. */
    void setFooter(View v) {
        if (footer != null) rows.removeView(footer);
        footer = v;
        if (v != null) rows.addView(v);
    }

    private View tile(final Item it) {
        Context c = getContext();
        LinearLayout t = new LinearLayout(c);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(0, 8, 24, 16);
        ImageView img = new ImageView(c);
        img.setBackgroundColor(0xFF202020);
        t.addView(img, new LinearLayout.LayoutParams(HomeActivity.POSTER_W, HomeActivity.POSTER_H));
        if (it.viewOffsetMs > 0 && it.durationMs > 0) {
            ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(1000);
            pb.setProgress((int) (1000 * Math.min(it.viewOffsetMs, it.durationMs) / it.durationMs));
            t.addView(pb, new LinearLayout.LayoutParams(HomeActivity.POSTER_W, 12));
        }
        TextView title = Style.text(c, it.title, 18, Style.TEXT);
        title.setMaxLines(2);
        t.addView(title, new LinearLayout.LayoutParams(HomeActivity.POSTER_W, LinearLayout.LayoutParams.WRAP_CONTENT));
        t.setOnClickListener(v -> listener.open(it));
        posters.load(it.thumb, img);
        return t;
    }
}
