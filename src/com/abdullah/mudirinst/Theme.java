package com.abdullah.mudirinst;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;

/**
 * توكنز التصميم: مكان واحد لكل لون ومقاس ومسافة في التطبيق.
 *
 * <p>النظام مبني على Material 3: سطوح متدرجة، outline بدل الظل، مقياس خط من 6 أحجام،
 * وشبكة مسافات 4dp. النسب المكتوبة جانب كل لون مقاسة فعليًا (WCAG 2.1) وكلها فوق 4.5:1
 * للنص العادي.
 */
final class Theme {
    private Theme() {
    }

    // ===== سطوح =====
    static final int BG = 0xFF0A0C10;          // خلفية الشاشة
    static final int S1 = 0xFF12151B;          // كارت
    static final int S2 = 0xFF191D25;          // صف مرتفع / حقل إدخال
    static final int S3 = 0xFF222834;          // شيت / ديالوج
    static final int OUTLINE = 0xFF2A3140;     // حد 1dp
    static final int OUTLINE_SOFT = 0xFF1D232E;
    static final int SCRIM = 0xCC05070A;

    // ===== زجاج =====
    // التعبئة 6.2% أبيض والحد 7.5%، وحد علوي أفتح 19% — نفس أرقام الموك.
    static final int GLASS_FILL = 0x10FFFFFF;
    static final int GLASS_FILL_STRONG = 0x1FFFFFFF;
    static final int GLASS_RIM = 0x13FFFFFF;
    static final int GLASS_RIM_TOP = 0x30FFFFFF;
    static final int GLASS_SHEEN = 0x14FFFFFF;
    // حد مُضاء من فوق: الضوء جاي من أعلى اليمين، فالحد العلوي لامع والسفلي بيكاد يختفي
    static final int GLASS_RIM_LIT = 0x44FFFFFF;
    static final int GLASS_RIM_LOW = 0x0AFFFFFF;
    static final int GLASS_EDGE = 0x16FFFFFF;   // حرف داخلي رفيع تحت الحد العلوي
    static final int GLASS_SHADE = 0x22000000;  // ظل تلامس أسفل السطح
    static final int GLASS_SPEC = 0x1AFFFFFF;   // لمعة ناعمة من أعلى اليمين

    // ===== نص =====
    static final int INK = 0xFFECEEF2;         // 16.85 على BG · 15.74 على S1
    static final int INK2 = 0xFFA7B0BE;        // 8.94 على BG · 8.35 على S1
    static final int INK3 = 0xFF8A94A3;        // 6.38 على BG · 5.96 على S1
    static final int DISABLED = 0xFF5B6473;    // حالات معطّلة فقط

    // ===== دلالة =====
    static final int ACCENT = 0xFFFFC24B;      // 11.38 على S1
    static final int ON_ACCENT = 0xFF10120F;   // 11.72 على ACCENT
    static final int OK = 0xFF4ADE80;          // 10.49 على S1
    static final int WARN = 0xFFFBBF24;        // 10.95 على S1
    static final int DANGER = 0xFFFF7A7A;      // 7.24 على S1
    static final int DANGER_FILL = 0xFFD93A46; // نص أبيض عليه 4.52
    static final int ON_DANGER = 0xFFFFFFFF;

    // ===== شبكة المسافات (4dp) =====
    static final int SP1 = 4;
    static final int SP2 = 8;
    static final int SP3 = 12;
    static final int SP4 = 16;
    static final int SP5 = 24;
    static final int SP6 = 32;

    // ===== أنصاف الأقطار =====
    static final int R_CARD = 24;
    static final int R_ROW = 18;
    static final int R_BTN = 16;
    static final int R_SHEET = 28;
    static final int R_CHIP = 10;

    // ===== مقياس الخط =====
    static final float HEADLINE = 24f;   // عناوين الشاشات
    static final float TITLE = 20f;      // عنوان قسم
    static final float SUBTITLE = 16f;   // عنوان كارت / نص أساسي
    static final float BODY = 14f;       // نص توضيحي
    static final float META = 13f;       // بيانات صغيرة
    static final float MICRO = 12f;      // شيبس وتسميات

    // ===== حركة =====
    static final int DUR_STATE = 160;
    static final int DUR_ENTER = 220;

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    static float sp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics());
    }

    static Typeface regular(Context c) {
        return Ds.regular(c);
    }

    static Typeface bold(Context c) {
        return Ds.bold(c);
    }

    /** حالة بالعربي: (لون، عنوان) لكل معنى. */
    static int toneColor(String tone) {
        if ("ok".equals(tone)) {
            return OK;
        }
        if ("warn".equals(tone)) {
            return WARN;
        }
        if ("danger".equals(tone)) {
            return DANGER;
        }
        if ("accent".equals(tone)) {
            return ACCENT;
        }
        return INK3;
    }
}
