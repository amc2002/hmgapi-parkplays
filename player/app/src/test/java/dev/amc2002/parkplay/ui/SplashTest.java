package dev.amc2002.parkplay.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The start image (fresh start only) stays at least SplashTiming.MIN_MS, and never adds a wait beyond that. */
public class SplashTest {

    @Test public void quickStartWaitsOutTheRest() {
        assertEquals(700, SplashTiming.remainingMs(10_000, 10_300));
    }

    @Test public void slowStartAddsNoWait() {
        assertEquals(0, SplashTiming.remainingMs(10_000, 12_500));
    }

    @Test public void exactlyTheMinimumAddsNoWait() {
        assertEquals(0, SplashTiming.remainingMs(10_000, 11_000));
    }

    @Test public void minimumIsOneSecond() {
        assertEquals(1_000, SplashTiming.MIN_MS);
    }
}
