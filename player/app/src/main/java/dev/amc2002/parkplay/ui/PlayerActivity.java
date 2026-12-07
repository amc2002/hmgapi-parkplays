package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.OptIn;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.exoplayer.DecoderReuseEvaluation;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.ForwardingAudioSink;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.BuildInfo;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.net.Http;
import dev.amc2002.parkplay.play.AudioStages;
import dev.amc2002.parkplay.play.Fit;
import dev.amc2002.parkplay.play.Position;
import dev.amc2002.parkplay.play.ReportClock;
import dev.amc2002.parkplay.log.Redact;
import dev.amc2002.parkplay.play.RetryPolicy;
import dev.amc2002.parkplay.play.SafeCodecSelector;
import dev.amc2002.parkplay.play.SpeedWatch;
import dev.amc2002.parkplay.play.StallWatch;
import dev.amc2002.parkplay.play.Tick;
import dev.amc2002.parkplay.play.StepDown;
import dev.amc2002.parkplay.play.SyncOffset;
import dev.amc2002.parkplay.play.Throughput;
import dev.amc2002.parkplay.play.StreamGen;
import dev.amc2002.parkplay.plex.PlexHeaders;
import dev.amc2002.parkplay.plex.Preset;
import dev.amc2002.parkplay.plex.Timeline;
import dev.amc2002.parkplay.plex.Transcode;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Plays one title through Plex's transcoder in Media3 with the safe decoder selector (design 8b), letterboxed,
 * resumed, reported to Plex, with the audio stages and requested-vs-delivered stream logged for the car test.
 * Seeking, jumping and quality changes restart the stream at the new position (a new transcode session).
 */
