package dev.amc2002.plexprobe.steps;

import dev.amc2002.plexprobe.net.Http;

/** Which TLS mode sign-in and playback use, from step 2's results. */
public final class TlsChoice {
    private TlsChoice() {}

    public static Http.Mode pick(boolean systemOk, boolean bundledOk) {
        if (systemOk) return Http.Mode.SYSTEM;
        return Http.Mode.TLS12_BUNDLED;
    }
}
