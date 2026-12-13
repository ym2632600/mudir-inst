package com.abdullah.mudirinst;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * آخر نتيجة اتصال، محفوظة على الجهاز. الشاشة كانت بتقول «جاري الاتصال» في كل الحالات،
 * سواء النت مقطوع أو التوكن ميت أو الرابط غلط. دلوقتي السبب بيتحفظ وبيتعرض.
 */
final class Health {
    private static final String P = "health";

    private Health() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(P, 0);
    }

    static void ok(Context c) {
        try {
            p(c).edit().putLong("okAt", System.currentTimeMillis())
                    .putString("err", "").putLong("errAt", 0L).putInt("fails", 0).apply();
        } catch (Throwable ignored) {
        }
    }

    static void fail(Context c, String why) {
        try {
            SharedPreferences s = p(c);
            s.edit().putString("err", Pure.shortErr(why))
                    .putLong("errAt", System.currentTimeMillis())
                    .putInt("fails", s.getInt("fails", 0) + 1).apply();
        } catch (Throwable ignored) {
        }
    }

    static void note(Context c, String why) {
        try {
            p(c).edit().putString("note", Pure.shortErr(why)).apply();
        } catch (Throwable ignored) {
        }
    }

    static long okAt(Context c) {
        return p(c).getLong("okAt", 0L);
    }

    static int fails(Context c) {
        return p(c).getInt("fails", 0);
    }

    static String err(Context c) {
        return p(c).getString("err", "");
    }

    /** جملة قصيرة تتكتب تحت الحالة، أو فاضية لو كل حاجة تمام. */
    static String summary(Context c) {
        try {
            String note = p(c).getString("note", "");
            String err = p(c).getString("err", "");
            long errAt = p(c).getLong("errAt", 0L);
            long okAt = p(c).getLong("okAt", 0L);
            if (!err.isEmpty()) {
                String age = errAt <= 0 ? "" : " · " + ago(System.currentTimeMillis() - errAt);
                return "آخر خطأ: " + err + age;
            }
            if (!note.isEmpty()) {
                return note;
            }
            if (okAt > 0) {
                return "آخر اتصال ناجح " + ago(System.currentTimeMillis() - okAt);
            }
            return "";
        } catch (Throwable t) {
            return "";
        }
    }

    private static String ago(long ms) {
        if (ms < 60000L) {
            return "من ثواني";
        }
        long min = ms / 60000L;
        if (min < 60) {
            return "من " + min + " دقيقة";
        }
        long h = min / 60;
        if (h < 24) {
            return "من " + h + " ساعة";
        }
        return "من " + (h / 24) + " يوم";
    }

    static void clear(Context c) {
        try {
            p(c).edit().clear().apply();
        } catch (Throwable ignored) {
        }
    }
}
