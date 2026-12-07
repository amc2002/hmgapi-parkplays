package dev.amc2002.parkplay.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class SignInTextTest {

    @Test public void tilesSplitTheCode() {
        assertEquals(Arrays.asList("K", "7", "Q", "2"), SignInText.tiles("k7q2"));
    }

    @Test public void tilesDropSpacesAndDashes() {
        assertEquals(Arrays.asList("A", "B", "C", "D"), SignInText.tiles(" ab-cd "));
    }

    @Test public void tilesOfNothingIsEmpty() {
        assertTrue(SignInText.tiles(null).isEmpty());
        assertTrue(SignInText.tiles("").isEmpty());
    }

    @Test public void headerSaysWhatItPlays() {
        assertEquals("ParkPlays", SignInText.NAME);
        assertEquals("for your Plex library", SignInText.TAGLINE);
        assertEquals("Sign in with your Plex account", SignInText.TITLE);
    }

    @Test public void stayLineOn() {
        assertEquals("Stay signed in: on. You won't need a code next time.", SignInText.stayLine(true));
    }

    @Test public void stayLineOff() {
        assertEquals("Stay signed in: off. To keep the sign-in, turn it on in HMG-API > Mods > ParkPlays.",
            SignInText.stayLine(false));
    }
}
