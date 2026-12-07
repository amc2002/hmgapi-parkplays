package dev.amc2002.parkplay.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Home stays under the sign-in screen (car run 11: the car's media screen came up whenever Home closed itself to hand
 * over to sign-in, never when the app opened straight to Home).
 */
public class HomeFlowTest {

    @Test public void nothingBeforeTheSettingIsRead() {
        assertEquals(HomeFlow.Step.WAIT, HomeFlow.next(false, false, false, false));
    }

    @Test public void noSignInOpensTheSignInScreenOnTop() {
        assertEquals(HomeFlow.Step.SIGN_IN, HomeFlow.next(true, false, false, false));
    }

    @Test public void backFromSignInWithoutSigningInClosesTheApp() {
        assertEquals(HomeFlow.Step.FINISH, HomeFlow.next(true, false, true, false));
    }

    @Test public void signedInWithNoScreenYetBuildsHome() {
        assertEquals(HomeFlow.Step.BUILD, HomeFlow.next(true, true, false, false));
        assertEquals(HomeFlow.Step.BUILD, HomeFlow.next(true, true, true, false));
    }

    @Test public void aNewSignInRebuildsHome() {
        // after Sign out and a new sign-in, the screen built for the old sign-in is not current
        assertEquals(HomeFlow.Step.BUILD, HomeFlow.next(true, true, true, false));
    }

    @Test public void signedInWithACurrentScreenRefreshes() {
        assertEquals(HomeFlow.Step.REFRESH, HomeFlow.next(true, true, false, true));
    }
}
