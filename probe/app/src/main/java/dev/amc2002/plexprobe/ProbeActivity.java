package dev.amc2002.plexprobe;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.amc2002.plexprobe.log.BusyGate;
import dev.amc2002.plexprobe.log.LogTarget;
import dev.amc2002.plexprobe.log.ProbeLog;
import dev.amc2002.plexprobe.log.Step;
import dev.amc2002.plexprobe.log.StepRunner;
import dev.amc2002.plexprobe.net.Http;
import dev.amc2002.plexprobe.steps.DeviceSteps;
import dev.amc2002.plexprobe.steps.SignInSteps;
import dev.amc2002.plexprobe.play.Media3Activity;
import dev.amc2002.plexprobe.play.MediaPlayerActivity;
import dev.amc2002.plexprobe.play.PlaySteps;
import dev.amc2002.plexprobe.play.TitlePickActivity;
import dev.amc2002.plexprobe.plex.Preset;
import android.content.Intent;
import hmgapi.client.HmgApi;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One screen of numbered buttons; each runs a probe step on a worker thread and shows its PASS/FAIL line. */
public class ProbeActivity extends Activity {
    /** A button's work: may run several logged sub-steps. */
    public interface Action { void run(StepRunner r); }

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    /** One step at a time: a second tap while a step runs is refused with a message, never queued. */
    private static final BusyGate GATE = new BusyGate();
    /** The probe screen now showing (a sign-in started on an old screen still shows its code on the new one). */
    private static volatile ProbeActivity current;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView header;
    private TextView big;
    private TextView output;
    private GridLayout buttons;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Http.init(this);
        buildUi();
        addAction("1 Device", r -> DeviceSteps.device(this, r));
        addAction("2 Network", r -> DeviceSteps.network(this, r));
        addAction("7 App data size", r -> DeviceSteps.dataSize(this, r));
        registerLaterSteps();
        current = this;
        if (ProbeState.log == null) openLog();
        else header.setText("Report: " + ProbeState.logFile);
    }

    @Override protected void onResume() { super.onResume(); current = this; }

    /** Every report line (already redacted) also appears on the probe screen. */
    static void showOnCurrent(String line) { ProbeActivity a = current; if (a != null) a.show(line); }

    static void showBigOnCurrent(String text) { ProbeActivity a = current; if (a != null) a.showBig(text); }

    /** Sign-in and server steps (Task 6); playback steps are added in Task 7. */
    protected void registerLaterSteps() {
        addAction("3 Sign in", r -> SignInSteps.signIn(this, r, ProbeActivity::showBigOnCurrent));
        addAction("8a Servers", r -> SignInSteps.servers(this, r));
        addScreen("4a Pick title", new Intent(this, TitlePickActivity.class));
        addAction("8b Decision", r -> PlaySteps.decision(this, r));
        addScreen("4b Media3 720p", new Intent(this, Media3Activity.class)
            .putExtra(Media3Activity.EXTRA_PRESET, Preset.P720_4000.name()).putExtra(Media3Activity.EXTRA_STEP, "4b-media3-720p"));
        addScreen("4c Media3 480p", new Intent(this, Media3Activity.class)
            .putExtra(Media3Activity.EXTRA_PRESET, Preset.P480_2500.name()).putExtra(Media3Activity.EXTRA_STEP, "4c-media3-480p"));
        addScreen("5 Built-in player 720p", new Intent(this, MediaPlayerActivity.class));
        addAction("5b Playlist fetch", r -> PlaySteps.playlist(this, r));
        addScreen("4e Media3 720p safe decoders", new Intent(this, Media3Activity.class)
            .putExtra(Media3Activity.EXTRA_PRESET, Preset.P720_4000.name()).putExtra(Media3Activity.EXTRA_STEP, "4e-media3-720p-safe")
            .putExtra(Media3Activity.EXTRA_SAFE, true));
        addScreen("4d Media3 720p 10 min safe", new Intent(this, Media3Activity.class)
            .putExtra(Media3Activity.EXTRA_PRESET, Preset.P720_4000.name()).putExtra(Media3Activity.EXTRA_STEP, "4d-media3-720p-10min-safe")
            .putExtra(Media3Activity.EXTRA_SECONDS, 600).putExtra(Media3Activity.EXTRA_SAFE, true));
    }

    /** A button that opens a screen; the screen logs its own result. */
    private void addScreen(final String label, final Intent i) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextSize(20);
        btn.setMinHeight(96);
        btn.setMinWidth(280);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (ProbeState.runner == null) { show("Report not open yet, try again in a moment."); return; }
                if (GATE.current() != null) { show("busy: " + GATE.current() + " is still running"); return; }
                show("... " + label + " (its result line appears here when the screen closes)");
                startActivity(i);
            }
        });
        buttons.addView(btn);
    }

    void showBig(final String t) {
        ui.post(() -> big.setText(t));
    }

    @Override protected void onPause() { super.onPause(); ProbeState.lifecycle("ProbeActivity", "pause"); }
    @Override protected void onDestroy() {
        ProbeState.lifecycle("ProbeActivity", "destroy");
        if (current == this) current = null;
        super.onDestroy();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(16, 16, 16));
        root.setPadding(24, 16, 24, 16);
        header = new TextView(this);
        header.setTextColor(Color.rgb(255, 223, 158));
        header.setTextSize(20);
        header.setText("Plex Probe 0.1.2: opening report...");
        root.addView(header);
        big = new TextView(this);
        big.setTextColor(Color.WHITE);
        big.setTextSize(48);
        root.addView(big);
        buttons = new GridLayout(this);
        buttons.setColumnCount(6);
        root.addView(buttons);
        ScrollView sv = new ScrollView(this);
        output = new TextView(this);
        output.setTextColor(Color.rgb(220, 220, 220));
        output.setTextSize(16);
        sv.addView(output);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    /** Adds a numbered button whose single step is logged under its label. */
    public void addStep(final String label, final Step s) {
        addAction(label, r -> r.run(label, s));
    }

    public void addAction(final String label, final Action a) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextSize(20);
        btn.setMinHeight(96);
        btn.setMinWidth(280);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { run(label, a); }
        });
        buttons.addView(btn);
    }

    private void run(final String label, final Action a) {
        if (ProbeState.runner == null) { show("Report not open yet, try again in a moment."); return; }
        if (!GATE.tryEnter(label)) { show("busy: " + GATE.current() + " is still running"); return; }
        show("... " + label);
        WORKER.execute(() -> {
            try {
                a.run(ProbeState.runner);
            } catch (Throwable t) {
                ProbeState.log.line(label, "FAIL " + t.getClass().getSimpleName() + ": " + t.getMessage());
            } finally {
                GATE.exit();
                show("done: " + label);
            }
        });
    }

    void show(final String t) {
        ui.post(() -> output.append(t + "\n"));
    }

    private void openLog() {
        WORKER.execute(() -> {
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
            // Always on the head unit: the mod's export service copies probe-*.txt to the stick's PlexProbe folder
            // every 10 s (an app may not be allowed to write to a USB stick on Android 4.4).
            boolean stick = false;
            try {
                HmgApi api = HmgApi.connect();
                if (api.available()) { List<String> usb = api.usbFolders(); stick = usb != null && !usb.isEmpty(); }
            } catch (Exception e) {
                stick = false;
            }
            File f = LogTarget.pick(null, getFilesDir(), stamp);
            try {
                f.getParentFile().mkdirs();
                ProbeState.log = new ProbeLog(new OutputStreamWriter(new FileOutputStream(f, true), "UTF-8"),
                    System::currentTimeMillis, TimeZone.getDefault());
            } catch (Exception e2) {
                final String msg = "Cannot open a report file: " + e2;
                ui.post(() -> header.setText(msg));
                return;
            }
            final boolean onStick = stick;
            ProbeState.logFile = f;
            ProbeState.runner = new StepRunner(ProbeState.log);
            ProbeState.log.setListener(ProbeActivity::showOnCurrent);
            ProbeState.log.line("start", "Plex Probe 0.1.2, report on head unit; USB PlexProbe folder " + (onStick ? "found: copied there every 10 s" : "NOT found"));
            final File shown = f;
            ui.post(() -> header.setText("Report: " + shown.getName() + (onStick ? "  (copied to the USB stick's PlexProbe folder every 10 s)" : "  (NO PlexProbe folder on a USB stick: report stays on the head unit)")));
        });
    }
}
