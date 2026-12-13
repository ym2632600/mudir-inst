package com.abdullah.mudirinst;

import android.content.Context;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * جذر الشاشة اللي بيغذّي الزجاج: قبل ما يرسم، بيصوّر المحتوى اللي ورا الأسطح
 * ويغبّشه، فكل سطح زجاج بيرسم صورة حقيقية للي تحته.
 *
 * <p>التصوير محكوم: بيحصل لما الشجرة تتغيّر (تمرير أو محتوى جديد) وبفاصل صغير،
 * عشان ما يبقاش في شغل زيادة كل فريم.
 */
final class GlassRoot extends FrameLayout {
    private static final long MIN_GAP_MS = 60;
    private long last;
    private int lastSig = Integer.MIN_VALUE;
    private boolean captured;

    GlassRoot(Context c) {
        super(c);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        int sig = signature(this);
        boolean changed = !captured || sig != lastSig;
        if (changed && now - last >= MIN_GAP_MS) {
            last = now;
            lastSig = sig;
            captured = true;
            Backdrop.capture(this);
        }
        super.dispatchDraw(canvas);
    }

    /** بصمة رخيصة للشجرة: التمرير وعدد العناصر. لو اتغيرت، الصورة بقت قديمة. */
    private static int signature(View v) {
        int h = v.getScrollX() * 31 + v.getScrollY();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            h = h * 31 + g.getChildCount();
            for (int i = 0; i < g.getChildCount(); i++) {
                h = h * 31 + signature(g.getChildAt(i));
            }
        }
        return h;
    }
}
