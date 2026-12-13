package com.abdullah.mudirinst;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.ColorFilter;
import android.graphics.Rect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.TextUtils;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * مكوّنات الواجهة. كل الشاشات بتبني منها، فمفيش لون أو مقاس مكتوب جوه شاشة.
 */
final class Ds {
    private static Typeface regularFace;
    private static Typeface boldFace;

    private Ds() {
    }

    static synchronized Typeface regular(Context c) {
        if (regularFace == null) {
            try {
                regularFace = Typeface.createFromAsset(c.getAssets(), "Tajawal-Medium.ttf");
            } catch (Throwable e) {
                regularFace = Typeface.DEFAULT;
            }
        }
        return regularFace;
    }

    static synchronized Typeface bold(Context c) {
        if (boldFace == null) {
            try {
                boldFace = Typeface.createFromAsset(c.getAssets(), "Tajawal-Bold.ttf");
            } catch (Throwable e) {
                boldFace = Typeface.DEFAULT_BOLD;
            }
        }
        return boldFace;
    }

    // ===== أدوات =====

    static int blend(int fg, int bg, float alpha) {
        int r = Math.round(((fg >> 16) & 0xFF) * alpha + ((bg >> 16) & 0xFF) * (1 - alpha));
        int g = Math.round(((fg >> 8) & 0xFF) * alpha + ((bg >> 8) & 0xFF) * (1 - alpha));
        int b = Math.round((fg & 0xFF) * alpha + (bg & 0xFF) * (1 - alpha));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static GradientDrawable shape(int fill, int radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(Theme.dp(c, radiusDp));
        return d;
    }

    static GradientDrawable shape(int fill, int radiusDp, int strokeColor, Context c) {
        GradientDrawable d = shape(fill, radiusDp, c);
        d.setStroke(Theme.dp(c, 1), strokeColor);
        return d;
    }

    /** سطح زجاج مربوط بصاحبه: بيقرا اللي وراه من صورة الخلفية ويغبّشها. */
    static Drawable glass(View host, int radiusDp, boolean topSheen) {
        return new Glass(host, host.getContext(), radiusDp, Theme.GLASS_FILL, topSheen);
    }

    static Drawable glass(Context c, int radiusDp, boolean topSheen) {
        return new Glass(null, c, radiusDp, Theme.GLASS_FILL, topSheen);
    }

    /** نفس الزجاج بتعبئة أقوى: للحالة المختارة في الشريط السفلي. */
    static Drawable glassStrong(View host, int radiusDp) {
        return new Glass(host, host.getContext(), radiusDp, Theme.GLASS_FILL_STRONG, false);
    }

    static Drawable glassStrong(Context c, int radiusDp) {
        return new Glass(null, c, radiusDp, Theme.GLASS_FILL_STRONG, false);
    }

    /**
     * الزجاج الحقيقي: الطبقة اللي تحت هي صورة اللي ورا السطح مغبّشة ومكبّرة شوية،
     * وفوقها سماكة الزجاج (حد مُضاء من جهة الضوء، حرف داخلي، وظل تلامس).
     * مفيش أي لون جوه الزجاج: اللون كله جاي من اللي وراه.
     */
    static final class Glass extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint specPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint backPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final RectF rect = new RectF();
        private final Rect src = new Rect();
        private final Path clip = new Path();
        private final Path ring = new Path();
        private final Path ringInner = new Path();
        private final View host;
        private final float radius;
        private final float edgeInset;
        private final float shadeInset;
        private final float lensInset;
        private final int fillColor;
        private final int fillTop;
        private final int fillBottom;
        private final boolean specular;
        private int lastW;
        private int lastH;

        Glass(View host, Context c, int radiusDp, int fillColor, boolean specular) {
            this.host = host;
            this.radius = Theme.dp(c, radiusDp);
            this.fillColor = fillColor;
            this.specular = specular;
            this.edgeInset = Theme.dp(c, 1.8f);
            this.shadeInset = Theme.dp(c, 1.2f);
            this.lensInset = Theme.dp(c, 2.6f);
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(fillColor);
            this.fillTop = Math.min(255, Math.round(((fillColor >>> 24) & 0xFF) * 1.55f));
            this.fillBottom = Math.round(((fillColor >>> 24) & 0xFF) * 0.80f);
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(Math.max(1f, Theme.dp(c, 1)));
            edgePaint.setStyle(Paint.Style.STROKE);
            edgePaint.setStrokeWidth(Math.max(1f, Theme.dp(c, 0.8f)));
            shadePaint.setStyle(Paint.Style.STROKE);
            shadePaint.setStrokeWidth(Math.max(1f, Theme.dp(c, 1)));
            specPaint.setStyle(Paint.Style.FILL);
        }

        private void shaders(int w, int h) {
            if (w == lastW && h == lastH) {
                return;
            }
            lastW = w;
            lastH = h;
            fillPaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{(fillTop << 24) | 0x00FFFFFF, (fillBottom << 24) | 0x00FFFFFF},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            rimPaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{Theme.GLASS_RIM_LIT, Theme.GLASS_RIM, Theme.GLASS_RIM_LOW},
                    new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
            edgePaint.setShader(new LinearGradient(0, edgeInset, 0, h * 0.55f,
                    new int[]{Theme.GLASS_EDGE, 0x00FFFFFF},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            shadePaint.setShader(new LinearGradient(0, h * 0.55f, 0, h,
                    new int[]{0x00000000, Theme.GLASS_SHADE},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            specPaint.setShader(specular
                    ? new RadialGradient(w * 0.78f, -h * 0.10f, Math.max(w, h) * 0.92f,
                    new int[]{Theme.GLASS_SPEC, 0x00FFFFFF}, new float[]{0f, 1f}, Shader.TileMode.CLAMP)
                    : null);
        }

        /**
         * مكان السطح جوه الشاشة، وكمان هل هو جوه الجذر اللي صوّر الخلفية.
         * لازم نتأكد من ده، وإلا هنرسم صورة شاشة تانية مكان اللي ورانا.
         */
        private int[] where() {
            if (host == null) {
                return null;
            }
            View owner = Backdrop.owner();
            if (owner == null) {
                return null;
            }
            int x = host.getLeft();
            int y = host.getTop();
            boolean inside = host == owner;
            ViewParent p = host.getParent();
            while (p instanceof View) {
                View v = (View) p;
                x += v.getLeft() - v.getScrollX();
                y += v.getTop() - v.getScrollY();
                if (v == owner) {
                    inside = true;
                }
                p = v.getParent();
            }
            return inside ? new int[]{x, y} : null;
        }

        private void sample(Canvas canvas, Bitmap back, int ox, int oy, int w, int h,
                            float zoom, RectF dst) {
            float s = Backdrop.SCALE;
            float cx = (ox + w / 2f) * s;
            float cy = (oy + h / 2f) * s;
            float halfW = (w / 2f) * s / zoom;
            float halfH = (h / 2f) * s / zoom;
            int l = Math.round(Math.max(0f, cx - halfW));
            int t = Math.round(Math.max(0f, cy - halfH));
            int r = Math.round(Math.min(back.getWidth(), cx + halfW));
            int b = Math.round(Math.min(back.getHeight(), cy + halfH));
            if (r - l < 2 || b - t < 2) {
                return;
            }
            src.set(l, t, r, b);
            canvas.drawBitmap(back, src, dst, backPaint);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            int w = b.width();
            int h = b.height();
            if (w <= 0 || h <= 0) {
                return;
            }
            shaders(w, h);
            float r = Math.min(radius, Math.min(w, h) / 2f);
            canvas.save();
            canvas.translate(b.left, b.top);
            rect.set(0, 0, w, h);

            // ١. اللي ورا السطح: مغبّش ومكبّر شوية، والحرف بمكبّر أكبر في شريط ضيق
            Bitmap back = Backdrop.bitmap();
            int[] at = where();
            if (back != null && at != null) {
                RectF dst = new RectF(0, 0, w, h);
                clip.reset();
                clip.addRoundRect(rect, r, r, Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                sample(canvas, back, at[0] + b.left, at[1] + b.top, w, h, 1.035f, dst);
                float t = Math.min(lensInset, Math.min(w, h) / 4f);
                ring.reset();
                ring.addRoundRect(rect, r, r, Path.Direction.CW);
                ringInner.reset();
                ringInner.addRoundRect(new RectF(t, t, w - t, h - t),
                        Math.max(0f, r - t), Math.max(0f, r - t), Path.Direction.CW);
                ring.op(ringInner, Path.Op.DIFFERENCE);
                canvas.save();
                canvas.clipPath(ring);
                sample(canvas, back, at[0] + b.left, at[1] + b.top, w, h, 1.14f, dst);
                canvas.restore();
                canvas.restore();
            }

            // ٢. سماكة الزجاج فوق الصورة
            canvas.drawRoundRect(rect, r, r, fillPaint);
            if (specular) {
                rect.set(1, 1, w - 1, h - 1);
                canvas.drawRoundRect(rect, Math.max(0f, r - 1f), Math.max(0f, r - 1f), specPaint);
                rect.set(0, 0, w, h);
            }
            rect.set(0.5f, 0.5f, w - 0.5f, h - 0.5f);
            canvas.drawRoundRect(rect, r, r, rimPaint);
            float ei = Math.min(edgeInset, Math.min(w, h) / 3f);
            rect.set(ei, ei, w - ei, h - ei);
            canvas.drawRoundRect(rect, Math.max(0f, r - ei), Math.max(0f, r - ei), edgePaint);
            float si = Math.min(shadeInset, Math.min(w, h) / 3f);
            rect.set(si, si, w - si, h - si);
            canvas.drawRoundRect(rect, Math.max(0f, r - si), Math.max(0f, r - si), shadePaint);
            canvas.restore();
        }

        @Override
        public void getOutline(Outline outline) {
            Rect b = getBounds();
            outline.setRoundRect(b, Math.min(radius, Math.min(b.width(), b.height()) / 2f));
        }

        @Override
        public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            fillPaint.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** سطح بيستثني نفسه من صورة الخلفية: الزجاج ما يعكسش نفسه. */
    static final class GlassPane extends LinearLayout {
        GlassPane(Context c) {
            super(c);
        }
    }

    static LinearLayout glassColumn(Context c) {
        LinearLayout l = new GlassPane(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout glassRow(Context c) {
        LinearLayout l = new GlassPane(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /**
     * خلفية الشاشة: حقل رمادي محايد، ضوء رئيسي من أعلى اليمين وضوء تعبئة خافت من تحت
     * الشمال. الزجاج محتاج حاجة يتكسّر عليها، وإلا البلور مش بيبان أصلًا.
     */
    static Drawable glassField(Context c) {
        int h = c.getResources().getDisplayMetrics().heightPixels;
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF11141A, 0xFF0C0E13, 0xFF08090D});
        GradientDrawable key = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{0x00FFFFFF, 0x1FFFFFFF});
        key.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        key.setGradientCenter(0.88f, -0.02f);
        key.setGradientRadius(h * 0.78f);
        GradientDrawable fill = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{0x10FFFFFF, 0x00FFFFFF});
        fill.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        fill.setGradientCenter(0.08f, 1.04f);
        fill.setGradientRadius(h * 0.62f);
        return new LayerDrawable(new Drawable[]{base, key, fill});
    }

    static Drawable ripple(int rippleColor, Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    /** نقطة حالة: قرص صغير + هالة خفيفة حواليه، بتتلوّن حسب الحالة. */
    static View dot(Context c, int color) {
        View v = new View(c);
        v.setBackground(dotDrawable(c, color));
        return v;
    }

    static void setDotTone(View v, int color) {
        if (v != null) {
            v.setBackground(dotDrawable(v.getContext(), color));
        }
    }

    private static Drawable dotDrawable(Context c, int color) {
        GradientDrawable halo = new GradientDrawable();
        halo.setShape(GradientDrawable.OVAL);
        halo.setColor(blend(color, Theme.BG, 0.20f));
        GradientDrawable core = new GradientDrawable();
        core.setShape(GradientDrawable.OVAL);
        core.setColor(color);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{halo, core});
        int in = Theme.dp(c, 3);
        ld.setLayerInset(1, in, in, in, in);
        return ld;
    }

    static View spacer(Context c, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, Theme.dp(c, dp)));
        return v;
    }

    static View hSpacer(Context c, int dp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(Theme.dp(c, dp), 1));
        return v;
    }

    // ===== نص =====

    static TextView text(Context c, String s, float sizeSp, int color, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sizeSp);
        v.setTextColor(color);
        v.setTypeface(bold ? bold(c) : regular(c));
        v.setTextDirection(View.TEXT_DIRECTION_RTL);
        v.setLineSpacing(0f, 1.28f);
        v.setIncludeFontPadding(false);
        return v;
    }

    static TextView headline(Context c, String s) {
        TextView v = text(c, s, Theme.HEADLINE, Theme.INK, true);
        v.setLineSpacing(0f, 1.18f);
        return v;
    }

    static TextView title(Context c, String s) {
        return text(c, s, Theme.TITLE, Theme.INK, true);
    }

    static TextView subtitle(Context c, String s) {
        return text(c, s, Theme.SUBTITLE, Theme.INK, true);
    }

    static TextView body(Context c, String s) {
        return text(c, s, Theme.BODY, Theme.INK2, false);
    }

    static TextView meta(Context c, String s) {
        return text(c, s, Theme.META, Theme.INK3, false);
    }

    static TextView micro(Context c, String s) {
        return text(c, s, Theme.MICRO, Theme.INK3, true);
    }

    // ===== حاويات =====

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = glassColumn(c);
        l.setBackground(glass(l, Theme.R_CARD, true));
        l.setPadding(Theme.dp(c, 18), Theme.dp(c, 16), Theme.dp(c, 18), Theme.dp(c, 16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, Theme.dp(c, Theme.SP3));
        l.setLayoutParams(p);
        return l;
    }

    /** عنوان قسم: تسمية صغيرة هادية + عدّاد اختياري على اليسار، عشان عنوان الشاشة يفضل هو الأعلى. */
    static LinearLayout section(Context c, String label, String trailing) {
        LinearLayout l = row(c);
        TextView t = text(c, label, Theme.MICRO + 1f, Theme.INK3, true);
        t.setLetterSpacing(0.02f);
        l.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (trailing != null && !trailing.isEmpty()) {
            TextView m = micro(c, trailing);
            m.setTextColor(Theme.INK3);
            l.addView(m);
        }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(Theme.dp(c, 2), Theme.dp(c, Theme.SP4), Theme.dp(c, 2), Theme.dp(c, Theme.SP2));
        l.setLayoutParams(p);
        return l;
    }

    static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Theme.OUTLINE_SOFT);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, Theme.dp(c, 0.6f)));
        p.setMargins(Theme.dp(c, 18), 0, Theme.dp(c, 18), 0);
        v.setLayoutParams(p);
        return v;
    }

    // ===== أزرار =====

    static final int BTN_FILLED = 0;
    static final int BTN_TONAL = 1;
    static final int BTN_OUTLINED = 2;
    static final int BTN_TEXT = 3;
    static final int BTN_DANGER = 4;

    static TextView button(Context c, String label, int style) {
        int bg;
        int fg;
        int radius = Theme.R_BTN;
        switch (style) {
            case BTN_FILLED:
                bg = Theme.ACCENT;
                fg = Theme.ON_ACCENT;
                break;
            case BTN_TONAL:
                bg = Theme.GLASS_FILL_STRONG;
                fg = Theme.INK;
                break;
            case BTN_DANGER:
                bg = Theme.DANGER_FILL;
                fg = Theme.ON_DANGER;
                break;
            case BTN_TEXT:
                bg = 0x00000000;
                fg = Theme.ACCENT;
                radius = 0;
                break;
            default:
                bg = 0x00000000;
                fg = Theme.INK;
                break;
        }
        TextView b = text(c, label, Theme.BODY + 1f, fg, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Theme.dp(c, 18), 0, Theme.dp(c, 18), 0);
        Drawable base;
        if (style == BTN_TONAL) {
            // الأزرار النغمية زجاج مصنفر: مادة خفيفة واضحة على الخلفية الغامقة، مش بلاطة ولا فتحة
            base = new Glass(null, c, radius, 0x3AFFFFFF, false);
        } else if (style == BTN_OUTLINED) {
            base = shape(0x00000000, radius, Theme.OUTLINE, c);
        } else {
            base = shape(bg, radius, c);
        }
        b.setBackground(ripple(style == BTN_FILLED ? 0x33000000 : 0x24FFFFFF, base));
        b.setClickable(true);
        b.setFocusable(true);
        b.setMinHeight(Theme.dp(c, 48));
        b.setMinWidth(Theme.dp(c, 72));
        b.setSingleLine(true);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setGravity(Gravity.CENTER);
        b.setLayoutParams(new LinearLayout.LayoutParams(-2, Theme.dp(c, 48)));
        return b;
    }

    /** زر خطر في تذييل كارت: نفس مقاس كل الأزرار، نص أحمر، وعرض الكارت. */
    static TextView dangerButton(Context c, String label, int marginDp) {
        TextView b = button(c, label, BTN_OUTLINED);
        b.setTextColor(Theme.DANGER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Theme.dp(c, 48));
        p.setMargins(Theme.dp(c, marginDp), Theme.dp(c, Theme.SP2), Theme.dp(c, marginDp), Theme.dp(c, Theme.SP3));
        b.setLayoutParams(p);
        return b;
    }

    /** نفس سطح الزجاج بلمسة لون خفيفة، للحالات اللي محتاجة تنبيه من غير ما تخرج عن النظام. */
    static Drawable glassTinted(Context c, int radiusDp, int tint) {
        int r = Theme.dp(c, radiusDp);
        GradientDrawable base = new GradientDrawable();
        base.setColor(blend(tint, Theme.BG, 0.09f));
        base.setCornerRadius(r);
        base.setStroke(Math.max(1, Theme.dp(c, 1)), blend(tint, Theme.BG, 0.35f));
        return base;
    }

    /** شيبس حالة: خلفية من اللون بشفافية 14% ونص باللون الكامل. */
    static TextView chip(Context c, String label, String tone) {
        int color = Theme.toneColor(tone);
        if ("neutral".equals(tone) || "muted".equals(tone)) {
            color = Theme.INK3;
        }
        TextView v = text(c, label, Theme.MICRO, color, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Theme.dp(c, 10), Theme.dp(c, 4), Theme.dp(c, 10), Theme.dp(c, 4));
        v.setBackground(shape(blend(color, Theme.BG, ("neutral".equals(tone) || "muted".equals(tone)) ? 0.10f : 0.14f), Theme.R_CHIP, c));
        return v;
    }

    /** حقل إدخال: سطح S2 بحد 1dp، وحالة تركيز بحد بلون الـaccent. */
    static EditText field(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(Theme.INK3);
        e.setTextColor(Theme.INK);
        e.setTextSize(Theme.SUBTITLE);
        e.setTypeface(regular(c));
        // حقل زجاجي شفاف بدل بلاطة مصمتة، وله حالة تركيز واضحة: الزجاج بيفتح والحد بيولّع
        final Drawable idle = new Glass(null, c, Theme.R_ROW, 0x14FFFFFF, false);
        final LayerDrawable lit = new LayerDrawable(new Drawable[]{
                new Glass(null, c, Theme.R_ROW, 0x1FFFFFFF, false),
                shape(0x00000000, Theme.R_ROW, Theme.ACCENT, c)});
        lit.setLayerInset(1, 0, 0, 0, 0);
        e.setBackground(idle);
        e.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus ? lit : idle);
            }
        });
        e.setPadding(Theme.dp(c, Theme.SP4), Theme.dp(c, Theme.SP3),
                Theme.dp(c, Theme.SP4), Theme.dp(c, Theme.SP3));
        e.setTextDirection(View.TEXT_DIRECTION_RTL);
        e.setGravity(Gravity.TOP | Gravity.RIGHT);
        e.setLineSpacing(0f, 1.25f);
        return e;
    }

    // ===== صفوف =====

    /**
     * صف قائمة: أيقونة (اختياري) + عنوان + وصف + عنصر على الطرف.
     * ارتفاع 56dp على الأقل، والتقسيم خط رفيع منزاح.
     */
    static LinearLayout listRow(Context c, String icon, String title, String subtitle,
                                View trailing, View.OnClickListener onClick) {
        LinearLayout l = row(c);
        l.setMinimumHeight(Theme.dp(c, 56));
        l.setPadding(Theme.dp(c, 18), Theme.dp(c, Theme.SP3), Theme.dp(c, 12), Theme.dp(c, Theme.SP3));
        l.setBackground(ripple(0x1AFFFFFF, shape(0x00000000, 0, c)));
        if (icon != null) {
            android.widget.ImageView iv = new android.widget.ImageView(c);
            iv.setImageDrawable(Icons.of(c, icon, Theme.INK3, 22));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Theme.dp(c, 22), Theme.dp(c, 22));
            ip.setMarginEnd(Theme.dp(c, Theme.SP3));
            l.addView(iv, ip);
        }
        LinearLayout text = column(c);
        text.addView(subtitle == null || subtitle.isEmpty()
                ? text(c, title, Theme.SUBTITLE, Theme.INK, false)
                : text(c, title, Theme.SUBTITLE, Theme.INK, false));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = text(c, subtitle, Theme.META, Theme.INK3, false);
            s.setPadding(0, Theme.dp(c, 2), 0, 0);
            text.addView(s);
        }
        l.addView(text, new LinearLayout.LayoutParams(0, -2, 1f));
        if (trailing != null) {
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
            tp.setMarginStart(Theme.dp(c, Theme.SP2));
            l.addView(trailing, tp);
        }
        if (onClick != null) {
            l.setOnClickListener(onClick);
            l.setClickable(true);
        }
        l.setContentDescription(subtitle == null || subtitle.isEmpty() ? title : title + "، " + subtitle);
        return l;
    }

    static LinearLayout cardWithRows(Context c) {
        LinearLayout l = column(c);
        l.setBackground(shape(Theme.S1, Theme.R_CARD, Theme.OUTLINE_SOFT, c));
        l.setClipToOutline(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, Theme.dp(c, Theme.SP3));
        l.setLayoutParams(p);
        return l;
    }

    // ===== سويتش =====

    interface OnToggle {
        void onToggle(boolean on);
    }

    static LinearLayout switchRow(Context c, Ds.Toggle t, String title, String subtitle, boolean checked, OnToggle cb) {
        LinearLayout l = row(c);
        l.setMinimumHeight(Theme.dp(c, 64));
        l.setPadding(Theme.dp(c, 18), Theme.dp(c, Theme.SP3), Theme.dp(c, 18), Theme.dp(c, Theme.SP3));
        LinearLayout text = column(c);
        text.addView(text(c, title, Theme.SUBTITLE, Theme.INK, false));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = text(c, subtitle, Theme.META, Theme.INK3, false);
            s.setPadding(0, Theme.dp(c, 2), 0, 0);
            text.addView(s);
        }
        l.addView(text, new LinearLayout.LayoutParams(0, -2, 1f));
        t.setChecked(checked, false);
        t.setOnToggle(cb);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Theme.dp(c, 52), Theme.dp(c, 32));
        tp.setMarginStart(Theme.dp(c, Theme.SP3));
        l.addView(t, tp);
        final Ds.Toggle toggle = t;
        l.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggle.toggle();
            }
        });
        return l;
    }

    static LinearLayout switchRow(Context c, String title, String subtitle, boolean checked, final OnToggle cb) {
        LinearLayout l = row(c);
        l.setMinimumHeight(Theme.dp(c, 64));
        l.setPadding(Theme.dp(c, 18), Theme.dp(c, Theme.SP3), Theme.dp(c, 18), Theme.dp(c, Theme.SP3));
        LinearLayout text = column(c);
        text.addView(text(c, title, Theme.SUBTITLE, Theme.INK, false));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = text(c, subtitle, Theme.META, Theme.INK3, false);
            s.setPadding(0, Theme.dp(c, 2), 0, 0);
            text.addView(s);
        }
        l.addView(text, new LinearLayout.LayoutParams(0, -2, 1f));
        final Toggle t = new Toggle(c);
        t.setChecked(checked, false);
        t.setOnToggle(cb);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Theme.dp(c, 52), Theme.dp(c, 32));
        tp.setMarginStart(Theme.dp(c, Theme.SP3));
        l.addView(t, tp);
        l.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                t.toggle();
            }
        });
        return l;
    }

    /** سويتش Material 3: مسار 52×32، مقبض 24، حركة 160ms. */
    static final class Toggle extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float progress;
        private boolean checked;
        private OnToggle cb;
        private ValueAnimator anim;

        Toggle(Context c) {
            super(c);
            setClickable(true);
            setFocusable(true);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Theme.dp(c, 1.6f));
            border.setColor(Theme.OUTLINE);
        }

        void setOnToggle(OnToggle l) {
            cb = l;
        }

        void setChecked(boolean on, boolean animate) {
            checked = on;
            float target = on ? 1f : 0f;
            if (anim != null) {
                anim.cancel();
            }
            if (!animate) {
                progress = target;
                invalidate();
                return;
            }
            anim = ValueAnimator.ofFloat(progress, target);
            anim.setDuration(Theme.DUR_STATE);
            anim.setInterpolator(new DecelerateInterpolator(1.6f));
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator a) {
                    progress = (float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        void toggle() {
            setChecked(!checked, true);
            if (cb != null) {
                cb.onToggle(checked);
            }
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            setAlpha(enabled ? 1f : 0.45f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float r = h / 2f;
            rect.set(0, 0, w, h);
            int off = Ds.blend(Theme.S2, Theme.S1, 1f);
            int on = Theme.ACCENT;
            int trackColor = Ds.blend(on, off, progress);
            track.setColor(trackColor);
            canvas.drawRoundRect(rect, r, r, track);
            if (progress < 0.02f) {
                canvas.drawRoundRect(new RectF(0.8f, 0.8f, w - 0.8f, h - 0.8f), r, r, border);
            }
            float pad = Theme.dp(getContext(), 4);
            float d = h - pad * 2;
            float x = pad + (w - d - pad * 2) * progress;
            thumb.setColor(progress > 0.5f ? 0xFFF7F8FA : Theme.INK2);
            canvas.drawCircle(x + d / 2f, h / 2f, d / 2f, thumb);
        }
    }

    // ===== تقدم =====

    static LinearLayout progress(Context c, int done, int total) {
        LinearLayout l = column(c);
        LinearLayout head = row(c);
        TextView t = text(c, done + " من " + total, Theme.SUBTITLE, Theme.INK, true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView pct = micro(c, Math.round(done * 100f / Math.max(1, total)) + "%");
        pct.setTextColor(Theme.INK3);
        head.addView(pct);
        l.addView(head);
        final Bar bar = new Bar(c);
        bar.setProgress(total == 0 ? 0 : done / (float) total);
        if (total > 0 && done >= total) {
            bar.setColor(Theme.OK);
        }
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, Theme.dp(c, 6));
        bp.setMargins(0, Theme.dp(c, Theme.SP2), 0, 0);
        l.addView(bar, bp);
        return l;
    }

    static final class Bar extends View {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float p;

        Bar(Context c) {
            super(c);
            bg.setColor(Theme.OUTLINE_SOFT);
            fg.setColor(Theme.ACCENT);
        }

        void setProgress(float v) {
            p = Math.max(0f, Math.min(1f, v));
            invalidate();
        }

        void setColor(int color) {
            fg.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float r = getHeight() / 2f;
            canvas.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), r, r, bg);
            if (p > 0) {
                float w = getWidth() * p;
                boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
                float left = rtl ? getWidth() - w : 0f;
                canvas.drawRoundRect(new RectF(left, 0, left + w, getHeight()), r, r, fg);
            }
        }
    }

    /** حلقة عدّ تنازلي للمهام اللي بتخلص. */
    static final class Ring extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float p = 1f;

        Ring(Context c) {
            super(c);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(Theme.dp(c, 3));
            track.setColor(Theme.S2);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(Theme.dp(c, 3));
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setColor(Theme.WARN);
        }

        void setProgress(float v) {
            p = Math.max(0f, Math.min(1f, v));
            arc.setColor(p < 0.25f ? Theme.DANGER : (p < 0.5f ? Theme.WARN : Theme.ACCENT));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float inset = Theme.dp(getContext(), 3);
            RectF r = new RectF(inset, inset, getWidth() - inset, getHeight() - inset);
            canvas.drawArc(r, 0, 360, false, track);
            canvas.drawArc(r, -90, 360 * p, false, arc);
        }
    }

    // ===== حالات فارغة =====

    static LinearLayout empty(Context c, String icon, String title, String body, String action, View.OnClickListener onClick) {
        LinearLayout l = column(c);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(Theme.dp(c, 18), Theme.dp(c, Theme.SP6), Theme.dp(c, 18), Theme.dp(c, Theme.SP6));
        android.widget.ImageView iv = new android.widget.ImageView(c);
        iv.setImageDrawable(Icons.of(c, icon, Theme.OUTLINE, 40));
        l.addView(iv, new LinearLayout.LayoutParams(Theme.dp(c, 40), Theme.dp(c, 40)));
        TextView t = text(c, title, Theme.SUBTITLE, Theme.INK, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Theme.dp(c, Theme.SP3), 0, Theme.dp(c, 4));
        l.addView(t);
        TextView b = text(c, body, Theme.BODY, Theme.INK3, false);
        b.setGravity(Gravity.CENTER);
        l.addView(b);
        if (action != null) {
            TextView btn = button(c, action, BTN_TONAL);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, Theme.dp(c, 48));
            bp.setMargins(0, Theme.dp(c, Theme.SP4), 0, 0);
            btn.setLayoutParams(bp);
            btn.setOnClickListener(onClick);
            l.addView(btn);
        }
        return l;
    }

    /** غلاف بسيط بيحوّل Drawable لخلفية قابلة للـripple. */
    private static final class IconWrap extends android.graphics.drawable.Drawable {
        private final Drawable inner;

        IconWrap(Drawable inner) {
            this.inner = inner;
        }

        @Override
        public void draw(Canvas canvas) {
            int w = inner.getIntrinsicWidth();
            int h = inner.getIntrinsicHeight();
            int cx = (getBounds().width() - w) / 2;
            int cy = (getBounds().height() - h) / 2;
            inner.setBounds(cx, cy, cx + w, cy + h);
            inner.draw(canvas);
        }

        @Override
        public void setAlpha(int alpha) {
            inner.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter cf) {
            inner.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    static void setMargins(View v, int start, int top, int end, int bottom, Context c) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) lp;
            p.setMargins(Theme.dp(c, start), Theme.dp(c, top), Theme.dp(c, end), Theme.dp(c, bottom));
            v.setLayoutParams(p);
        }
    }
}
