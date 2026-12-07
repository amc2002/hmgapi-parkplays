package dev.amc2002.parkplay.play;

/** Largest rectangle with the video's display aspect that fits the screen, centred (never stretched). */
public final class Fit {
    private Fit() {}

    /** True when the box equals the current placement (then no new layout is needed). */
    public static boolean same(int[] box, int x, int y, int w, int h) {
        return box[0] == x && box[1] == y && box[2] == w && box[3] == h;
    }

    /** @return {x, y, w, h}; the whole area when the video size is not known yet. */
    public static int[] box(int srcW, int srcH, float pixelRatio, int dstW, int dstH) {
        if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) return new int[] {0, 0, Math.max(dstW, 0), Math.max(dstH, 0)};
        double dar = srcW * (double) (pixelRatio > 0 ? pixelRatio : 1f) / srcH;
        double screen = dstW / (double) dstH;
        if (dar < screen) {
            int w = (int) Math.round(dstH * dar);
            return new int[] {(dstW - w) / 2, 0, w, dstH};
        }
        int h = (int) Math.round(dstW / dar);
        return new int[] {0, (dstH - h) / 2, dstW, h};
    }
}
