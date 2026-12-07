package dev.amc2002.parkplay.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The sign-in screen's text: the code as tiles, and the Stay signed in line. */
final class SignInText {
    /** The app's name carries no "Plex" (Plex's trademark); the tagline says what it plays. */
    static final String NAME = "ParkPlays";
    static final String TAGLINE = "for your Plex library";
    static final String TITLE = "Sign in with your Plex account";

    private SignInText() {}

    /** One upper-case character per tile; spaces and dashes are left out. */
    static List<String> tiles(String code) {
        List<String> out = new ArrayList<String>();
        if (code == null) return out;
        for (char ch : code.toUpperCase(Locale.US).toCharArray()) {
            if (ch == ' ' || ch == '-') continue;
            out.add(String.valueOf(ch));
        }
        return out;
    }

    static String stayLine(boolean stays) {
        return stays
            ? "Stay signed in: on. You won't need a code next time."
            : "Stay signed in: off. To keep the sign-in, turn it on in HMG-API > Mods > ParkPlays.";
    }
}
