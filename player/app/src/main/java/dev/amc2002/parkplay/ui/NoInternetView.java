package dev.amc2002.parkplay.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import dev.amc2002.parkplay.log.Redact;

/** Shown whenever the app cannot reach plex.tv or the server. Points to NEMESIS Wi-Fi (design 8a). */
public final class NoInternetView extends LinearLayout {
    public static final String MESSAGE =
        "No internet. Connect the head unit to your phone's hotspot in NEMESIS Manager > WiFi.";

    public NoInternetView(Context c, String detail, final Runnable retry) {
        super(c);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setBackgroundColor(Style.BG);
        addView(Style.text(c, MESSAGE, 30, Style.TEXT));
        if (detail != null) addView(Style.text(c, Redact.text(detail), 18, Style.DIM));
        Button b = Style.button(c, "Retry");
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { retry.run(); }
        });
        addView(b);
    }
}
