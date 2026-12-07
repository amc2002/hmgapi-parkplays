package dev.amc2002.parkplay.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Review Focus 5: retry for 3 minutes of outage however fast the failures come; 5xx is told apart. */
public class RetryPolicyTimeTest {
    @Test public void fastFailuresRetryForThreeMinutes() {
        RetryPolicy p = new RetryPolicy();
        for (long t = 0; t < 180_000; t += 1_000) assertEquals(RetryPolicy.Decision.RETRY, p.onError(-1, t));
        assertEquals(RetryPolicy.Decision.GIVE_UP_EXHAUSTED, p.onError(-1, 180_001));
    }

    @Test public void serverErrorIsReported() {
        RetryPolicy q = new RetryPolicy();
        assertEquals(RetryPolicy.Decision.RETRY, q.onError(503, 0));
        assertTrue(q.lastWasServerError());
        q.onError(-1, 1_000);
        assertFalse(q.lastWasServerError());
    }

    @Test public void delayGrowsThenHoldsAtTenSeconds() {
        RetryPolicy d = new RetryPolicy();
        d.onError(-1, 0); assertEquals(3000, d.nextDelayMs());
        d.onError(-1, 3000); assertEquals(6000, d.nextDelayMs());
        d.onError(-1, 9000); assertEquals(10000, d.nextDelayMs());
        d.onError(-1, 19000); assertEquals(10000, d.nextDelayMs());
    }

    @Test public void playingEndsTheOutage() {
        RetryPolicy r = new RetryPolicy();
        r.onError(-1, 0);
        r.onError(-1, 3_000);
        r.onPlaying();
        assertEquals(RetryPolicy.Decision.RETRY, r.onError(-1, 500_000));
        assertEquals(3000, r.nextDelayMs());
    }

    // Final review #1: only Media3 IO errors (2000-2999) are network trouble; decoder/parser errors are not.
    @Test public void onlyIoErrorCodesAreNetwork() {
        assertTrue(RetryPolicy.isNetworkCode(2001));  // IO_NETWORK_CONNECTION_FAILED
        assertTrue(RetryPolicy.isNetworkCode(2004));  // IO_BAD_HTTP_STATUS
        assertFalse(RetryPolicy.isNetworkCode(3001)); // PARSING_CONTAINER_MALFORMED
        assertFalse(RetryPolicy.isNetworkCode(4001)); // DECODER_INIT_FAILED
        assertFalse(RetryPolicy.isNetworkCode(4002)); // DECODER_QUERY_FAILED (car run 1)
        assertFalse(RetryPolicy.isNetworkCode(1000)); // UNSPECIFIED
    }
}
