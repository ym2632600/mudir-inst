package com.abdullah.mudirinst;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** نفس شكل شاشات التطبيق: خلفية غامقة، كروت، خط Tajawal. */
final class Ui {
    static final int BG = Theme.BG;
    static final int S1 = Theme.S1;
    static final int S2 = Theme.S2;
    static final int TXT = Theme.INK;
    static final int MUTED = Theme.INK3;
    static final int ACCENT = Theme.ACCENT;
    static final int GREEN = Theme.OK;
    static final int RED = Theme.DANGER;
    static final int YELLOW = Theme.WARN;

    private Ui() {
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static Typeface regular(Context c) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "Tajawal-Medium.ttf");
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    static Typeface bold(Context c) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "Tajawal-Bold.ttf");
        } catch (Exception e) {
            return Typeface.DEFAULT_BOLD;
        }
    }

    static TextView tv(Context c, String text, int size, int color, boolean bold) {
        TextView v = new TextView(c);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(bold ? bold(c) : regular(c));
        v.setTextDirection(4);
        return v;
    }

    static GradientDrawable box(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(1);
        l.setBackground(box(S1, dp(c, 16)));
        l.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, dp(c, 12));
        l.setLayoutParams(p);
        return l;
    }

    /** يختار لون نص أعلى تباين على الخلفية، فمفيش زر بنص مش مقروء. */
    static int onColor(int bg, int preferred) {
        double black = contrast(bg, 0xFF000000);
        double white = contrast(bg, 0xFFFFFFFF);
        int best = white >= black ? 0xFFFFFFFF : 0xFF000000;
        return contrast(bg, preferred) >= 4.5 ? preferred : best;
    }

    private static double contrast(int a, int b) {
        double l1 = lum(a);
        double l2 = lum(b);
        double hi = Math.max(l1, l2);
        double lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    private static double lum(int color) {
        double[] v = new double[3];
        int[] ch = {(color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF};
        for (int i = 0; i < 3; i++) {
            double x = ch[i] / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    static Button btn(Context c, String text, int bg, int fg) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextColor(onColor(bg, fg));
        b.setTextSize(16.0f);
        b.setTypeface(bold(c));
        b.setAllCaps(false);
        b.setBackground(box(bg, dp(c, 12)));
        b.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
        b.setStateListAnimator(null);
        return b;
    }
}
