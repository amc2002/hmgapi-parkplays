package dev.amc2002.plexprobe.play;

import android.app.Activity;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.WindowManager;
import android.widget.VideoView;
import dev.amc2002.plexprobe.ProbeState;
import dev.amc2002.plexprobe.log.StepRunner;
import dev.amc2002.plexprobe.plex.Preset;
import java.util.UUID;

/** Spec test 5: the same stream in Android 4.4's built-in player (approach B), 60 s. */
public class MediaPlayerActivity extends Activity {
    private static final long PLAY_MS = 60_000;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final PlaybackStats stats = new PlaybackStats();
    private VideoView video;
    private String session;
    private CpuSample cpuAtFrame;
    private boolean done;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (ProbeState.log == null) { done = true; finish(); return; } // restarted with no report open: play nothing
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        video = new VideoView(this);
        setContentView(video);
        session = UUID.randomUUID().toString();
        new Thread(() -> {
            final String url;
            try {
                url = PlaySteps.startUrl(this, Preset.P720_4000, session);
            } catch (Exception e) {
                stats.error(e.getClass().getSimpleName() + ": " + e.getMessage());
                ui.post(this::finishTest);
                return;
            }
            ui.post(() -> start(url));
        }).start();
    }

    private void start(String url) {
        video.setOnInfoListener(new MediaPlayer.OnInfoListener() {
            @Override public boolean onInfo(MediaPlayer mp, int what, int extra) {
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && !stats.hasFrame()) {
                    stats.firstFrame(SystemClock.elapsedRealtime());
                    cpuAtFrame = Cpu.sample();
                    ui.postDelayed(MediaPlayerActivity.this::finishTest, PLAY_MS);
                } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
                    stats.buffering();
                }
                return false;
            }
        });
        video.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override public boolean onError(MediaPlayer mp, int what, int extra) {
                stats.error("what=" + what + " extra=" + extra);
                finishTest();
                return true;
            }
        });
        video.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override public void onPrepared(MediaPlayer mp) { video.start(); }
        });
        stats.started(SystemClock.elapsedRealtime());
        video.setVideoURI(Uri.parse(url));
        ui.postDelayed(() -> { if (!stats.hasFrame()) { stats.error("no picture within 60 s"); finishTest(); } }, PLAY_MS);
    }

    private void finishTest() {
        if (done) return;
        done = true;
        CpuSample end = Cpu.sample();
        String cpu = cpuAtFrame != null && end != null ? String.format(java.util.Locale.US, "%.1f", CpuSample.percent(cpuAtFrame, end)) : "-";
        video.stopPlayback();
        final String line = "builtin P720_4000 " + stats.summary() + " cpu=" + cpu + "%";
        StepRunner.record(ProbeState.runner, "5-builtin", () -> {
            if (stats.hasFrame() && line.contains("errors=0")) return line;
            throw new IllegalStateException(line);
        });
        new Thread(() -> PlaySteps.stopTranscode(this, session)).start();
        finish();
    }

    @Override protected void onPause() {
        super.onPause();
        ProbeState.lifecycle("MediaPlayerActivity", "pause");
        if (!done) { stats.error("interrupted: screen left"); finishTest(); }
    }
    @Override protected void onDestroy() {
        ProbeState.lifecycle("MediaPlayerActivity", "destroy");
        if (!done) { done = true; video.stopPlayback(); new Thread(() -> PlaySteps.stopTranscode(this, session)).start(); }
        super.onDestroy();
    }
}
