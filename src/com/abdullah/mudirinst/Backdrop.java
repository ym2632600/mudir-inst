package com.abdullah.mudirinst;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * خلفية الزجاج: بنصوّر اللي ورا السطح (الخلفية والمحتوى، من غير أسطح الزجاج نفسها)
 * في صورة صغيرة، ونغبّشها مرة واحدة، والزجاج بيرسم الجزء اللي تحته منها.
 *
 * <p>ده اللي بيفرق بين زجاج حقيقي و«لون شفاف + حد»: السطح بيبقى فيه صورة اللي وراه
 * مكبّرة شوية ومغبّشة، فالحواف بتتكسر زي العدسة.
 */
final class Backdrop {
    private Backdrop() {
    }

    /** نسبة التصوير: 1/5 كفاية للغبش وبيفضل سريع. */
    static final float SCALE = 0.2f;
    /** نصف قطر الغبش بوحدات الصورة الصغيرة (يعني ٤dp × 5 = 20dp على الشاشة). */
    private static final int RADIUS = 4;

    private static Bitmap source;
    private static Bitmap blurred;
    private static int[] buf;
    private static int[] tmp;
    private static View owner;

    /** آخر نسخة مغبّشة، أو null لو مفيش. */
    static Bitmap bitmap() {
        return blurred;
    }

    /** صاحب الصورة: الزجاج بيرسمها بس لو هو جوه نفس الشجرة. */
    static View owner() {
        return owner;
    }

    /** بيصوّر شجرة العرض من غير أسطح الزجاج، ويغبّش الناتج. */
    static void capture(View root) {
        int w = root.getWidth();
        int h = root.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int bw = Math.max(1, Math.round(w * SCALE));
        int bh = Math.max(1, Math.round(h * SCALE));
        if (source == null || source.getWidth() != bw || source.getHeight() != bh) {
            source = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            blurred = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            buf = new int[bw * bh];
            tmp = new int[bw * bh];
        }
        Canvas c = new Canvas(source);
        c.drawColor(0xFF000000);
        c.save();
        c.scale(SCALE, SCALE);
        Drawable bg = root.getBackground();
        if (bg != null) {
            bg.setBounds(0, 0, w, h);
            bg.draw(c);
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                paint(g.getChildAt(i), c);
            }
        }
        c.restore();

        source.getPixels(buf, 0, bw, 0, 0, bw, bh);
        System.arraycopy(buf, 0, tmp, 0, buf.length);
        for (int pass = 0; pass < 3; pass++) {
            blurLine(tmp, buf, bw, bh, true);
            blurLine(buf, tmp, bw, bh, false);
        }
        // tmp فيها الناتج النهائي
        blurred.setPixels(tmp, 0, bw, 0, 0, bw, bh);
        owner = root;
        root.invalidate();
    }

    private static void paint(View v, Canvas c) {
        if (v == null || v.getVisibility() != View.VISIBLE || v instanceof Ds.GlassPane) {
            return;
        }
        // أي حاجة خلفيتها زجاج هي سطح، فمش بتتصوّر في صورة اللي وراها
        if (v.getBackground() instanceof Ds.Glass) {
            return;
        }
        int w = v.getWidth();
        int h = v.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        c.save();
        c.translate(v.getLeft() - v.getScrollX(), v.getTop() - v.getScrollY());
        c.clipRect(0, 0, w, h);
        if (v instanceof ViewGroup) {
            Drawable bg = v.getBackground();
            if (bg != null) {
                bg.setBounds(0, 0, w, h);
                bg.draw(c);
            }
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                paint(g.getChildAt(i), c);
            }
        } else {
            v.draw(c);
        }
        c.restore();
    }

    /** غبش صندوقي بخط واحد: مجموع متحرك على الصفوف أو الأعمدة. */
    private static void blurLine(int[] in, int[] out, int w, int h, boolean horizontal) {
        int r = RADIUS;
        int len = horizontal ? w : h;
        int lines = horizontal ? h : w;
        int div = r * 2 + 1;
        for (int line = 0; line < lines; line++) {
            int base = horizontal ? line * w : line;
            int step = horizontal ? 1 : w;
            int sumA = 0, sumR = 0, sumG = 0, sumB = 0;
            for (int i = -r; i <= r; i++) {
                int idx = base + clamp(i, len - 1) * step;
                int p = in[idx];
                sumA += (p >>> 24) & 0xFF;
                sumR += (p >> 16) & 0xFF;
                sumG += (p >> 8) & 0xFF;
                sumB += p & 0xFF;
            }
            for (int i = 0; i < len; i++) {
                out[base + i * step] = ((sumA / div) << 24) | ((sumR / div) << 16)
                        | ((sumG / div) << 8) | (sumB / div);
                int addIdx = base + clamp(i + r + 1, len - 1) * step;
                int subIdx = base + clamp(i - r, len - 1) * step;
                int pa = in[addIdx];
                int ps = in[subIdx];
                sumA += ((pa >>> 24) & 0xFF) - ((ps >>> 24) & 0xFF);
                sumR += ((pa >> 16) & 0xFF) - ((ps >> 16) & 0xFF);
                sumG += ((pa >> 8) & 0xFF) - ((ps >> 8) & 0xFF);
                sumB += (pa & 0xFF) - (ps & 0xFF);
            }
        }
    }

    private static int clamp(int v, int max) {
        return v < 0 ? 0 : (v > max ? max : v);
    }
}
