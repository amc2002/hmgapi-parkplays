package dev.amc2002.parkplay.play;

import java.util.ArrayList;
import java.util.List;

/**
 * Which audio stages one playback reached, in order, so a silent run shows where audio stopped (car run 3 had no
 * audio and nothing measured why). Stages: enabled > decoder > format > track > advancing.
 */
public final class AudioStages {
    private static final String[] ORDER = {"enabled", "decoder", "format", "track", "advancing"};
    private final String[] reached = new String[ORDER.length];
    private final List<String> errors = new ArrayList<>();
    private Boolean musicActive;

    public synchronized void enabled() { reached[0] = "enabled"; }
    public synchronized void decoder(String name) { reached[1] = "decoder(" + name + ")"; }
    public synchronized void format(String sampleMime, int rate, int channels) {
        reached[2] = "format(" + sampleMime + " " + rate + "Hz " + channels + "ch)";
    }
    public synchronized void track() { reached[3] = "track"; }
    public synchronized void advancing() { reached[4] = "advancing"; }
    public synchronized void error(String kind, String msg) { errors.add(kind + ": " + msg); }
    public synchronized void musicActive(boolean active) { musicActive = active; }

    public synchronized String summary() {
        StringBuilder sb = new StringBuilder();
        String missing = null;
        for (int i = 0; i < ORDER.length; i++) {
            if (reached[i] != null) {
                if (sb.length() > 0) sb.append('>');
                sb.append(reached[i]);
            } else if (missing == null) {
                missing = ORDER[i];
            }
        }
        sb.append(missing == null ? " | all stages reached" : " | stopped before: " + missing);
        if (musicActive != null) sb.append(" | musicActive=").append(musicActive);
        for (int i = 0; i < errors.size(); i++) sb.append(i == 0 ? " | errors: " : "; ").append(errors.get(i)); // no String.join on API 19
        return sb.toString();
    }
}
