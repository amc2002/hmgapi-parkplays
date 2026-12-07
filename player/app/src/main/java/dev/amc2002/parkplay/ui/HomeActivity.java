package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.StayPref;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.net.SignOut;
import dev.amc2002.parkplay.plex.Hubs;
import dev.amc2002.parkplay.plex.Images;
import dev.amc2002.parkplay.plex.Item;
import dev.amc2002.parkplay.plex.PlexHeaders;
import dev.amc2002.parkplay.plex.Preset;
import dev.amc2002.parkplay.plex.Resume;
import dev.amc2002.parkplay.plex.Section;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

/** Launcher screen: Continue Watching from the server, quality choice, Exit and Sign out. */
public class HomeActivity extends Activity {
    static final int POSTER_W = 240, POSTER_H = 360;
    private final PosterCache posters = new PosterCache();
    private final ExecutorService images = Executors.newFixedThreadPool(2);
    private Settings s;
    private LinearLayout row;
    private LinearLayout libs; // one button per movie or TV library
    private TextView status;
    private Button quality;
    private volatile boolean alive = true;
    private boolean offline; // the No internet screen replaced the Home screen
    private boolean leaving; // Exit or Sign out was tapped: the first tap wins
    private Button exitButton, signOutButton;
    private boolean resumed; // between onResume and onPause
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean ready; // the Stay signed in setting has been read once (first start done)
    private boolean signInShown; // Home opened the sign-in screen and no sign-in has been made since
    private String screenToken; // the sign-in Home's screen was built for (compared in memory, never logged)

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Settings(this);
        App.log.line("ui", "HomeActivity");
        // A fresh start (Home created): the start image, in this screen (a separate screen would add a hand-off,
        // and hand-offs brought up the car's media screen, run 11). Coming back from Maps resumes Home: no image.
        setContentView(splash());
        final long shownAt = SystemClock.elapsedRealtime();
        // "Stay signed in" decides where the sign-in lives; HMG-API is asked off the UI thread
        new Thread(new Runnable() {
            @Override public void run() {
                App.log.line("signin", StayPref.refresh(StayPref.hmgapi(), stayApplier()));
                long wait = SplashTiming.remainingMs(shownAt, SystemClock.elapsedRealtime());
                mainHandler.postDelayed(new Runnable() {
                    @Override public void run() { if (alive && !isFinishing()) start(); }
                }, wait);
            }
        }, "stay-signed-in").start();
    }

    /** The start image: the app's icon, name and tagline on the dark background. */
    private View splash() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setBackgroundColor(Style.BG);
        ImageView icon = new ImageView(this);
        try (java.io.InputStream in = getAssets().open("splash.png")) {
            icon.setImageBitmap(BitmapFactory.decodeStream(in));
        } catch (Exception e) {
            App.log.line("home", "start image: " + Errors.describe(e));
        }
        v.addView(icon, new LinearLayout.LayoutParams(240, 240));
        TextView name = Style.text(this, SignInText.NAME, 48, Style.TEXT);
        name.setGravity(Gravity.CENTER);
        v.addView(name);
        TextView tag = Style.text(this, SignInText.TAGLINE, 26, Style.DIM);
        tag.setGravity(Gravity.CENTER);
        v.addView(tag);
        return v;
    }

    private StayPref.Applier stayApplier() {
        return new StayPref.Applier() {
            @Override public String apply(boolean stay) { return s.applyStay(stay); }
        };
    }

    /** The setting may have changed in the HMG-API app while this screen was in the background: read it again. */
    private void refreshStay() {
        new Thread(new Runnable() {
            @Override public void run() { App.log.line("signin", StayPref.refresh(StayPref.hmgapi(), stayApplier())); }
        }, "stay-signed-in").start();
    }

    private void start() {
        ready = true;
        step();
    }

    /** What to do now that Home is in front (HomeFlow). Home never closes itself to hand over to sign-in. */
    private void step() {
        String token = s.token();
        boolean signedIn = token != null && s.serverBase() != null;
        boolean current = row != null && token != null && token.equals(screenToken);
        switch (HomeFlow.next(ready, signedIn, signInShown, current)) {
            case WAIT:
                return;
            case SIGN_IN:
                openSignIn();
                return;
            case FINISH:
                App.log.line("home", "closed: back from sign-in without signing in");
                finish();
                return;
            case BUILD:
                signInShown = false;
                build();
                return;
            case REFRESH:
                refreshStay();
                load();
                return;
        }
    }

    /** The sign-in screen goes on top of Home; Home stays underneath (no moment without an app screen). */
    private void openSignIn() {
        signInShown = true;
        startActivity(new Intent(this, SignInActivity.class));
    }

    private void build() {
        leaving = false;
        Http.init(this);
        try {
            Http.installDefault(s.tlsMode(), this);
        } catch (Exception e) {
            App.log.line("home", "TLS setup: " + Errors.describe(e));
        }
        buildUi();
        screenToken = s.token();
        // onResume ran before the setting was read, when there was no screen to load into
        if (resumed) load();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Style.BG);
        root.setPadding(32, 16, 32, 16);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView server = Style.text(this, "Plex: " + s.serverName(), 22, Style.DIM);
        bar.addView(server);
        HorizontalScrollView ls = new HorizontalScrollView(this);
        libs = new LinearLayout(this);
        libs.setOrientation(LinearLayout.HORIZONTAL);
        libs.setPadding(24, 0, 24, 0);
        ls.addView(libs);
        bar.addView(ls, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        quality = Style.button(this, "Quality: " + s.quality().label, Palette.QUALITY);
        quality.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Preset[] all = Preset.values();
                Preset next = all[(s.quality().ordinal() + 1) % all.length];
                s.setQuality(next);
                quality.setText("Quality: " + next.label);
                App.log.line("home", "default quality " + next.label);
            }
        });
        bar.addView(quality);
        exitButton = Style.button(this, "Exit", Palette.EXIT);
        exitButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exitTapped(); }
        });
        bar.addView(exitButton);
        signOutButton = Style.button(this, "Sign out", Palette.SIGN_OUT);
        signOutButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { leave(true); }
        });
        bar.addView(signOutButton);
        root.addView(bar);

        root.addView(Style.text(this, "Continue Watching", 34, Style.ACCENT));
        status = Style.text(this, "Loading...", 22, Style.DIM);
        root.addView(status);
        HorizontalScrollView sv = new HorizontalScrollView(this);
        row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        sv.addView(row);
        root.addView(sv);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        step();
    }

    @Override
    protected void onPause() {
        resumed = false;
        super.onPause();
    }

    private void load() {
        status.setText("Loading...");
        status.setVisibility(View.VISIBLE);
        new Thread(() -> {
            try {
                Http.Response r = Http.request("GET", s.serverBase() + "/hubs?identifier=home.continue,home.ondeck&count=20",
                    PlexHeaders.build(s.clientId(), s.serverToken()), s.tlsMode());
                if (r.code == 401) { goSignIn(); return; }
                if (r.code / 100 != 2) throw new java.io.IOException("Continue Watching: HTTP " + r.code);
                final List<Item> items = Hubs.continueWatching(new JSONObject(r.body).getJSONObject("MediaContainer"));
                App.log.line("home", items.size() + " in Continue Watching");
                Http.Response lr = Http.request("GET", s.serverBase() + "/library/sections",
                    PlexHeaders.build(s.clientId(), s.serverToken()), s.tlsMode());
                final List<Section> sections = lr.code / 100 == 2
                    ? Section.parse(new JSONObject(lr.body).getJSONObject("MediaContainer")) : new ArrayList<Section>();
                App.log.line("home", "libraries HTTP " + lr.code + ": " + sections.size());
                runOnUiThread(() -> show(items, sections));
            } catch (Exception e) {
                App.log.line("home", "FAIL " + Errors.describe(e));
                final String reason = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
                runOnUiThread(() -> { if (alive) { offline = true; setContentView(new NoInternetView(this, reason, this::load)); } });
            }
        }).start();
    }

    /**
     * Exit closes the app; with "Stay signed in" known to be off it signs out first, so no working token is left
     * behind. Sign out forgets the sign-in here and opens the sign-in screen. Either way the screen moves on at once;
     * cancelling the token at plex.tv finishes in the background and is logged.
     */
    /** Exit: on Wi-Fi, offer to bring wireless Android Auto back (Bounce, or HMG-API's restart); then leave. */
    private void exitTapped() {
        if (leaving) return;
        ExitFlow.exit(this, "home", new Runnable() {
            @Override public void run() { leave(false); }
        });
    }

    private void leave(final boolean signOut) {
        if (leaving) return;
        leaving = true;
        exitButton.setEnabled(false);
        signOutButton.setEnabled(false);
        if (!signOut && !StayPref.exitCancels(s.stayMode())) {
            App.log.line("home", "exit (sign-in kept: stay signed in " + s.stayMode() + ")");
            finishAffinity();
            return;
        }
        App.log.line("home", signOut ? "sign out" : "exit, signing out");
        final Callable<String> cancel = SignOut.start(s); // forgets the sign-in now
        new Thread(new Runnable() {
            @Override public void run() {
                String verdict;
                try {
                    verdict = cancel.call();
                } catch (Exception e) {
                    verdict = "not cancelled on plex.tv (" + Errors.describe(e) + ")";
                }
                App.log.line("signout", verdict);
            }
        }, "sign-out").start();
        if (signOut) openSignIn();
        else finishAffinity();
    }

    private void goSignIn() {
        runOnUiThread(() -> {
            s.clear();
            if (alive) openSignIn();
        });
    }

    private void show(List<Item> items, List<Section> sections) {
        if (!alive) return;
        if (offline) { offline = false; buildUi(); } // a load after No internet: put the Home screen back
        row.removeAllViews();
        status.setText(items.isEmpty() ? "Nothing in Continue Watching yet." : "");
        status.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        for (final Item it : items) row.addView(tile(it));
        libs.removeAllViews();
        for (final Section sec : sections) {
            Button lb = Style.button(this, sec.title, Palette.LIBRARY);
            lb.setOnClickListener(v -> {
                App.log.line("home", "library " + sec.title);
                startActivity(new Intent().setClassName(this, "dev.amc2002.parkplay.ui.LibraryActivity")
                    .putExtra("sectionKey", sec.key).putExtra("sectionTitle", sec.title).putExtra("sectionType", sec.type));
            });
            libs.addView(lb);
        }
    }

    private View tile(final Item it) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(0, 8, 24, 8);
        final ImageView img = new ImageView(this);
        img.setBackgroundColor(0xFF202020);
        t.addView(img, new LinearLayout.LayoutParams(POSTER_W, POSTER_H));
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(1000);
        pb.setProgress(it.durationMs > 0 ? (int) (1000 * it.viewOffsetMs / it.durationMs) : 0);
        t.addView(pb, new LinearLayout.LayoutParams(POSTER_W, 12));
        TextView title = Style.text(this, it.displayTitle(), 18, Style.TEXT);
        title.setMaxLines(2);
        t.addView(title, new LinearLayout.LayoutParams(POSTER_W, LinearLayout.LayoutParams.WRAP_CONTENT));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { play(it); }
        });
        loadPoster(it.thumb, img);
        return t;
    }

    private void loadPoster(final String thumb, final ImageView into) {
        if (thumb == null || thumb.isEmpty()) return;
        Bitmap cached = posters.get(thumb);
        if (cached != null) { into.setImageBitmap(cached); return; }
        final String base = s.serverBase(), tok = s.serverToken();
        if (base == null || tok == null) return; // signed out meanwhile
        images.execute(() -> {
            if (!alive) return;
            try {
                byte[] data = Http.bytes(Images.poster(base, thumb, POSTER_W, POSTER_H, tok),
                    PlexHeaders.build(s.clientId(), null), s.tlsMode());
                final Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
                posters.put(thumb, bmp);
                runOnUiThread(() -> { if (alive && bmp != null) into.setImageBitmap(bmp); });
            } catch (Exception e) {
                App.log.line("home", "poster " + Errors.describe(e));
            }
        });
    }

    private void play(Item it) {
        App.log.line("home", "play " + it.displayTitle());
        Intent i = new Intent().setClassName(this, "dev.amc2002.parkplay.ui.PlayerActivity")
            .putExtra("ratingKey", it.ratingKey)
            .putExtra("title", it.displayTitle())
            .putExtra("startMs", Resume.startMs(it.viewOffsetMs, it.durationMs))
            .putExtra("durationMs", it.durationMs);
        startActivity(i);
    }

    @Override protected void onStop() { posters.clear(); super.onStop(); }

    @Override protected void onDestroy() { alive = false; images.shutdownNow(); super.onDestroy(); }
}
