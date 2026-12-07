package dev.amc2002.parkplay.play;

import dev.amc2002.parkplay.plex.Preset;

/** Design 6.3: one step down per trigger, lower resolution at a healthy bitrate first. Never steps up. */
public final class StepDown {
    private StepDown() {}

    /** The next lower preset, or null at the lowest (no further step, no note, no restart). */
    public static Preset next(Preset p) {
        if (p == null) return null;
        switch (p) {
            case P720_HIGH:
            case P720_STD:
                return Preset.P480_HIGH;
            case P480_HIGH:
                return Preset.P480_STD;
            default:
                return null;
        }
    }
}
