package dev.amc2002.parkplay.ui;

/**
 * What Exit offers when the head unit is on Wi-Fi. Joining a network (NEMESIS Wi-Fi today) keeps wireless Android
 * Auto off until the head unit restarts (tester and the HMG-API Discord, 2026-12-04). 0.12.0: if Bounce Connection
 * (lemoyneiv/hmgapi-bounce) is installed, a bounce brings it back in ~5 s without a restart (car run 13); otherwise
 * HMG-API's main screen, where Restart unit is (a mod's app may not restart the unit: hmgapid gives a mod no "reboot").
 */
final class ExitChoice {
    enum Option { JUST_EXIT, BOUNCE, HMGAPI_RESTART }

    static final String TITLE = "Bring wireless Android Auto back?";

    /** The dialog's two buttons (car run 14, tester): taller than the default, room for a label on two rows. */
    static final int BUTTON_HEIGHT_PX = 128;
    static final int BUTTON_MAX_LINES = 2;

    /**
     * Car run 16: the head unit's dialog keeps its buttons (or their bar) at a fixed height, so a minimum height did
     * nothing. A fixed height below {@code want} becomes WRAP_CONTENT (-2); wrap, match-parent (-1), a weighted 0 and
     * anything already tall enough are kept.
     */
    static int relaxedHeight(int layoutHeight, int want) {
        return layoutHeight > 0 && layoutHeight < want ? -2 : layoutHeight;
    }

    /** HMG-API's app and its main screen (core/app/AndroidManifest.xml: a MAIN intent filter, so others may open it). */
    static final String HMGAPI_PACKAGE = "hmgapi.app";
    static final String HMGAPI_MAIN = "hmgapi.app.MainActivity";

    /** Bounce Connection's package and the action its exported receiver answers (hmgapi-bounce v0.1.3
     *  AndroidManifest.xml). No Bounce code is used. */
    static final String BOUNCE_PACKAGE = "dev.lemoyne.bounce";
    static final String BOUNCE_ACTION = "dev.lemoyne.bounce.ACTION_BOUNCE";

    private static final Option[] NONE = {};

    private ExitChoice() {}

    /** The choices to offer: none off Wi-Fi (Exit just exits); on Wi-Fi, Just exit plus Bounce or the HMG-API restart. */
    static Option[] options(boolean onWifi, boolean bounceInstalled) {
        if (!onWifi) return NONE;
        return new Option[] {Option.JUST_EXIT, bounceInstalled ? Option.BOUNCE : Option.HMGAPI_RESTART};
    }

    /**
     * 0.12.1: Bounce counts only when it is installed AND a receiver of its package answers BOUNCE_ACTION, so an
     * update that renames or drops the action falls back to the HMG-API restart instead of a dead Reconnect.
     */
    static boolean bounceUsable(boolean installed, boolean receiverFound) {
        return installed && receiverFound;
    }

    static String message(boolean bounceInstalled) {
        return "The head unit's Wi-Fi is on, and that can keep wireless Android Auto off until the head unit restarts. "
            + (bounceInstalled
                ? "Reconnect runs Bounce Connection, which brings it back in a few seconds without a restart."
                : "Restart in HMG-API opens HMG-API, where Restart unit brings it back.");
    }

    static String label(Option o) {
        switch (o) {
            case BOUNCE: return "Reconnect wireless\nAndroid Auto";
            case HMGAPI_RESTART: return "Restart in HMG-API";
            default: return "Just exit";
        }
    }
}
