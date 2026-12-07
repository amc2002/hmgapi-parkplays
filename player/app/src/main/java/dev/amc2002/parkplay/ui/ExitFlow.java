package dev.amc2002.parkplay.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import dev.amc2002.parkplay.App;
import dev.amc2002.parkplay.log.Errors;

/**
 * Exit, shared by Home and the sign-in code screen: on Wi-Fi it asks whether to bring wireless Android Auto back
 * (ExitChoice), then runs {@code leave}. Off Wi-Fi it just runs {@code leave}.
 */
final class ExitFlow {
    private ExitFlow() {}

    /** The Exit question on screen, if any: a second tap while it shows does nothing (no stacked dialogs, no double Bounce). */
    private static AlertDialog showing;

    static void exit(final Activity a, final String where, final Runnable leave) {
        if (showing != null && showing.isShowing()) return;
        final boolean installed = bounceInstalled(a);
        final boolean bounce = ExitChoice.bounceUsable(installed, installed && bounceReceiverFound(a));
        if (installed && !bounce) App.log.line(where, "exit: Bounce Connection is installed but nothing in it answers "
            + ExitChoice.BOUNCE_ACTION + "; offering the HMG-API restart");
        final ExitChoice.Option[] opts = ExitChoice.options(onWifi(a), bounce);
        if (opts.length == 0) {
            leave.run();
            return;
        }
        App.log.line(where, "exit: on Wi-Fi, offering " + (bounce ? "a Bounce reconnect" : "a restart in HMG-API"));
        showing = new AlertDialog.Builder(a)
            .setTitle(ExitChoice.TITLE)
            .setMessage(ExitChoice.message(bounce))
            .setNegativeButton(ExitChoice.label(opts[0]), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { leave.run(); }
            })
            .setPositiveButton(ExitChoice.label(opts[1]), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    if (opts[1] == ExitChoice.Option.BOUNCE) bounce(a, where);
                    else openHmgApi(a, where);
                    leave.run();
                }
            })
            .setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override public void onDismiss(DialogInterface d) { showing = null; }
            })
            .show();
        tallButton(showing.getButton(AlertDialog.BUTTON_NEGATIVE));
        tallButton(showing.getButton(AlertDialog.BUTTON_POSITIVE));
    }

    /**
     * Car run 14: taller buttons, and a two-row label stays inside its button. Car run 16: a minimum height alone did
     * nothing on the head unit, so the button's own height is set, a fixed height on up to three parents (the button
     * bar and its panels) gives way, and the heights the dialog actually lays out are logged.
     */
    private static void tallButton(final android.widget.Button b) {
        if (b == null) return;
        b.setMinHeight(ExitChoice.BUTTON_HEIGHT_PX);
        b.setMinimumHeight(ExitChoice.BUTTON_HEIGHT_PX);
        b.setSingleLine(false);
        b.setMaxLines(ExitChoice.BUTTON_MAX_LINES);
        b.setGravity(android.view.Gravity.CENTER);
        android.view.ViewGroup.LayoutParams lp = b.getLayoutParams();
        if (lp != null) {
            lp.height = ExitChoice.BUTTON_HEIGHT_PX;
            b.setLayoutParams(lp);
        }
        android.view.ViewParent p = b.getParent();
        for (int i = 0; i < 3 && p instanceof android.view.View; i++, p = p.getParent()) {
            android.view.View v = (android.view.View) p;
            android.view.ViewGroup.LayoutParams plp = v.getLayoutParams();
            if (plp != null) {
                int h = ExitChoice.relaxedHeight(plp.height, ExitChoice.BUTTON_HEIGHT_PX);
                if (h != plp.height) {
                    plp.height = h;
                    v.setLayoutParams(plp);
                }
            }
        }
        b.post(new Runnable() {
            @Override public void run() {
                android.view.ViewParent q = b.getParent();
                int parent = q instanceof android.view.View ? ((android.view.View) q).getHeight() : -1;
                App.log.line("exit", "dialog button \"" + b.getText().toString().replace('\n', '/') + "\" laid out at "
                    + b.getHeight() + " px (asked " + ExitChoice.BUTTON_HEIGHT_PX + "), its bar " + parent + " px");
            }
        });
    }

    static boolean onWifi(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
            return n != null && n.isConnected() && n.getType() == ConnectivityManager.TYPE_WIFI;
        } catch (Exception e) {
            App.log.line("exit", "Wi-Fi state: " + Errors.describe(e));
            return false;
        }
    }

    static boolean bounceInstalled(Context c) {
        try {
            c.getPackageManager().getPackageInfo(ExitChoice.BOUNCE_PACKAGE, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Bounce's request, addressed by package and action, not by receiver class (0.12.1): a Bounce update that renames
     * its receiver still gets it. FLAG_INCLUDE_STOPPED_PACKAGES also reaches a Bounce that has not run since install.
     */
    private static Intent bounceIntent() {
        return new Intent(ExitChoice.BOUNCE_ACTION)
            .setPackage(ExitChoice.BOUNCE_PACKAGE)
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
    }

    /** Whether a receiver in Bounce's package answers the action (Bounce 0.1.3: BounceReceiver's intent filter). */
    static boolean bounceReceiverFound(Context c) {
        try {
            java.util.List<?> r = c.getPackageManager().queryBroadcastReceivers(bounceIntent(), 0);
            return r != null && !r.isEmpty();
        } catch (Exception e) {
            App.log.line("exit", "Bounce receiver check: " + Errors.describe(e));
            return false;
        }
    }

    /** Asks Bounce Connection for a bounce. */
    private static void bounce(Context c, String where) {
        try {
            c.sendBroadcast(bounceIntent());
            App.log.line(where, "exit: asked Bounce Connection to reconnect");
        } catch (Exception e) {
            App.log.line(where, "exit: Bounce request failed: " + Errors.describe(e));
        }
    }

    /** HMG-API's main screen in its own task (so ParkPlays' exit does not close it). */
    private static void openHmgApi(Context c, String where) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN)
                .setClassName(ExitChoice.HMGAPI_PACKAGE, ExitChoice.HMGAPI_MAIN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            App.log.line(where, "exit: opened HMG-API for a restart");
        } catch (Exception e) {
            App.log.line(where, "exit: could not open HMG-API: " + Errors.describe(e));
        }
    }
}
