package dev.amc2002.parkplay.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.Test;

public class SignOutTest {

    /** Records the calls; answers with fixed statuses or throws. */
    static final class FakeCalls implements SignOut.Calls {
        final List<String> made = new ArrayList<String>();
        int deleteCode = 204, getCode = 401;
        Exception deleteError;
        @Override public int delete(String url) throws Exception {
            made.add("DELETE " + url);
            if (deleteError != null) throw deleteError;
            return deleteCode;
        }
        @Override public int get(String url) {
            made.add("GET " + url);
            return getCode;
        }
    }

    static final class Forget implements Runnable {
        int runs;
        @Override public void run() { runs++; }
    }

    @Test public void checkStill401IsCancelled() {
        assertEquals("cancelled on plex.tv (signout HTTP 204, check HTTP 401)", SignOut.verdict(204, 401, null));
    }

    @Test public void checkStill200IsNotCancelled() {
        String v = SignOut.verdict(400, 200, null);
        assertEquals("NOT cancelled on plex.tv (signout HTTP 400, check HTTP 200)", v);
    }

    @Test public void offlineSaysNotCancelled() {
        String v = SignOut.verdict(null, null, new UnknownHostException("plex.tv"));
        assertTrue(v, v.startsWith("not cancelled on plex.tv (offline"));
    }

    @Test public void runCallsSignoutThenCheck() {
        FakeCalls c = new FakeCalls();
        String v = SignOut.run("tok", c);
        assertEquals(2, c.made.size());
        assertEquals("DELETE https://plex.tv/api/v2/users/signout", c.made.get(0));
        assertEquals("GET https://plex.tv/api/v2/user", c.made.get(1));
        assertEquals("cancelled on plex.tv (signout HTTP 204, check HTTP 401)", v);
    }

    @Test public void startForgetsAtOnceAndCallsPlexLater() throws Exception {
        FakeCalls c = new FakeCalls();
        Forget f = new Forget();
        Callable<String> later = SignOut.start("tok", c, f);
        assertEquals(1, f.runs);
        assertTrue(c.made.isEmpty());
        assertEquals("cancelled on plex.tv (signout HTTP 204, check HTTP 401)", later.call());
        assertEquals(2, c.made.size());
    }

    @Test public void localSignInForgottenEvenWhenPlexFails() throws Exception {
        FakeCalls c = new FakeCalls();
        c.deleteError = new IOException("connection reset");
        Forget f = new Forget();
        Callable<String> later = SignOut.start("tok", c, f);
        assertEquals(1, f.runs);
        String v = later.call();
        assertTrue(v, v.startsWith("not cancelled on plex.tv"));
    }

    @Test public void noTokenJustForgets() throws Exception {
        FakeCalls c = new FakeCalls();
        Forget f = new Forget();
        assertEquals("no sign-in to cancel", SignOut.start(null, c, f).call());
        assertTrue(c.made.isEmpty());
        assertEquals(1, f.runs);
    }
}
