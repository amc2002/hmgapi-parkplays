package dev.amc2002.parkplay.ui;

/**
 * Button colours for Home's top bar, one per kind (car photo 2026-12-04: "these all blend into each other").
 * White text stays readable on each (WCAG contrast 4.5:1 or more; PaletteTest). Plain ints: no android.graphics.
 */
final class Palette {
    static final int LIBRARY = 0xFF455A64;  // slate: go somewhere
    static final int QUALITY = 0xFF00796B;  // teal: a setting (the icon's family)
    static final int EXIT = 0xFFB45309;     // orange
    static final int SIGN_OUT = 0xFFB91C1C; // red: the strongest action

    private Palette() {}

    /** The colour while pressed: 18% towards white. */
    static int pressed(int c) {
        return 0xFF000000 | (lift(c >> 16) << 16) | (lift(c >> 8) << 8) | lift(c);
    }

    private static int lift(int v) {
        v &= 0xFF;
        return (int) Math.round(v + (255 - v) * 0.18);
    }

    /** WCAG contrast ratio of white text on this colour. */
    static double contrastWithWhite(int c) {
        return 1.05 / (luminance(c) + 0.05);
    }

    private static double luminance(int c) {
        return 0.2126 * channel(c >> 16) + 0.7152 * channel(c >> 8) + 0.0722 * channel(c);
    }

    private static double channel(int v) {
        double s = (v & 0xFF) / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