@OptIn(markerClass = UnstableApi.class)
public class PlayerActivity extends Activity implements PlayerOverlay.Listener {
    private static final long OVERLAY_HIDE_MS = 5000;
    private static final long NOTE_MS = 4000;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService net = Executors.newSingleThreadExecutor();
    private final RetryPolicy retry = new RetryPolicy();
    private final ReportClock clock = new ReportClock();
    private final StreamGen gen = new StreamGen();
    private final StallWatch stalls = new StallWatch();
    private final SpeedWatch speed = new SpeedWatch(); // 0.12.0: slow segments drop quality before a stall
    private volatile int syncMs;            // Sync button: picture this much earlier than the audio clock
    private long bufferingSince = -1;       // for the log: when the current wait began (elapsedRealtime)
    private volatile long lastEstimateBps;  // Media3's latest bandwidth estimate
    private int streamGen;
    private Settings s;
    private FrameLayout root;
    private SurfaceView surface;
    private PlayerOverlay overlay;
    private TextView banner;
    private TextView note; // short notices over the video (step-down)
    private ExoPlayer player;
    private AudioStages audio;
    private String ratingKey, title, session;
    private long durationMs;
    private long baseMs;           // stream offset of the current transcode session
    private Preset preset;
    private boolean done;
    private VideoSize videoSize;
    private volatile String lastDecisionText = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        s = new Settings(this);
        ratingKey = getIntent().getStringExtra("ratingKey");
        title = getIntent().getStringExtra("title");
        durationMs = getIntent().getLongExtra("durationMs", 0);
        preset = s.quality();
        if (ratingKey == null || s.serverBase() == null) { done = true; finish(); return; }
        buildUi();
        App.log.line("player", "open " + title + " start=" + getIntent().getLongExtra("startMs", 0) + "ms quality=" + preset.label);
        startStream(getIntent().getLongExtra("startMs", 0));
        ui.post(tick);
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        surface = new SurfaceView(this);
        root.addView(surface, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        banner = Style.text(this, "", 30, Style.ACCENT);
        banner.setGravity(Gravity.CENTER);
        banner.setVisibility(View.GONE);
        root.addView(banner, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        note = Style.text(this, "", 26, Style.ACCENT);
        note.setGravity(Gravity.CENTER);
        note.setBackgroundColor(Color.argb(170, 0, 0, 0));
        note.setPadding(24, 12, 24, 12);
        note.setVisibility(View.GONE);
        root.addView(note, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        overlay = new PlayerOverlay(this, title, this);
        syncMs = SyncOffset.clamp(s.syncMs());
        overlay.setSyncLabel(SyncOffset.label(syncMs));
        root.addView(overlay, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        root.setOnClickListener(v -> { overlay.toggle(); scheduleHide(); });
        root.addOnLayoutChangeListener((v, l, t, r, bt, ol, ot, or, ob) -> place());
        setContentView(root);
        scheduleHide();
    }

    private final Runnable hide = () -> { if (overlay != null) overlay.setVisibility(View.GONE); };

    private void scheduleHide() {
        ui.removeCallbacks(hide);
        ui.postDelayed(hide, OVERLAY_HIDE_MS);
    }

    /** Absolute position in the title. */
    private long positionMs() {
        return player == null ? baseMs : Position.of(baseMs, Math.max(0, player.getCurrentPosition()));
    }

    private Map<String, String> headers() {
        Map<String, String> h = PlexHeaders.build(s.clientId(), s.serverToken());
        h.put("X-Plex-Session-Identifier", session);
        return h;
    }

    /**
     * Stops the current stream, waits for the server to confirm the stop, then starts the new one (car run 4: a new
     * stream started while the old one was still stopping was refused with HTTP 400; hypothesis under test).
     */
    private void startStream(final long atMs) {
        final int g = streamGen = gen.next();
        final String previous = player == null ? null : session;
        releasePlayer(true, false);
        if (previous == null) { beginStream(atMs); return; }
        showBanner("Loading...");
        net.execute(() -> {
            long t0 = System.currentTimeMillis();
            int code = stopTranscode(previous);
            App.log.line("player", "previous stream stop answered HTTP " + code + " in " + (System.currentTimeMillis() - t0) + "ms");
            ui.post(() -> { if (!done && gen.isCurrent(g)) beginStream(atMs); });
        });
    }

    private void beginStream(long atMs) {
        session = UUID.randomUUID().toString();
        baseMs = Math.max(0, atMs);
        audio = new AudioStages();
        stalls.reset(); // a new stream: the wait before its first frame counts only past 15 s (0.12.0)
        speed.reset();
        bufferingSince = -1;
        final String url = Transcode.url(s.serverBase(), Transcode.START, ratingKey, preset, session, baseMs, headers());
        logDecision(baseMs);
        DefaultLoadControl load = new DefaultLoadControl.Builder().setBufferDurationsMs(15_000, 30_000, 6_000, 5_000).build();
        player = new ExoPlayer.Builder(this, renderers().setMediaCodecSelector(new SafeCodecSelector()))
            .setLoadControl(load).build();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), /* handleAudioFocus= */ true);
        player.setVideoSurfaceView(surface);
        player.addListener(listener);
        player.addAnalyticsListener(analytics);
        player.setMediaSource(new HlsMediaSource.Factory(
                new DefaultHttpDataSource.Factory().setUserAgent("ParkPlay/" + BuildInfo.VERSION))
            .createMediaSource(MediaItem.fromUri(Uri.parse(url))));
        player.prepare();
        player.setPlayWhenReady(true);
        App.log.line("player", "stream session=" + session.substring(0, 8) + " offset=" + baseMs + "ms requested=" + preset.label
            + " (" + preset.resolution + " " + preset.kbps + "kbps) sync=" + syncMs + "ms");
    }

    /** Step 3b: what the server says it will send for this request (car run 3 got less than requested). */
    private void logDecision(final long atMs) {
        final String decisionSession = UUID.randomUUID().toString();
        net.execute(() -> {
            try {
                Map<String, String> h = PlexHeaders.build(s.clientId(), s.serverToken());
                Http.Response r = Http.request("GET",
                    Transcode.url(s.serverBase(), Transcode.DECISION, ratingKey, preset, decisionSession, atMs, h), h, s.tlsMode());
                JSONObject mc = new JSONObject(r.body).optJSONObject("MediaContainer");
                String video = "?";
                JSONArray md = mc == null ? null : mc.optJSONArray("Metadata");
                if (md != null && md.length() > 0) {
                    JSONArray streams = md.getJSONObject(0).getJSONArray("Media").getJSONObject(0).getJSONArray("Part")
                        .getJSONObject(0).optJSONArray("Stream");
                    for (int i = 0; streams != null && i < streams.length(); i++) {
                        JSONObject st = streams.getJSONObject(i);
                        if (st.optInt("streamType") == 1) video = st.optString("decision") + " " + st.optString("codec") + " "
                            + st.optString("width") + "x" + st.optString("height") + " " + st.optString("bitrate") + "kbps";
                    }
                }
                lastDecisionText = mc == null ? "" : mc.optString("generalDecisionText");
                App.log.line("decision", "HTTP " + r.code + " " + lastDecisionText
                    + " video=" + video);
                stopTranscode(decisionSession);
            } catch (Exception e) {
                App.log.line("decision", Errors.describe(e));
            }
        });
    }

    private final Player.Listener listener = new Player.Listener() {
        @Override public void onRenderedFirstFrame() {
            stalls.firstFrame(SystemClock.elapsedRealtime());
            speed.firstFrame();
            App.log.line("player", "first frame at stream " + player.getCurrentPosition() + "ms (offset " + baseMs + "ms)");
            final AudioStages a = audio;
            ui.postDelayed(() -> {
                if (a != audio || done) return;
                a.musicActive(((AudioManager) getSystemService(Context.AUDIO_SERVICE)).isMusicActive());
                App.log.line("audio", a.summary() + " | session=" + (player == null ? -1 : player.getAudioSessionId()));
            }, 20_000);
        }

        @Override public void onVideoSizeChanged(VideoSize vs) {
            videoSize = vs;
            place();
        }

        @Override public void onPlaybackStateChanged(int state) {
            long now = SystemClock.elapsedRealtime();
            if (state == Player.STATE_READY) {
                banner.setVisibility(View.GONE);
                retry.onPlaying();
                stalls.ready();
                if (bufferingSince >= 0) {
                    App.log.line("player", "buffering ended after " + (now - bufferingSince) + "ms");
                    bufferingSince = -1;
                }
            } else if (state == Player.STATE_BUFFERING) {
                if (bufferingSince < 0) {
                    bufferingSince = now;
                    App.log.line("player", "buffering at " + positionMs() + "ms");
                }
                if (stalls.stall(now)) stepDownLater("3 stalls within 2 minutes");
            } else if (state == Player.STATE_ENDED) {
                App.log.line("player", "ended");
                exit();
            }
        }

        @Override public void onIsPlayingChanged(boolean playing) {
            if (!playing && player != null && player.getPlaybackState() == Player.STATE_READY) report("paused");
        }

        @Override public void onPlayerError(PlaybackException e) {
            stalls.reset(); // the stream failed: its wait is not held against the connection (0.12.0 review)
            speed.reset();
            int status = -1;
            for (Throwable t = e; t != null; t = t.getCause()) {
                if (t instanceof HttpDataSource.InvalidResponseCodeException) {
                    status = ((HttpDataSource.InvalidResponseCodeException) t).responseCode;
                    break;
                }
            }
            App.log.line("player", "error " + e.getErrorCodeName() + " http=" + status + " " + Errors.describe(e));
            final long at = positionMs();
            if (status < 0 && !RetryPolicy.isNetworkCode(e.errorCode)) {
                stopWithMessage("This title can't play on the car (" + e.getErrorCodeName() + ").");
                return;
            }
            switch (retry.onError(status, System.currentTimeMillis())) {
                case RETRY:
                    showBanner("Reconnecting...");
                    final int g = streamGen; // runs only if no stop, seek or quality change happened meanwhile
                    ui.postDelayed(() -> { if (!done && gen.isCurrent(g)) startStream(at); }, retry.nextDelayMs());
                    break;
                case GIVE_UP_TERMINAL:
                    String why = lastDecisionText;
                    stopWithMessage(why.startsWith("Neither")
                        ? "Your Plex server can't convert this file (" + why + ")."
                        : "The server refused this stream (HTTP " + status + ").");
                    break;
                default:
                    if (retry.lastWasServerError()) {
                        stopWithMessage("Your Plex server had a problem. Try again in a minute.");
                        break;
                    }
                    stopWithMessage("Lost the connection. Check the hotspot and NEMESIS Wi-Fi, then try again.");
            }
        }
    };

    private final AnalyticsListener analytics = new AnalyticsListener() {
        @Override public void onBandwidthEstimate(EventTime t, int totalLoadTimeMs, long totalBytesLoaded, long bitrateEstimate) {
            lastEstimateBps = bitrateEstimate;
        }
        @Override public void onLoadCompleted(EventTime t, androidx.media3.exoplayer.source.LoadEventInfo info,
                androidx.media3.exoplayer.source.MediaLoadData data) {
            stalls.loaded(); // something loaded: the network is up (a wait before the first frame may count)
            if (data.dataType != C.DATA_TYPE_MEDIA) return;
            long mediaMs = data.mediaStartTimeMs == C.TIME_UNSET || data.mediaEndTimeMs == C.TIME_UNSET
                ? -1 : data.mediaEndTimeMs - data.mediaStartTimeMs;
            App.log.line("load", (info.bytesLoaded / 1024) + "KB in " + info.loadDurationMs + "ms = "
                + Throughput.mbps(info.bytesLoaded, info.loadDurationMs) + " (estimate "
                + Throughput.mbps(lastEstimateBps / 8, 1000) + ")" + (mediaMs > 0 ? " for " + mediaMs + "ms of media" : ""));
            if (data.trackType == C.TRACK_TYPE_AUDIO || data.trackType == C.TRACK_TYPE_TEXT) return;
            if (speed.segment(info.loadDurationMs, mediaMs)) {
                stepDownLater("3 segments in a row loaded slower than they play");
            }
        }
        @Override public void onAudioEnabled(EventTime t, androidx.media3.exoplayer.DecoderCounters c) { audio.enabled(); }
        @Override public void onAudioDecoderInitialized(EventTime t, String name, long initializedTimestampMs, long durationMs) {
            audio.decoder(name);
        }
        @Override public void onAudioInputFormatChanged(EventTime t, Format f, DecoderReuseEvaluation r) {
            audio.format(String.valueOf(f.sampleMimeType), f.sampleRate, f.channelCount);
            App.log.line("delivered", "audio " + f.sampleMimeType + " " + f.codecs + " " + f.sampleRate + "Hz " + f.channelCount + "ch "
                + (f.bitrate / 1000) + "kbps");
        }
        @Override public void onAudioTrackInitialized(EventTime t, AudioSink.AudioTrackConfig c) { audio.track(); }
        @Override public void onAudioPositionAdvancing(EventTime t, long playoutStartSystemTimeMs) { audio.advancing(); }
        @Override public void onAudioSinkError(EventTime t, Exception e) { audio.error("sink", Errors.describe(e)); }
        @Override public void onAudioCodecError(EventTime t, Exception e) { audio.error("codec", Errors.describe(e)); }
        @Override public void onAudioUnderrun(EventTime t, int bufferSize, long bufferSizeMs, long elapsedSinceLastFeedMs) {
            audio.error("underrun", bufferSizeMs + "ms");
        }
        @Override public void onVideoInputFormatChanged(EventTime t, Format f, DecoderReuseEvaluation r) {
            App.log.line("delivered", "requested=" + preset.label + " (" + preset.resolution + " " + preset.kbps + "kbps) delivered="
                + f.width + "x" + f.height + " " + (f.bitrate / 1000) + "kbps " + f.sampleMimeType + " " + f.codecs);
        }
    };

    private void place() {
        if (root == null || surface == null) return;
        int w = root.getWidth(), h = root.getHeight();
        if (w == 0 || h == 0) return;
        int[] box = videoSize == null ? new int[] {0, 0, w, h}
            : Fit.box(videoSize.width, videoSize.height, videoSize.pixelWidthHeightRatio, w, h);
        android.view.ViewGroup.LayoutParams cur = surface.getLayoutParams();
        if (cur instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams c = (FrameLayout.LayoutParams) cur;
            if (Fit.same(box, c.leftMargin, c.topMargin, c.width, c.height)) return; // avoids a layout pass every frame
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(box[2], box[3]);
        lp.leftMargin = box[0];
        lp.topMargin = box[1];
        surface.setLayoutParams(lp);
    }

    /** The tick's view of this screen (Tick decides the order: a step-down ends the tick, car run 12). */
    private final Tick.Host tickHost = new Tick.Host() {
        @Override public boolean hasPlayer() { return player != null; }
        @Override public boolean isPlaying() { return player.isPlaying(); }
        @Override public void updateOverlay() { overlay.update(positionMs(), durationMs, player.isPlaying(), preset.label); }
        @Override public boolean longStall(long elapsedMs) {
            boolean l = stalls.longStall(elapsedMs);
            if (l) App.log.line("player", "long stall: buffering past the limit (8 s, then 5 s; 15 s before the first frame)");
            return l;
        }
        @Override public void stepDown() { PlayerActivity.this.stepDown(); }
        @Override public boolean reportDue(long wallMs) { return clock.due(wallMs); }
        @Override public void report() { PlayerActivity.this.report("playing"); }
    };

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (done) return;
            Tick.run(tickHost, SystemClock.elapsedRealtime(), System.currentTimeMillis());
            ui.postDelayed(this, 1000);
        }
    };

