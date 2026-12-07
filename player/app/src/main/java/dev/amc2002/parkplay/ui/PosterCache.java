package dev.amc2002.parkplay.ui;

import android.graphics.Bitmap;
import android.util.LruCache;

/** Posters for the screen being shown, in memory only (16 MB), cleared when the screen stops. Nothing on disk. */
public final class PosterCache {
    private static final int MAX_BYTES = 16 * 1024 * 1024;
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(MAX_BYTES) {
        @Override protected int sizeOf(String key, Bitmap b) { return b.getByteCount(); }
    };

    public Bitmap get(String key) { return cache.get(key); }

    public void put(String key, Bitmap b) { if (key != null && b != null) cache.put(key, b); }

    public void clear() { cache.evictAll(); }
}
