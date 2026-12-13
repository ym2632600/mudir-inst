package com.abdullah.mudirinst;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.UUID;

/**
 * جدولة محلية: أمر بيتنفذ كل فترة على الجهاز نفسه، من غير ما الباكند يبعت حاجة.
 *
 * <p>الجدولة بتحترم وضع الموافقة بتاع نوع الأمر: الممنوع مش بيتنفذ، و«اسألني» بيبعت
 * إشعار بس، والباقي بيتنفذ ويتسجل في سجل التدقيق.
 */
final class Schedule {
    static final String ACTION = "com.abdullah.mudirinst.SCHED";
    private static final String CH = "sched";

    private Schedule() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sched", 0);
    }

    static JSONArray all(Context c) {
        try {
            return new JSONArray(prefs(c).getString("list", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void save(Context c, JSONArray a) {
        prefs(c).edit().putString("list", a.toString()).apply();
    }

    static String add(Context c, String type, int everyMinutes) {
        try {
            JSONArray a = all(c);
            JSONObject o = new JSONObject();
            String id = UUID.randomUUID().toString().substring(0, 8);
            o.put("id", id);
            o.put("type", type);
            o.put("every", everyMinutes);
            o.put("enabled", true);
            o.put("next", System.currentTimeMillis() + Pure.clampEvery(everyMinutes) * 60000L);
            a.put(o);
            save(c, a);
            arm(c);
            return id;
        } catch (Exception e) {
            return "";
        }
    }

    static void remove(Context c, String id) {
        JSONArray a = all(c);
        JSONArray out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !id.equals(o.optString("id"))) {
                out.put(o);
            }
        }
        save(c, out);
        arm(c);
    }

    static JSONObject find(Context c, String id) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                return o;
            }
        }
        return null;
    }

    /** يعيد تسليح كل الجدولات الشغالة، بيستخدم بعد إعادة التشغيل أو أي تعديل. */
    static void arm(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        JSONArray a = all(c);
        boolean dirty = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null || !o.optBoolean("enabled", true)) {
                continue;
            }
            int every = Pure.clampEvery(o.optInt("every", 60));
            long now = System.currentTimeMillis();
            long when = o.optLong("next", 0L);
            if (when <= now) {
                // الميعاد فات (ريبوت أو نوم طويل): بنقرّبه دقيقة بدل ما نستنى فترة كاملة.
                when = now + 60000L;
                try {
                    o.put("next", when);
                    dirty = true;
                } catch (Exception ignored) {
                }
            }
            armOne(c, am, o.optString("id"), when);
        }
        if (dirty) {
            save(c, a);
        }
    }

    /** بيثبت الميعاد الجاي على الجدولة نفسها، عشان الفترة متتزحلقش كل مرة. */
    private static void setNext(Context c, String id, long next) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                try {
                    o.put("next", next);
                } catch (Exception ignored) {
                }
            }
        }
        save(c, a);
    }

    private static void armOne(Context c, AlarmManager am, String id, long when) {
        Intent i = new Intent(c, ScheduleReceiver.class);
        i.setAction(ACTION);
        i.putExtra("id", id);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, id.hashCode(), i, flags);
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        } catch (Exception ignored) {
        }
    }

    /** بيتنادى من الريسيفر: يسجّل التنفيذ، يعيد التسليح، وبعدها يشغّل الأمر حسب وضعه. */
    static void fire(Context c, String id) {
        JSONObject o = find(c, id);
        if (o == null || !o.optBoolean("enabled", true)) {
            return;
        }
        final String type = o.optString("type");
        int every = Pure.clampEvery(o.optInt("every", 60));
        long now = System.currentTimeMillis();
        long prev = o.optLong("next", 0L);
        boolean late = Pure.catchUp(prev, now, every);
        setNext(c, id, Pure.nextAt(prev, now, every));
        arm(c);
        if (late) {
            Audit.add(c, id, type, "جدولة", "فاتت ميعادها واتنفذت أول ما الجهاز صحى");
        }
        int mode = Auto.mode(c, type);
        if (mode == Auto.BLOCK) {
            Audit.add(c, id, type, "جدولة", "اتخطى: نوعه ممنوع في الإعدادات");
            return;
        }
        if (mode == Auto.ASK) {
            Schedule.notify(c, "جدولة مستنية موافقتك: " + Collector.label(type),
                    "الأمر المجدول مش هيتنفذ لوحده في وضع «اسألني». افتح التطبيق لو عايز تشغله.");
            Audit.add(c, id, type, "جدولة", "إشعار: مستني موافقة");
            return;
        }
        if (!Auto.allow(c)) {
            Audit.add(c, id, type, "جدولة", "اتخطى: حد الأوامر في الساعة");
            return;
        }
        final boolean tell = mode == Auto.NOTIFY;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String r = dispatch(c, type, new JSONObject());
                    Audit.add(c, id, type, "جدولة", "اتنفذ");
                    if (tell) {
                        Schedule.notify(c, "إنست نفّذ: " + Collector.label(type), r);
                    }
                } catch (Exception e) {
                    Audit.add(c, id, type, "جدولة", "فشل: " + e.getMessage());
                }
            }
        }).start();
    }

    /** نفس مسار التنفيذ اللي بيستخدمه الأمر الجاي من الباكند. */
    static String dispatch(Context c, String type, JSONObject params) throws Exception {
        if ("ui_plan".equals(type) || "app_test".equals(type)) {
            return UiPlan.run(c, params).toString();
        }
        if ("install_app".equals(type)) {
            return Install.run(c, params).toString();
        }
        if (Mutation.isMutation(type)) {
            return Mutation.run(c, type, params).toString();
        }
        return Collector.run(c, type, params).toString();
    }

    private static void notify(Context c, String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (nm.getNotificationChannel(CH) == null) {
                nm.createNotificationChannel(new NotificationChannel(CH, "الجدولة",
                        NotificationManager.IMPORTANCE_DEFAULT));
            }
            Notification n = new Notification.Builder(c, CH)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .build();
            nm.notify(("sched" + title).hashCode(), n);
        } catch (Exception ignored) {
        }
    }
}
