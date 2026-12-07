package dev.amc2002.parkplay.ui;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Exit on Wi-Fi offers to bring wireless Android Auto back: joining a network (NEMESIS Wi-Fi) keeps it off until the
 * head unit restarts (tester and the HMG-API Discord). 0.12.0: if Bounce Connection (lemoyneiv/hmgapi-bounce) is
 * installed, a bounce does it in ~5 s without a restart (car run 13); otherwise HMG-API's main screen, which has
 * Restart unit (a mod's app may not restart the unit itself).
 */
public class ExitChoiceTest {

    @Test public void offWifiJustExits() {
        assertEquals(0, ExitChoice.options(false, true).length);
        assertEquals(0, ExitChoice.options(false, false).length);
    }

    @Test public void onWifiWithBounceOffersAReconnect() {
        assertArrayEquals(new ExitChoice.Option[] {ExitChoice.Option.JUST_EXIT, ExitChoice.Option.BOUNCE},
            ExitChoice.options(true, true));
    }

    @Test public void onWifiWithoutBounceOffersTheHmgApiRestart() {
        assertArrayEquals(new ExitChoice.Option[] {ExitChoice.Option.JUST_EXIT, ExitChoice.Option.HMGAPI_RESTART},
            ExitChoice.options(true, false));
    }

    @Test public void wordingSaysCanNotDoes() {
        // the behaviour may change once HMG-API's own Wi-Fi works: never state it as certain
        for (boolean bounce : new boolean[] {true, false}) {
            String m = ExitChoice.message(bounce);
            assertTrue(m, m.contains("can keep wireless Android Auto off"));
        }
        assertTrue(ExitChoice.message(true).contains("Bounce Connection"));
        assertTrue(ExitChoice.message(false).contains("Restart unit"));
        assertEquals("Bring wireless Android Auto back?", ExitChoice.TITLE);
        assertEquals("Just exit", ExitChoice.label(ExitChoice.Option.JUST_EXIT));
        // car run 14 (tester's photo): on one line it ran past the button's edges; two rows fit
        assertEquals("Reconnect wireless\nAndroid Auto", ExitChoice.label(ExitChoice.Option.BOUNCE));
        assertEquals("Restart in HMG-API", ExitChoice.label(ExitChoice.Option.HMGAPI_RESTART));
    }

    @Test public void bounceIsOfferedOnlyWhenItsReceiverAnswersTheAction() {
        // 0.12.1 hardening: a Bounce update that renames or drops the action must not leave a dead Reconnect button
        assertTrue(ExitChoice.bounceUsable(true, true));
        assertFalse(ExitChoice.bounceUsable(true, false));
        assertFalse(ExitChoice.bounceUsable(false, true));
        assertFalse(ExitChoice.bounceUsable(false, false));
    }

    // car run 16 (tester's photo): the minimum height had no effect, the two rows were clipped; a fixed height on the
    // button or its bar must give way (-2 is ViewGroup.LayoutParams.WRAP_CONTENT, -1 MATCH_PARENT)
    @Test public void aFixedHeightBelowTheButtonHeightGivesWay() {
        assertEquals(-2, ExitChoice.relaxedHeight(72, ExitChoice.BUTTON_HEIGHT_PX));
        assertEquals(-2, ExitChoice.relaxedHeight(ExitChoice.BUTTON_HEIGHT_PX - 1, ExitChoice.BUTTON_HEIGHT_PX));
    }
    @Test public void otherHeightsAreKept() {
        assertEquals(-2, ExitChoice.relaxedHeight(-2, ExitChoice.BUTTON_HEIGHT_PX));
        assertEquals(-1, ExitChoice.relaxedHeight(-1, ExitChoice.BUTTON_HEIGHT_PX));
        assertEquals(0, ExitChoice.relaxedHeight(0, ExitChoice.BUTTON_HEIGHT_PX)); // a weighted child: leave it
        assertEquals(200, ExitChoice.relaxedHeight(200, ExitChoice.BUTTON_HEIGHT_PX));
    }

    @Test public void buttonsAreTallerThanTheDefaultAndFitTwoRows() {
        // car run 14: the tester asked for taller buttons; two rows of 22 sp text need about 100 px
        assertTrue(ExitChoice.BUTTON_HEIGHT_PX > Style.MIN_TOUCH_PX);
        assertTrue(ExitChoice.BUTTON_HEIGHT_PX >= 120);
        assertEquals(2, ExitChoice.BUTTON_MAX_LINES);
    }

    @Test public void opensHmgApisMainScreen() {
        // HMG-API core/app/AndroidManifest.xml: package hmgapi.app, .MainActivity with a MAIN intent filter
        assertEquals("hmgapi.app", ExitChoice.HMGAPI_PACKAGE);
        assertEquals("hmgapi.app.MainActivity", ExitChoice.HMGAPI_MAIN);
    }

    @Test public void bouncesByPackageAndAction() {
        // hmgapi-bounce v0.1.3 AndroidManifest.xml: exported .BounceReceiver whose intent filter has
        // dev.lemoyne.bounce.ACTION_BOUNCE; 0.12.1 addresses it by package + action, not by the receiver's class
        assertEquals("dev.lemoyne.bounce", ExitChoice.BOUNCE_PACKAGE);
        assertEquals("dev.lemoyne.bounce.ACTION_BOUNCE", ExitChoice.BOUNCE_ACTION);
    }
}
