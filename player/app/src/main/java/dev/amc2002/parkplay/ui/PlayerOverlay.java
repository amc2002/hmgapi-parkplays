package dev.amc2002.parkplay.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Controls over the video: title, seek bar with times, and the buttons. Shown on tap, hidden after 5 s. */
public final class PlayerOverlay extends LinearLayout {
    public interface Listener {
        void playPause();
        void jump(long deltaMs);
        void seekTo(long ms);
        void nextQuality();
        void nextSync();
        void back();
    }

    private final TextView time;
    private final SeekBar seek;
    private final Button playPause;
    private final Button quality;
    private final Button sync;
    private boolean dragging;

    public PlayerOverlay(Context c, String title, final Listener l) {
        super(c);
        setOrientation(VERTICAL);
        setBackgroundColor(Color.argb(170, 0, 0, 0));
        setPadding(32, 16, 32, 16);
        addView(Style.text(c, title, 24, Style.TEXT));
        LinearLayout seekRow = new LinearLayout(c);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);
        seek = new SeekBar(c);
        seek.setMax(1000);
        seek.setMinimumHeight(Style.MIN_TOUCH_PX);
        time = Style.text(c, "", 20, Style.TEXT);
        seekRow.addView(seek, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        seekRow.addView(time);
        addView(seekRow);
        LinearLayout buttons = new LinearLayout(c);
        playPause = Style.button(c, "Pause");
        Button back10 = Style.button(c, "-10 s");
        Button fwd30 = Style.button(c, "+30 s");
        quality = Style.button(c, "");
        sync = Style.button(c, "");
        Button back = Style.button(c, "Back");
        for (Button b : new Button[] {playPause, back10, fwd30, quality, sync, back}) buttons.addView(b);
        addView(buttons);
        playPause.setOnClickListener(v -> l.playPause());
        back10.setOnClickListener(v -> l.jump(-10_000));
        fwd30.setOnClickListener(v -> l.jump(30_000));
        quality.setOnClickListener(v -> l.nextQuality());
        sync.setOnClickListener(v -> l.nextSync());
        back.setOnClickListener(v -> l.back());
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private long durationAtStart;
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {}
            @Override public void onStartTrackingTouch(SeekBar s) { dragging = true; durationAtStart = (Long) s.getTag(); }
            @Override public void onStopTrackingTouch(SeekBar s) {
                dragging = false;
                if (durationAtStart <= 0) return; // duration unknown: a seek target cannot be computed
                l.seekTo(durationAtStart * s.getProgress() / 1000);
            }
        });
        seek.setTag(0L);
    }

    public void update(long positionMs, long durationMs, boolean playing, String qualityLabel) {
        playPause.setText(playing ? "Pause" : "Play");
        quality.setText(qualityLabel);
        seek.setTag(durationMs);
        seek.setEnabled(durationMs > 0);
        if (!dragging && durationMs > 0) seek.setProgress((int) (1000 * Math.min(positionMs, durationMs) / durationMs));
        time.setText(fmt(positionMs) + " / " + fmt(durationMs));
    }

    public void setSyncLabel(String label) { sync.setText(label); }

    static String fmt(long ms) {
        long s = Math.max(0, ms) / 1000;
        return s >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60)
            : String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    public void toggle() { setVisibility(getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE); }
}
