package dev.amc2002.plexprobe.steps;

import static org.junit.Assert.assertEquals;

import dev.amc2002.plexprobe.net.Http;
import org.junit.Test;

public class TlsChoiceTest {
    @Test public void systemWinsWhenBothWork() {
        assertEquals(Http.Mode.SYSTEM, TlsChoice.pick(true, true));
    }

    @Test public void bundledWhenOnlyItWorks() {
        assertEquals(Http.Mode.TLS12_BUNDLED, TlsChoice.pick(false, true));
    }

    @Test public void systemWhenOnlyItWorks() {
        assertEquals(Http.Mode.SYSTEM, TlsChoice.pick(true, false));
    }

    @Test public void bundledWhenNeitherWasShownToWork() {
        // Step 2 not run yet, or both failed: the bundled TLS 1.2 set is the better bet on Android 4.4.
        assertEquals(Http.Mode.TLS12_BUNDLED, TlsChoice.pick(false, false));
    }
}
