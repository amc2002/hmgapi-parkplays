package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.plex.Images;
import dev.amc2002.parkplay.plex.PlexHeaders;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Poster loading for the library and show screens: 2 threads, memory cache only (no disk cache). */
final class Posters {
    private final Activity a;
    private final Settings s;
    private final String tag;
    private final PosterCache cache = new PosterCache();
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private volatile boolean alive = true;

    Posters(Activity a, Settings s, String tag) {
        this.a = a;
        this.s = s;
        this.tag = tag;
    }

    void load(final String thumb, final ImageView into) {
        if (thumb == null || thumb.isEmpty()) return;
        Bitmap cached = cache.get(thumb);
        if (cached != null) { into.setImageBitmap(cached); return; }
        final String base = s.serverBase(), tok = s.serverToken();
        if (base == null || tok == null) return; // signed out meanwhile
        pool.execute(() -> {
            if (!alive) return;
            try {
                byte[] data = Http.bytes(Images.poster(base, thumb, HomeActivity.POSTER_W, HomeActivity.POSTER_H, tok),
                    PlexHeaders.build(s.clientId(), null), s.tlsMode());
                // 2 bytes per pixel: a 240x360 poster is 172,800 bytes instead of 345,600 (final review #2).
                // One Options per decode: BitmapFactory writes its out* fields into it.
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inPreferredConfig = Bitmap.Config.RGB_565;
                final Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length, o);
                cache.put(thumb, bmp);
                a.runOnUiThread(() -> { if (alive && bmp != null) into.setImageBitmap(bmp); });
            } catch (Exception e) {
                App.log.line(tag, "poster " + Errors.describe(e));
            }
        });
    }

    void clearCache() { cache.clear(); }

    void shutdown() {
        alive = false;
        pool.shutdownNow();
    }
}