    private void report(final String state) {
        final long at = positionMs();
        final String sess = session;
        net.execute(() -> {
            try {
                StringBuilder q = new StringBuilder();
                for (Map.Entry<String, String> e : Timeline.params(ratingKey, state, at, durationMs).entrySet()) {
                    q.append(q.length() == 0 ? '?' : '&').append(enc(e.getKey())).append('=').append(enc(e.getValue()));
                }
                Map<String, String> h = PlexHeaders.build(s.clientId(), s.serverToken());
                h.put("X-Plex-Session-Identifier", sess);
                Http.Response r = Http.request("POST", s.serverBase() + Timeline.PATH + q, h, s.tlsMode());
                if (!"playing".equals(state) || r.code / 100 != 2) App.log.line("timeline", state + " at " + at + "ms HTTP " + r.code);
                if (!"stopped".equals(state) && Timeline.terminated(r.code, r.body)) {
                    App.log.line("timeline", "server ended the session");
                    ui.post(() -> { if (sess.equals(session)) stopWithMessage("The server ended this stream."); });
                }
            } catch (Exception e) {
                App.log.line("timeline", state + " " + Errors.describe(e));
            }
        });
    }

    /** @return the HTTP code of the stop answer, or -1 when it failed (the server ends abandoned sessions itself). */
    private int stopTranscode(String sess) {
        try {
            return Http.request("GET", s.serverBase() + "/video/:/transcode/universal/stop?session=" + sess,
                PlexHeaders.build(s.clientId(), s.serverToken()), s.tlsMode()).code;
        } catch (Exception e) {
            return -1;
        }
    }

