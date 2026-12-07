package dev.amc2002.plexprobe.steps;

import android.content.Context;
import android.content.SharedPreferences;
import dev.amc2002.plexprobe.ProbeState;
import dev.amc2002.plexprobe.log.StepRunner;
import dev.amc2002.plexprobe.net.Http;
import dev.amc2002.plexprobe.plex.Connection;
import dev.amc2002.plexprobe.plex.Connections;
import dev.amc2002.plexprobe.plex.Pin;
import dev.amc2002.plexprobe.plex.PlexHeaders;
import dev.amc2002.plexprobe.plex.Server;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/** Spec test 3 (link-code sign-in) and the first half of test 8 (which connection the server is reached by). */
public final class SignInSteps {
    /** Shows the link code in large text on the probe screen. */
    public interface CodeDisplay { void show(String text); }

    private static final String PLEX = "https://plex.tv/api/v2";
    private static final long GIVE_UP_MS = 30 * 60 * 1000L;

    private SignInSteps() {}

    public static String clientId(Context c) {
        SharedPreferences p = ProbeState.prefs(c);
        String id = p.getString("clientId", null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            p.edit().putString("clientId", id).apply();
        }
        return id;
    }

    /** Uses the TLS mode step 2 showed working, and makes it the process default (Media3 uses it too). */
    public static Http.Mode useTls(Context c) throws Exception {
        SharedPreferences p = ProbeState.prefs(c);
        Http.Mode m = TlsChoice.pick(p.getBoolean("tlsSystemOk", false), p.getBoolean("tlsBundledOk", false));
        Http.installDefault(m, c);
        p.edit().putString("tlsMode", m.name()).apply();
        return m;
    }

    public static void signIn(final Context c, StepRunner r, final CodeDisplay display) {
        r.run("3-signin", () -> {
            Http.Mode m = useTls(c);
            Map<String, String> h = PlexHeaders.build(clientId(c), null);
            long giveUp = System.currentTimeMillis() + GIVE_UP_MS;
            int pins = 0;
            try {
                while (System.currentTimeMillis() < giveUp) {
                    Http.Response created = Http.request("POST", PLEX + "/pins", h, m);
                    if (created.code / 100 != 2) throw new IllegalStateException("create PIN: HTTP " + created.code);
                    Pin pin = Pin.parse(new JSONObject(created.body), System.currentTimeMillis());
                    pins++;
                    display.show("Go to plex.tv/link on your phone and enter   " + pin.code);
                    while (!pin.isExpired(System.currentTimeMillis()) && System.currentTimeMillis() < giveUp) {
                        Thread.sleep(2000);
                        Http.Response polled;
                        try {
                            polled = Http.request("GET", PLEX + "/pins/" + pin.id, h, m);
                        } catch (java.io.IOException e) {
                            continue; // one dropped poll on a weak signal must not end sign-in
                        }
                        if (polled.code / 100 == 4) break; // PIN gone: show a new code
                        if (polled.code / 100 != 2) continue;
                        Pin now = Pin.parse(new JSONObject(polled.body));
                        if (now.authToken != null) {
                            ProbeState.prefs(c).edit().putString("token", now.authToken).apply();
                            display.show("Signed in.");
                            return "signed in with tls=" + m + " after " + pins + " code(s)";
                        }
                    }
                }
                display.show("Sign-in timed out. Press 3 to try again.");
                throw new IllegalStateException("no code entered within 30 min (" + pins + " codes shown)");
            } catch (InterruptedException e) {
                throw new IllegalStateException("interrupted");
            }
        });
    }

    public static void servers(final Context c, StepRunner r) {
        r.run("8a-servers", () -> {
            SharedPreferences p = ProbeState.prefs(c);
            String token = p.getString("token", null);
            if (token == null) throw new IllegalStateException("not signed in: press 3 first");
            Http.Mode m = useTls(c);
            p.edit().remove("serverBase").remove("serverToken").remove("serverKind").remove("serverName").commit();
            Http.Response res = Http.request("GET", PLEX + "/resources?includeHttps=1&includeRelay=1",
                PlexHeaders.build(clientId(c), token), m);
            if (res.code / 100 != 2) throw new IllegalStateException("resources: HTTP " + res.code);
            List<Server> servers = Connections.parseResources(new JSONArray(res.body));
            for (Server s : servers) {
                if (!s.owned) continue;
                for (Connection con : Connections.rank(s.connections)) {
                    String host = "?";
                    long t0 = System.currentTimeMillis();
                    String result;
                    try {
                        host = con.local ? "lan" : new URI(con.uri).getHost();
                        Http.Response id;
                        try {
                            id = Http.request("GET", con.uri + "/identity", PlexHeaders.build(clientId(c), s.accessToken), m);
                        } catch (javax.net.ssl.SSLException e) {
                            if (m != Http.Mode.SYSTEM) throw e;
                            // Android 4.4's own certificate store may reject the server's certificate even though
                            // plex.tv passed; retry with the bundled set and use it from now on if that works.
                            ProbeState.log.line("8a-conn", host + " system TLS failed: " + e.getMessage() + "; retrying with bundled TLS 1.2");
                            id = Http.request("GET", con.uri + "/identity", PlexHeaders.build(clientId(c), s.accessToken), Http.Mode.TLS12_BUNDLED);
                            p.edit().putBoolean("tlsSystemOk", false).commit();
                            m = useTls(c);
                        }
                        result = "HTTP " + id.code + " tls=" + m;
                        if (id.code / 100 == 2 && !p.contains("serverBase")) {
                            p.edit().putString("serverBase", con.uri).putString("serverToken", s.accessToken)
                                .putString("serverKind", con.kind()).putString("serverName", s.name).apply();
                        }
                    } catch (Exception e) {
                        result = e.getClass().getSimpleName() + ": " + e.getMessage();
                    }
                    ProbeState.log.line("8a-conn", s.name + " " + con.kind() + " " + con.protocol + " " + host + " "
                        + (System.currentTimeMillis() - t0) + "ms " + result);
                }
            }
            if (!p.contains("serverBase")) throw new IllegalStateException("no owned server answered (" + servers.size() + " servers)");
            return "using " + p.getString("serverName", "?") + " via " + p.getString("serverKind", "?");
        });
    }
}
