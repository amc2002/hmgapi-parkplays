package dev.amc2002.parkplay.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

/** Home's top bar: one colour per kind of button (car photo 2026-12-04: "these all blend into each other"). */
public class PaletteTest {
    private static final int[] ALL = {Palette.LIBRARY, Palette.QUALITY, Palette.EXIT, Palette.SIGN_OUT};

    @Test public void fourKindsFourColours() {
        Set<Integer> seen = new HashSet<Integer>();
        for (int c : ALL) seen.add(c);
        assertEquals(4, seen.size());
    }

    @Test public void whiteTextIsReadableOnEveryButton() {
        for (int c : ALL) {
            double r = Palette.contrastWithWhite(c);
            assertTrue(Integer.toHexString(c) + " contrast " + r, r >= 4.5);
            assertTrue(Integer.toHexString(Palette.pressed(c)) + " pressed", Palette.contrastWithWhite(Palette.pressed(c)) >= 3.0);
        }
    }

    @Test public void exitIsOrangeAndSignOutIsRed() {
        // hue by the largest channel: orange = red high, green middle, blue low; red = red far above both
        int e = Palette.EXIT, s = Palette.SIGN_OUT;
        assertTrue(red(e) > green(e) && green(e) > blue(e) && green(e) > red(e) / 3);
        assertTrue(red(s) > 2 * green(s) && red(s) > 2 * blue(s));
    }

    @Test public void pressedIsLighter() {
        for (int c : ALL) assertTrue(Palette.contrastWithWhite(Palette.pressed(c)) < Palette.contrastWithWhite(c));
    }

    @Test public void contrastOfBlackIsTwentyOne() {
        assertEquals(21.0, Palette.contrastWithWhite(0xFF000000), 0.01);
    }

    private static int red(int c) { return (c >> 16) & 0xFF; }
    private static int green(int c) { return (c >> 8) & 0xFF; }
    private static int blue(int c) { return c & 0xFF; }
}
