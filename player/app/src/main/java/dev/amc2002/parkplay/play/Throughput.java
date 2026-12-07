package dev.amc2002.parkplay.play;

import java.util.Locale;

/** Download speed for the log: bytes over the time Media3 reports for the load (includes waiting for the server). */
public final class Throughput {
    private Throughput() {}

    public static String mbps(long bytes, long ms) {
        if (ms <= 0) return "? Mb/s";
        return String.format(Locale.US, "%.2f Mb/s", bytes * 8.0 / ms / 1000.0);
    }
}