    private final Runnable hideNote = () -> { if (note != null) note.setVisibility(View.GONE); };

    /**
     * A step-down asked for from inside a Media3 callback (state change, segment load): run it afterwards on the UI
     * thread, and only if the same stream is still playing. stepDown releases the player; doing that inside a callback
     * is what crashed car run 12 (from the tick; fixed in 0.11.2).
     */
    private void stepDownLater(final String why) {
        if (StepDown.next(preset) == null) return; // already at the lowest: nothing to do, nothing to log
        final int g = streamGen;
        ui.post(() -> {
            if (done || player == null || !gen.isCurrent(g)) return;
            App.log.line("player", "step-down because " + why);
            stepDown();
        });
    }

    /** One step lower (design 6.3), from any rule. At the lowest preset: nothing (Review Focus 4). */
    private void stepDown() {
        Preset next = StepDown.next(preset);
        if (next == null) {
            App.log.line("player", "stalls at " + preset.label + " (lowest): no step-down");
            return;
        }
        App.log.line("player", "step-down " + preset.label + " -> " + next.label);
        stalls.qualityDropped(); // later long stalls in this title count at 5 s
        preset = next;
        startStream(positionMs());
        note.setText("Quality lowered to " + next.label);
        note.setVisibility(View.VISIBLE);
        ui.removeCallbacks(hideNote);
        ui.postDelayed(hideNote, NOTE_MS);
    }

