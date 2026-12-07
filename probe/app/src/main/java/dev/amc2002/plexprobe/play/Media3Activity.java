package dev.amc2002.plexprobe.play;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.SurfaceView;
import android.view.WindowManager;
import androidx.annotation.OptIn;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.DecoderCounters;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import dev.amc2002.plexprobe.ProbeState;
import dev.amc2002.plexprobe.log.Errors;
import dev.amc2002.plexprobe.log.StepRunner;
import dev.amc2002.plexprobe.plex.Preset;
import dev.amc2002.plexprobe.steps.SignInSteps;
import java.util.UUID;

/** Spec test 4 (and test 7's long play): the server's HLS transcode in Media3, in-memory buffer only (no cache). */
@OptIn(markerClass = UnstableApi.class)
public class Media3Activity extends Activity {
    public static final String EXTRA_PRESET = "preset";
    public static final String EXTRA_STEP = "step";
    public static final String EXTRA_SECONDS = "seconds";
    /** true: decoders come from SafeCodecSelector (skips decoders whose query throws), the 0.1.2 hypothesis test. */
    public static final String EXTRA_SAFE = "safe";
    private static final long NO_FRAME_GIVE_UP_MS = 60_000;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final PlaybackStats stats = new PlaybackStats();
    private ExoPlayer player;
    private SurfaceView surface;
    private Preset preset;
    private String step;
    private String session;
    private long playMs;
    private CpuSample cpuAtFrame;
    private boolean done;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (ProbeState.log == null) {
            // Android restarted the app with this screen on top: no report is open, so do not play anything.
            done = true;
            finish();
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        surface = new SurfaceView(this);
        setContentView(surface);
        preset = Preset.valueOf(getIntent().getStringExtra(EXTRA_PRESET));
        step = getIntent().getStringExtra(EXTRA_STEP);
        playMs = getIntent().getIntExtra(EXTRA_SECONDS, 60) * 1000L;
        session = UUID.randomUUID().toString();
        new Thread(() -> {
            final String url;
            try {
                SignInSteps.useTls(this); // Media3's HTTP stack uses the process-wide TLS default
                url = PlaySteps.startUrl(this, preset, session);
            } catch (Exception e) {
                stats.error(e.getClass().getSimpleName() + ": " + e.getMessage());
                ui.post(this::finishTest);
                return;
            }
            ui.post(() -> start(url));
        }).start();
    }

    private void start(String url) {
        if (done || isFinishing()) return; // left during startup: never build a player nobody will release
        DefaultLoadControl load = new DefaultLoadControl.Builder().setBufferDurationsMs(15_000, 30_000, 2_500, 5_000).build();
        boolean safe = getIntent().getBooleanExtra(EXTRA_SAFE, false);
        ExoPlayer.Builder builder = safe
            ? new ExoPlayer.Builder(this, new DefaultRenderersFactory(this).setMediaCodecSelector(new SafeCodecSelector()))
            : new ExoPlayer.Builder(this);
        player = builder.setLoadControl(load).build();
        player.setVideoSurfaceView(surface);
        player.addListener(new Player.Listener() {
            @Override public void onRenderedFirstFrame() {
                if (stats.hasFrame()) return;
                stats.firstFrame(SystemClock.elapsedRealtime());
                cpuAtFrame = Cpu.sample();
                ui.postDelayed(Media3Activity.this::finishTest, playMs);
            }
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_BUFFERING) stats.buffering();
            }
            @Override public void onPlayerError(PlaybackException e) {
                stats.error(e.getErrorCodeName() + " " + Errors.describe(e));
                finishTest();
            }
        });
        player.addAnalyticsListener(new AnalyticsListener() {
            @Override public void onDroppedVideoFrames(EventTime t, int droppedFrames, long elapsedMs) {
                stats.dropped(droppedFrames);
            }
        });
        HlsMediaSource src = new HlsMediaSource.Factory(new DefaultHttpDataSource.Factory().setUserAgent("EV6PlexProbe/0.1.2"))
            .createMediaSource(MediaItem.fromUri(Uri.parse(url)));
        stats.started(SystemClock.elapsedRealtime());
        player.setMediaSource(src);
        player.prepare();
        player.setPlayWhenReady(true);
        ui.postDelayed(() -> { if (!stats.hasFrame()) { stats.error("no picture within 60 s"); finishTest(); } }, NO_FRAME_GIVE_UP_MS);
    }

    private void finishTest() {
        if (done) return;
        done = true;
        CpuSample end = Cpu.sample();
        String cpu = cpuAtFrame != null && end != null ? String.format(java.util.Locale.US, "%.1f", CpuSample.percent(cpuAtFrame, end)) : "-";
        if (player != null) {
            DecoderCounters dc = player.getVideoDecoderCounters();
            if (dc != null) {
                dc.ensureUpdated();
                stats.decoderDropped(dc.droppedBufferCount);
            }
            player.release();
        }
        final String line = "media3 " + preset + " " + (playMs / 1000) + "s " + stats.summary() + " cpu=" + cpu + "%";
        StepRunner.record(ProbeState.runner, step, () -> {
            if (stats.hasFrame() && line.contains("errors=0")) return line;
            throw new IllegalStateException(line);
        });
        new Thread(() -> PlaySteps.stopTranscode(this, session)).start();
        finish();
    }

    @Override protected void onPause() {
        super.onPause();
        ProbeState.lifecycle("Media3Activity", "pause");
        if (!done) {
            // Another screen came up (reverse camera, driving popup, Back): stop playing and record why.
            stats.error("interrupted: screen left");
            finishTest();
        }
    }

    @Override protected void onDestroy() {
        ProbeState.lifecycle("Media3Activity", "destroy");
        if (!done) { done = true; if (player != null) player.release(); new Thread(() -> PlaySteps.stopTranscode(this, session)).start(); }
        super.onDestroy();
    }
}
