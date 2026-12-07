package dev.amc2002.parkplay.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;

/** The app's look: dark, cream accent, large touch targets for the 1920x720 screen. */
public final class Style {
    public static final int BG = Color.rgb(0x10, 0x10, 0x10);
    public static final int TEXT = Color.rgb(0xDC, 0xDC, 0xDC);
    public static final int ACCENT = Color.rgb(0xFF, 0xDF, 0x9E);
    public static final int DIM = Color.rgb(0x80, 0x80, 0x80);
    public static final int MIN_TOUCH_PX = 96;

    private Style() {}

    public static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    public static Button button(Context c, String label) {
        Button b = new Button(c);
        b.setText(label);
        b.setTextSize(22);
        b.setMinHeight(MIN_TOUCH_PX);
        b.setMinWidth(220);
        b.setGravity(Gravity.CENTER);
        return b;
    }

    /** A button in one of Palette's colours: white text, rounded, lighter while pressed, dimmed when disabled. */
    public static Button button(Context c, String label, int color) {
        Button b = button(c, label);
        android.graphics.drawable.StateListDrawable bg = new android.graphics.drawable.StateListDrawable();
        bg.addState(new int[] {-android.R.attr.state_enabled}, fill((color & 0x00FFFFFF) | 0x66000000));
        bg.addState(new int[] {android.R.attr.state_pressed}, fill(Palette.pressed(color)));
        bg.addState(new int[] {}, fill(color));
        b.setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(bg, 6)); // a gap between neighbours
        b.setTextColor(Color.WHITE);
        b.setPadding(24, 0, 24, 0);
        return b;
    }

    private static android.graphics.drawable.GradientDrawable fill(int color) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(10);
        return d;
    }
}