    private void showBanner(String text) {
        banner.setText(Redact.text(text));
        banner.setVisibility(View.VISIBLE);
    }

    private void stopWithMessage(String text) {
        gen.stop();
        App.log.line("player", "stopped: " + text);
        releasePlayer(true);
        showBanner(text + "\nTap Back to return.");
        overlay.setVisibility(View.VISIBLE);
        ui.removeCallbacks(hide);
    }

    /** Ends the current stream: report stopped, stop the server's transcode, release the player. */
    private void releasePlayer(boolean reportStopped) { releasePlayer(reportStopped, true); }

    private void releasePlayer(boolean reportStopped, boolean stopOnServer) {
        if (player == null) return;
        if (reportStopped) report("stopped");
        final String sess = session;
        if (stopOnServer) net.execute(() -> stopTranscode(sess));
        if (App.focus != null) App.focus.hold("stream stopping"); // before Media3 gives up focus (radio on Back)
        if (audio != null) {
            AudioAttributes aa = player.getAudioAttributes();
            App.log.line("audio", "at stop: " + audio.summary() + " | session=" + player.getAudioSessionId()
                + " | attributes usage=" + aa.usage + " contentType=" + aa.contentType + " (focus handled by Media3)");
        }
        player.removeListener(listener);
        player.removeAnalyticsListener(analytics);
        baseMs = positionMs(); // keep the last position for -10/+30 and the exit report
        player.release();
        player = null;
    }

