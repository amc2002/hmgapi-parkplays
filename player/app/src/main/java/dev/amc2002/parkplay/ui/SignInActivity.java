package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.net.SignIn;
import java.io.InputStream;

/** Link-code sign-in on the phone, then the server pick; opens Home when done. */
public class SignInActivity extends Activity {
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;

    private LinearLayout right; // the code tiles, or what the app is doing
    private volatile boolean alive = true;
    private volatile SignIn current;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        App.log.line("ui", "SignInActivity");
        start();
    }

    /** Icon and name on top; the steps on the left; the code (or a status) on the right; the setting at the bottom. */
    private void showWaiting() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Style.BG);
        root.setPadding(64, 40, 64, 32);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        try (InputStream in = getAssets().open("signin-icon.png")) {
            icon.setImageBitmap(BitmapFactory.decodeStream(in));
        } catch (Exception e) {
            App.log.line("signin", "icon: " + Errors.describe(e));
        }
        head.addView(icon, new LinearLayout.LayoutParams(112, 112));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(20, 0, 0, 0);
        names.addView(Style.text(this, SignInText.NAME, 34, Style.TEXT));
        names.addView(Style.text(this, SignInText.TAGLINE, 22, Style.DIM));
        head.addView(names, new LinearLayout.LayoutParams(0, WRAP, 1f));
        // a way out on screen (tester, 2026-12-05): the same Exit as Home's, with the wireless Android Auto offer
        Button exit = Style.button(this, "Exit", Palette.EXIT);
        exit.setOnClickListener(v -> ExitFlow.exit(this, "signin", () -> {
            App.log.line("signin", "exit from the code screen");
            finishAffinity();
        }));
        head.addView(exit);
        root.addView(head);

        LinearLayout body = new LinearLayout(this);
        body.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        TextView title = Style.text(this, SignInText.TITLE, 40, Style.TEXT);
        title.setPadding(0, 0, 0, 24);
        left.addView(title);
        left.addView(step("1", "On your phone, open  ", "plex.tv/link"));
        left.addView(step("2", "Enter the code on the right", null));
        left.addView(step("3", "This screen continues by itself", null));
        body.addView(left, new LinearLayout.LayoutParams(0, WRAP, 1f));
        right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER);
        body.addView(right, new LinearLayout.LayoutParams(0, WRAP, 1f));
        root.addView(body, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        root.addView(Style.text(this, SignInText.stayLine(new Settings(this).staysSignedIn()), 22, Style.DIM));
        setContentView(root);
        showStatus("Connecting to Plex...");
    }

    /** "1   Open  plex.tv/link": the number and the address in the accent colour. */
    private LinearLayout step(String n, String text, String address) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 10, 0, 10);
        TextView num = Style.text(this, n, 30, Style.ACCENT);
        num.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(num, new LinearLayout.LayoutParams(64, WRAP));
        SpannableStringBuilder s = new SpannableStringBuilder(text);
        if (address != null) {
            int at = s.length();
            s.append(address);
            s.setSpan(new ForegroundColorSpan(Style.ACCENT), at, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView t = Style.text(this, "", 28, Style.TEXT);
        t.setText(s);
        row.addView(t);
        return row;
    }

    /** The code, one character per tile, with "Waiting for you..." under it. */
    private void showCode(String code) {
        right.removeAllViews();
        LinearLayout tiles = new LinearLayout(this);
        tiles.setGravity(Gravity.CENTER);
        for (String ch : SignInText.tiles(code)) {
            TextView tile = Style.text(this, ch, 64, Style.ACCENT);
            tile.setGravity(Gravity.CENTER);
            tile.setTypeface(Typeface.DEFAULT_BOLD);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFF1C1C1C);
            bg.setCornerRadius(16);
            bg.setStroke(3, Style.ACCENT);
            tile.setBackgroundDrawable(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(120, 150);
            lp.setMargins(10, 0, 10, 0);
            tiles.addView(tile, lp);
        }
        right.addView(tiles);
        right.addView(waitingRow("Waiting for you..."));
    }

    /** A spinner and what the app is doing, in place of the code. */
    private void showStatus(String text) {
        right.removeAllViews();
        right.addView(waitingRow(text));
    }

    private LinearLayout waitingRow(String text) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, 28, 0, 0);
        row.addView(new ProgressBar(this), new LinearLayout.LayoutParams(48, 48));
        TextView t = Style.text(this, text, 24, Style.DIM);
        t.setPadding(16, 0, 0, 0);
        row.addView(t);
        return row;
    }

    private void start() {
        showWaiting();
        new Thread(() -> {
            try {
                SignIn si = new SignIn(this);
                current = si;
                if (!alive) si.cancel();
                Http.Mode m = si.chooseTls();
                Settings s = new Settings(this);
                if (s.token() == null) {
                    si.waitForToken(m, c -> runOnUiThread(() -> showCode(c)));
                }
                runOnUiThread(() -> showStatus("Finding your Plex server..."));
                try {
                    si.pickServer(s.tlsMode());
                } catch (SecurityException e) {
                    s.clear(); // plex.tv no longer accepts the saved token: sign in again
                    runOnUiThread(this::start);
                    return;
                }
                runOnUiThread(() -> {
                    if (!alive) return;
                    finish(); // Home is underneath and builds its screen when it comes back
                });
            } catch (Exception e) {
                final String detail = Errors.describe(e);
                App.log.line("signin", "FAIL " + detail);
                runOnUiThread(() -> { if (alive) setContentView(new NoInternetView(this, shortReason(e), this::start)); });
            }
        }).start();
    }

    private static String shortReason(Exception e) {
        return e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }

    @Override protected void onDestroy() {
        alive = false;
        SignIn si = current;
        if (si != null) si.cancel();
        super.onDestroy();
    }
}
