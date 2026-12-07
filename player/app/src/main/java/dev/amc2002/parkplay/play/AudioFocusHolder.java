package dev.amc2002.parkplay.play;

import android.content.Context;
import android.media.AudioManager;
import dev.amc2002.parkplay.App;

/**
 * Keeps the head unit's audio source on this app while it is open, so the radio does not come back when a stream
 * stops (car run 4: "The radio came on when I hit back"). safe-plex documents the same head-unit behaviour: when an
 * app gives up audio focus, the head unit restores the previous source. The holder takes focus BEFORE Media3 lets
 * go, and keeps it after the app is left (the tester 2026-12-01: "silence instead of the radio until something else
 * plays is fine").
 */
public final class AudioFocusHolder {
    private final AudioManager am;
    private final AudioManager.OnAudioFocusChangeListener noop = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int change) {
            // Ignored on purpose: Media3 taking focus for playback is expected.
        }
    };
    private boolean holding;

    public AudioFocusHolder(Context c) {
        am = (AudioManager) c.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
    }

    public synchronized void hold(String why) {
        int r = am.requestAudioFocus(noop, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        holding = r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        App.log.line("focus", "hold (" + why + "): " + (holding ? "granted" : "failed " + r));
    }

    public synchronized void release(String why) {
        am.abandonAudioFocus(noop);
        holding = false;
        App.log.line("focus", "release (" + why + ")");
    }
}