    // ---- overlay buttons
    @Override public void playPause() {
        if (player == null) return;
        player.setPlayWhenReady(!player.getPlayWhenReady());
        scheduleHide();
    }

    @Override public void jump(long deltaMs) {
        seekTo(positionMs() + deltaMs);
    }

    @Override public void seekTo(long ms) {
        long target = Math.max(0, durationMs > 0 ? Math.min(ms, durationMs - 5_000) : ms);
        App.log.line("player", "seek to " + target + "ms");
        startStream(target);
        scheduleHide();
    }

    /**
     * Media3's renderers with the audio clock moved by the Sync offset (car run 8: audio ahead of the picture on this
     * head unit only). The player shows each frame when this clock reaches it, so a later clock shows frames earlier.
     */
    private DefaultRenderersFactory renderers() {
        return new DefaultRenderersFactory(this) {
            @Override protected AudioSink buildAudioSink(Context c, boolean floatOutput, boolean trackPlaybackParams) {
                AudioSink sink = super.buildAudioSink(c, floatOutput, trackPlaybackParams);
                if (sink == null) return null;
                return new ForwardingAudioSink(sink) {
                    @Override public long getCurrentPositionUs(boolean sourceEnded) {
                        return SyncOffset.shiftUs(super.getCurrentPositionUs(sourceEnded), syncMs);
                    }
                };
            }
        };
    }

    @Override public void nextSync() {
        syncMs = SyncOffset.next(syncMs);
        s.setSyncMs(syncMs);
        overlay.setSyncLabel(SyncOffset.label(syncMs));
        App.log.line("player", "sync " + syncMs + "ms at " + positionMs() + "ms");
        scheduleHide();
    }

    @Override public void nextQuality() {
        Preset[] all = Preset.values();
        preset = all[(preset.ordinal() + 1) % all.length];
        App.log.line("player", "quality " + preset.label);
        startStream(positionMs());
        scheduleHide();
    }

    @Override public void back() { exit(); }

    private void exit() {
        if (done) return;
        done = true;
        gen.stop();
        App.log.line("player", "exit at " + positionMs() + "ms");
        releasePlayer(true);
        finish();
    }

    @Override protected void onPause() {
        super.onPause();
        // Back, another screen, or the car's driving restriction: stop, report, leave (GET_TASKS makes finish safe).
        if (!done) {
            App.log.line("player", "pause: leaving");
            exit();
        }
    }

    @Override protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (!done) { done = true; releasePlayer(true); }
        net.shutdown();
        super.onDestroy();
    }

    private static String enc(String v) {
        try {
            return URLEncoder.encode(v, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
