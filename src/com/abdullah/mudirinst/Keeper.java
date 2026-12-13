package com.abdullah.mudirinst;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * الحارس: منبّه كل ربع ساعة بيطمن إن الخدمة شغالة، وبيعمل استعلام بنفسه لو الستريم ميت.
 * من غير ده، لو النظام قتل البروسيس والتطبيق مقفول، مفيش حاجة ترجّعه غير إن المستخدم يفتح الشاشة.
 */
final class Keeper {
    static final String ACTION = "com.abdullah.mudirinst.KEEP";
    private static final String P = "keep";
    private static final int REQ = 7717;

    private Keeper() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(P, 0);
    }

    static void arm(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            Intent i = new Intent(c, KeepReceiver.class);
            i.setAction(ACTION);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getBroadcast(c, REQ, i, flags);
            long when = System.currentTimeMillis() + Pure.KEEP_MS;
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
            p(c).edit().putLong("armedAt", System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {
        }
    }

    static void cancel(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            Intent i = new Intent(c, KeepReceiver.class);
            i.setAction(ACTION);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            am.cancel(PendingIntent.getBroadcast(c, REQ, i, flags));
            p(c).edit().putLong("armedAt", 0L).apply();
        } catch (Throwable ignored) {
        }
    }

    /** نبضة: بتتكتب كل مرة الخدمة تتصل أو تعمل استعلام ناجح. */
    static void beat(Context c) {
        try {
            p(c).edit().putLong("beatAt", System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {
        }
    }

    static long beatAt(Context c) {
        return p(c).getLong("beatAt", 0L);
    }

    static long armedAt(Context c) {
        return p(c).getLong("armedAt", 0L);
    }

    static boolean stale(Context c) {
        return Pure.beatStale(beatAt(c), System.currentTimeMillis());
    }
}
