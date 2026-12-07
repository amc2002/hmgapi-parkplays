package dev.amc2002.parkplay.net;

import android.content.Context;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.plex.Connection;
import dev.amc2002.parkplay.plex.Connections;
import dev.amc2002.parkplay.plex.Pin;
import dev.amc2002.parkplay.plex.PlexHeaders;
import dev.amc2002.parkplay.plex.Server;
import java.io.IOException;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Sign-in by plex.tv/link code and server choice, as proven by the probe (car runs 1-3). Runs off the UI thread. */
public final class SignIn {
    /** Shows the link code on screen. */
    public interface CodeDisplay { void show(String code); }

    static final String PLEX = "https://plex.tv/api/v2";
    static final long GIVE_UP_MS = 30 * 60 * 1000L;

    private final Context c;
    private final Settings s;
    private volatile boolean cancelled;

    public SignIn(Context c) {
        this.c = c.getApplicationContext();
        this.s = new Settings(c);
        Http.init(c);
    }

    /** Stops the code polling (the sign-in screen was closed); waitForToken then throws. */
    public void cancel() { cancelled = true; }

    /** Which TLS mode reaches plex.tv (Android's own store first, then the bundled TLS 1.2 set); throws if neither. */
    public Http.Mode chooseTls() throws Exception {
        boolean sys = reaches(Http.Mode.SYSTEM), bun = !sys && reaches(Http.Mode.TLS12_BUNDLED);
        if (!sys && !bun) throw new IOException("plex.tv not reachable");
        Http.Mode m = TlsChoice.pick(sys, bun);
        Http.installDefault(m, c);
        s.setTlsMode(m);
        App.log.line("signin", "tls=" + m);
        return m;
    }

    private boolean reaches(Http.Mode m) {
        try {
            Http.request("GET", PLEX + "/ping", Collections.<String, String>emptyMap(), m);
            return true; // any HTTP answer means the connection and TLS worked
        } catch (Exception e) {
            App.log.line("signin", "plex.tv via " + m + ": " + Errors.describe(e));
            return false;
        }
    }

    /** Shows link codes until one is entered; stores and returns the account token. */
    public String waitForToken(Http.Mode m, CodeDisplay display) throws Exception {
        Map<String, String> h = PlexHeaders.build(s.clientId(), null);
        long giveUp = System.currentTimeMillis() + GIVE_UP_MS;
        while (!cancelled && System.currentTimeMillis() < giveUp) {
            Http.Response created = Http.request("POST", PLEX + "/pins", h, m);
            if (created.code / 100 != 2) throw new IOException("create PIN: HTTP " + created.code);
            Pin pin = Pin.parse(new JSONObject(created.body), System.currentTimeMillis());
            display.show(pin.code);
            while (!cancelled && !pin.isExpired(System.currentTimeMillis()) && System.currentTimeMillis() < giveUp) {
                Thread.sleep(2000);
                Http.Response polled;
                try {
                    polled = Http.request("GET", PLEX + "/pins/" + pin.id, h, m);
                } catch (IOException e) {
                    continue; // a dropped poll on a weak signal must not end sign-in
                }
                if (polled.code / 100 == 4) break; // PIN gone: show a new code
                if (polled.code / 100 != 2) continue;
                Pin now = Pin.parse(new JSONObject(polled.body));
                if (now.authToken != null) {
                    s.setToken(now.authToken);
                    App.log.line("signin", "signed in");
                    return now.authToken;
                }
            }
        }
        if (cancelled) throw new IOException("sign-in closed");
        throw new IOException("no code entered within 30 minutes");
    }

    /** Picks the first owned server connection that answers (remote https first, relay last) and stores it. */
    public String pickServer(Http.Mode m) throws Exception {
        Http.Response res = Http.request("GET", PLEX + "/resources?includeHttps=1&includeRelay=1",
            PlexHeaders.build(s.clientId(), s.token()), m);
        if (res.code == 401) throw new SecurityException("signed out by plex.tv");
        if (res.code / 100 != 2) throw new IOException("resources: HTTP " + res.code);
        List<Server> servers = Connections.parseResources(new JSONArray(res.body));
        for (Server srv : servers) {
            if (!srv.owned) continue;
            for (Connection con : Connections.rank(srv.connections)) {
                String host = "?";
                dev.amc2002.parkplay.log.Redact.serverUrl(con.uri); // 0.14.0: never logged in the clear
                try {
                    host = con.local ? "lan" : new URI(con.uri).getHost();
                    Http.Response id;
                    try {
                        id = Http.request("GET", con.uri + "/identity", PlexHeaders.build(s.clientId(), srv.accessToken), m);
                    } catch (javax.net.ssl.SSLException e) {
                        if (m != Http.Mode.SYSTEM) throw e;
                        App.log.line("server", host + " system TLS failed: " + Errors.describe(e) + "; trying bundled TLS 1.2");
                        id = Http.request("GET", con.uri + "/identity", PlexHeaders.build(s.clientId(), srv.accessToken),
                            Http.Mode.TLS12_BUNDLED);
                        m = Http.Mode.TLS12_BUNDLED;
                        Http.installDefault(m, c);
                        s.setTlsMode(m);
                    }
                    App.log.line("server", srv.name + " " + con.kind() + " " + host + " HTTP " + id.code);
                    if (id.code / 100 == 2) {
                        s.setServer(con.uri, srv.accessToken, srv.name, con.kind());
                        return srv.name;
                    }
                } catch (Exception e) {
                    App.log.line("server", srv.name + " " + con.kind() + " " + host + " " + Errors.describe(e));
                }
            }
        }
        throw new IOException("none of your Plex servers answered (" + servers.size() + " found)");
    }
}
