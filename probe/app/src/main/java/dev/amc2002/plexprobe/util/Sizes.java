package dev.amc2002.plexprobe.util;

import java.io.File;

/** Disk use of a folder (recursive). */
public final class Sizes {
    private Sizes() {}

    public static long dirBytes(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long total = 0;
        File[] kids = f.listFiles();
        if (kids == null) return 0;
        for (File k : kids) total += dirBytes(k);
        return total;
    }
}
