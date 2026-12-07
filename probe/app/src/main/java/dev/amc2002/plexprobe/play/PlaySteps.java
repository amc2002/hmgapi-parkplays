package dev.amc2002.plexprobe.play;

import android.content.Context;
import android.content.SharedPreferences;
import dev.amc2002.plexprobe.ProbeState;
import dev.amc2002.plexprobe.log.StepRunner;
import dev.amc2002.plexprobe.net.Http;
import dev.amc2002.plexprobe.plex.PlexHeaders;
import dev.amc2002.plexprobe.plex.Preset;
import dev.amc2002.plexprobe.plex.Transcode;
import dev.amc2002.plexprobe.steps.SignInSteps;
import java.util.Map;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/** Shared server access for the playback steps, and spec test 8 part 2 (the server's transcode decision). */
public final class PlaySteps {
    private PlaySteps() {}

    public static String base(Context c) {
        String b = ProbeState.prefs(c).getString("serverBase", null);
        if (b == null) throw new IllegalStateException("no server chosen: press 8a first");
        return b;
    }

    /** Client headers with the server's own access token. */
    public static Map<String, String> serverHeaders(Context c) {
        SharedPreferences p = ProbeState.prefs(c);
        String t = p.getString("serverToken", null);
        if (t == null) throw new IllegalStateException("no server token: press 8a first");
        return PlexHeaders.build(SignInSteps.clientId(c), t);
    }

    public static String ratingKey(Context c) {
        String k = ProbeState.prefs(c).getString("ratingKey", null);
        if (k == null) throw new IllegalStateException("no title picked: press 4a first");
        return k;
    }

    public static String startUrl(Context c, Preset p, String session) {
        return Transcode.url(base(c), Transcode.START, ratingKey(c), p, session, 0, serverHeaders(c));
    }

    public static void stopTranscode(Context c, String session) {
        try {
            Http.Mode m = Http.Mode.valueOf(ProbeState.prefs(c).getString("tlsMode", "SYSTEM"));
            Http.request("GET", base(c) + "/video/:/transcode/universal/stop?session=" + session, serverHeaders(c), m);
        } catch (Exception ignored) {
            // The server ends an abandoned session on its own.
        }
    }

    /** 5b: fetch the HLS playlist the players get, without any player: proves the URL and server from the app. */
    public static void playlist(final Context c, StepRunner r) {
        r.run("5b-playlist", () -> {
            Http.Mode m = SignInSteps.useTls(c);
            String session = UUID.randomUUID().toString();
            try {
                Http.Response res = Http.request("GET", startUrl(c, Preset.P720_4000, session), serverHeaders(c), m);
                StringBuilder first = new StringBuilder();
                int n = 0;
                for (String line : res.body.split("\n")) {
                    if (line.trim().isEmpty()) continue;
                    first.append(n == 0 ? "" : " / ").append(line.trim());
                    if (++n == 4) break;
                }
                if (res.code / 100 != 2) throw new IllegalStateException("HTTP " + res.code + " in " + res.millis + "ms: " + first);
                return "HTTP " + res.code + " in " + res.millis + "ms tls=" + m + ": " + first;
            } finally {
                stopTranscode(c, session);
            }
        });
    }

    public static void decision(final Context c, StepRunner r) {
        for (final Preset p : Preset.values()) {
            r.run("8b-decision-" + p.name(), () -> {
                Http.Mode m = SignInSteps.useTls(c);
                String session = UUID.randomUUID().toString();
                Http.Response res = Http.request("GET",
                    Transcode.url(base(c), Transcode.DECISION, ratingKey(c), p, session, 0, serverHeaders(c)),
                    serverHeaders(c), m);
                if (res.code / 100 != 2) throw new IllegalStateException("decision: HTTP " + res.code);
                JSONObject mc = new JSONObject(res.body).getJSONObject("MediaContainer");
                String video = "?";
                JSONArray md = mc.optJSONArray("Metadata");
                if (md != null && md.length() > 0) {
                    JSONArray parts = md.getJSONObject(0).getJSONArray("Media").getJSONObject(0).getJSONArray("Part");
                    JSONArray streams = parts.getJSONObject(0).optJSONArray("Stream");
                    for (int i = 0; streams != null && i < streams.length(); i++) {
                        JSONObject s = streams.getJSONObject(i);
                        if (s.optInt("streamType") == 1) {
                            video = s.optString("decision", "?") + " " + s.optString("codec", "") + " "
                                + s.optString("width", "") + "x" + s.optString("height", "") + " " + s.optString("bitrate", "") + "kbps";
                        }
                    }
                }
                stopTranscode(c, session);
                return "via " + ProbeState.prefs(c).getString("serverKind", "?") + " code=" + mc.optString("generalDecisionCode")
                    + " text=" + mc.optString("generalDecisionText") + " video=" + video;
            });
        }
    }
}
