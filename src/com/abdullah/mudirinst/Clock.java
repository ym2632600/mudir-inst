package com.abdullah.mudirinst;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * وقت السيرفر بدل ساعة التليفون. صلاحية الأمر كانت بتتقارن بساعة الجهاز،
 * فلو الساعة متقدمة شوية الأوامر تنتهي قبل ما توصل.
 */
final class Clock {
    private static final String P = "clock";
    private static long offset;
    private static boolean loaded;

    private Clock() {
    }

    private static void load(Context c) {
        if (loaded) {
            return;
        }
        try {
            offset = c.getSharedPreferences(P, 0).getLong("off", 0L);
        } catch (Throwable ignored) {
            offset = 0L;
        }
        loaded = true;
    }

    static long now(Context c) {
        try {
            load(c);
        } catch (Throwable ignored) {
        }
        return Pure.serverNow(System.currentTimeMillis(), offset);
    }

    static long offset(Context c) {
        load(c);
        return offset;
    }

    /** مرة مع كل اتصال: Firebase بيرجّع الفرق بين وقته ووقت الجهاز. */
    static void sync(Context c) {
        try {
            String raw = Net.get(c, "/.info/serverTimeOffset").trim();
            if (raw.isEmpty() || "null".equals(raw)) {
                return;
            }
            long v = (long) Double.parseDouble(raw.replace("\"", ""));
            offset = v;
            c.getSharedPreferences(P, 0).edit().putLong("off", v).apply();
        } catch (Throwable ignored) {
        }
    }
}
