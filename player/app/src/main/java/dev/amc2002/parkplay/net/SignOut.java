package dev.amc2002.parkplay.net;

import dev.amc2002.parkplay.Settings;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.plex.PlexHeaders;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Sign out for real: ask plex.tv to cancel the account token (DELETE /users/signout, as python-plexapi's
 * MyPlexAccount.signout does), then check it with GET /user (401 = cancelled). The sign-in on the head unit is
 * forgotten at once, whatever plex.tv answers, so the screen can move on while the plex.tv calls run.
 */
public final class SignOut {

    /** The two plex.tv calls, as HTTP statuses (a seam for tests). */
    public interface Calls {
        int delete(String url) throws Exception;
        int get(String url) throws Exception;
    }

    private SignOut() {}

    /** One log line from what plex.tv answered. */
    public static String verdict(Integer signoutCode, Integer checkCode, Exception error) {
        if (error != null) return "not cancelled on plex.tv (offline: " + Errors.describe(error) + ")";
        String codes = "(signout HTTP " + signoutCode + ", check HTTP " + checkCode + ")";
        return checkCode != null && checkCode == 401 ? "cancelled on plex.tv " + codes : "NOT cancelled on plex.tv " + codes;
    }

    /** The plex.tv calls and their verdict. Blocks. */
    public static String run(String token, Calls calls) {
        if (token == null) return "no sign-in to cancel";
        Integer del = null, check = null;
        try {
            del = calls.delete(SignIn.PLEX + "/users/signout");
            check = calls.get(SignIn.PLEX + "/user");
            return verdict(del, check, null);
        } catch (Exception e) {
            return verdict(del, check, e);
        }
    }

    /** Forgets the sign-in now; returns the plex.tv part, to run off the UI thread. */
    public static Callable<String> start(final String token, final Calls calls, Runnable forgetLocally) {
        forgetLocally.run();
        return new Callable<String>() {
            @Override public String call() { return run(token, calls); }
        };
    }

    /** start() for this app: the token, headers and TLS choice are taken before the sign-in is forgotten. */
    public static Callable<String> start(final Settings s) {
        String token = s.token();
        final Map<String, String> h = PlexHeaders.build(s.clientId(), token);
        final Http.Mode m = s.tlsMode();
        return start(token, new Calls() {
            @Override public int delete(String url) throws Exception { return Http.request("DELETE", url, h, m).code; }
            @Override public int get(String url) throws Exception { return Http.request("GET", url, h, m).code; }
        }, new Runnable() {
            @Override public void run() { s.clear(); }
        });
    }
}
