package com.abdullah.mudirinst;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/**
 * الأوامر اللي اتبدأ تنفيذها ولسه مخلّصتش. كانت متعرفة على ثريد في الذاكرة،
 * فلو البروسيس مات في نص التنفيذ الأمر يفضل «منفّذ» للأبد من غير نتيجة.
 */
final class Inflight {
    private static final String P = "inflight";

    private Inflight() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences(P, 0);
    }

    private static JSONObject all(Context c) {
        try {
            return new JSONObject(p(c).getString("map", "{}"));
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    private static void save(Context c, JSONObject o) {
        try {
            p(c).edit().putString("map", o.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    static void begin(Context c, String id, String type) {
        try {
            JSONObject o = all(c);
            JSONObject e = new JSONObject();
            e.put("type", type == null ? "" : type);
            e.put("at", System.currentTimeMillis());
            o.put(id, e);
            save(c, o);
        } catch (Throwable ignored) {
        }
    }

    static void end(Context c, String id) {
        try {
            JSONObject o = all(c);
            o.remove(id);
            save(c, o);
        } catch (Throwable ignored) {
        }
    }

    /**
     * أي أمر كان شغال ولقيته لسه مسجل، يعني التطبيق اتقفل في نصه.
     * بنقفله بحالة نهائية واضحة بدل ما يفضل معلق.
     */
    static int reconcile(Context c) {
        int closed = 0;
        try {
            JSONObject o = all(c);
            if (o.length() == 0) {
                return 0;
            }
            JSONObject keep = new JSONObject();
            long now = System.currentTimeMillis();
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String id = it.next();
                JSONObject e = o.optJSONObject(id);
                String type = e == null ? "" : e.optString("type");
                long at = e == null ? 0L : e.optLong("at", 0L);
                if (now - at < 5 * 60000L) {
                    // ممكن يكون شغال دلوقتي فعلاً. منقفلوش، ونسيبه للمراجعة الجاية.
                    keep.put(id, e);
                    continue;
                }
                try {
                    Tasks.set(id, "status", "\"failed\"");
                    Tasks.set(id, "error", JSONObject.quote("التطبيق اتقفل في نص التنفيذ"));
                    closed++;
                } catch (Throwable net) {
                    JSONObject err = new JSONObject();
                    try {
                        err.put("error", "التطبيق اتقفل في نص التنفيذ");
                        Outbox.put(c, id, err);
                    } catch (Throwable ignored) {
                    }
                }
                Audit.add(c, id, type, "استعادة", "الأمر اتقفل: التطبيق اتقفل في نص التنفيذ");
                SessLog.add(c, "استعادة: أمر " + type + " كان شغال واتقفل");
            }
            save(c, keep);
        } catch (Throwable ignored) {
        }
        return closed;
    }
}
