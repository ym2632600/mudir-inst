package com.abdullah.mudirinst;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.StatFs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.UUID;

/**
 * قواعد أوتوماتيكية محلية: شرط على حاجة في الجهاز، ولما يتحقق بيتنفذ إجراء.
 *
 * <p>الشرط بيتقاس على الجهاز (بطارية، مساحة فاضية، واي فاي)، والإجراء إما تنبيه أو
 * تقرير جاهز. كل قاعدة ليها تهدئة ساعة عشان ما تزعجكش في حلقة.
 */
final class Rules {
    static final String CH = "rules";
    private static final long COOLDOWN_MS = 3600000L;

    private Rules() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("rules", 0);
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

    static void add(Context c, String metric, String op, int threshold, String action) {
        try {
            JSONArray a = all(c);
            JSONObject o = new JSONObject();
            o.put("id", UUID.randomUUID().toString().substring(0, 8));
            o.put("metric", metric);
            o.put("op", op);
            o.put("value", threshold);
            o.put("action", action);
            o.put("last", 0);
            a.put(o);
            save(c, a);
        } catch (Exception ignored) {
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
    }

    static String metricLabel(String metric) {
        if ("storage".equals(metric)) {
            return "المساحة الفاضية";
        }
        if ("wifi".equals(metric)) {
            return "الواي فاي";
        }
        return "البطارية";
    }

    static String actionLabel(String action) {
        if ("battery".equals(action)) {
            return "تقرير البطارية";
        }
        if ("storage".equals(action)) {
            return "تقرير المساحة";
        }
        if ("apps".equals(action)) {
            return "فحص التطبيقات";
        }
        return "تنبيه بس";
    }

    static String describe(JSONObject o) {
        String metric = o.optString("metric");
        String op = o.optString("op");
        int v = o.optInt("value");
        String cond;
        if ("wifi".equals(metric)) {
            cond = "wifi".equals(op) ? "لما الواي فاي يوصل" : "لما الواي فاي يقطع";
        } else {
            cond = metricLabel(metric) + (op.equals("gt") ? " أعلى من " : " أقل من ") + v + (metric.equals("storage") ? "%" : "%");
        }
        return cond + " · " + actionLabel(o.optString("action"));
    }

    private static double metric(Context c, String metric) {
        if ("storage".equals(metric)) {
            try {
                StatFs s = new StatFs(c.getFilesDir().getAbsolutePath());
                long total = s.getBlockCountLong() * s.getBlockSizeLong();
                long free = s.getAvailableBlocksLong() * s.getBlockSizeLong();
                return total <= 0 ? 0 : (free * 100.0 / total);
            } catch (Exception e) {
                return 0;
            }
        }
        if ("wifi".equals(metric)) {
            try {
                Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                Object cm = c.getSystemService(Context.CONNECTIVITY_SERVICE);
                android.net.NetworkInfo ni = ((android.net.ConnectivityManager) cm).getActiveNetworkInfo();
                return ni != null && ni.getType() == android.net.ConnectivityManager.TYPE_WIFI && ni.isConnected() ? 1 : 0;
            } catch (Exception e) {
                return 0;
            }
        }
        try {
            Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b == null) {
                return 0;
            }
            int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            return scale > 0 ? (level * 100.0 / scale) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static boolean matches(Context c, JSONObject o) {
        String metric = o.optString("metric");
        String op = o.optString("op");
        double v = metric(c, metric);
        if ("wifi".equals(metric)) {
            boolean want = "wifi".equals(op);
            return want == (v > 0.5);
        }
        if ("gt".equals(op)) {
            return v > o.optInt("value");
        }
        return v < o.optInt("value");
    }

    /** بيتنادى من حلقة الاستماع: بيقيّم كل القواعد ويشغّل اللي اتحقق. */
    static void evaluate(Context c) {
        JSONArray a = all(c);
        long now = System.currentTimeMillis();
        for (int i = 0; i < a.length(); i++) {
            final JSONObject o = a.optJSONObject(i);
            if (o == null) {
                continue;
            }
            if (now - o.optLong("last", 0L) < COOLDOWN_MS) {
                continue;
            }
            if (!matches(c, o)) {
                continue;
            }
            try {
                o.put("last", now);
                save(c, a);
            } catch (Exception ignored) {
            }
            final String id = o.optString("id");
            final String action = o.optString("action");
            Audit.add(c, id, "rule", "قاعدة", "اتحقق: " + describe(o));
            if ("notify".equals(action)) {
                Rules.notify(c, "قاعدة اتحققت", describe(o));
                continue;
            }
            final Context ctx = c.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String r = Schedule.dispatch(ctx, action, new JSONObject());
                        Audit.add(ctx, id, "rule", "قاعدة", "اتنفذ: " + action);
                        Rules.notify(ctx, "إنست نفّذ قاعدة: " + actionLabel(action), r);
                    } catch (Exception e) {
                        Audit.add(ctx, id, "rule", "قاعدة", "فشل: " + e.getMessage());
                    }
                }
            }).start();
        }
    }

    private static void notify(Context c, String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (nm.getNotificationChannel(CH) == null) {
                nm.createNotificationChannel(new NotificationChannel(CH, "القواعد",
                        NotificationManager.IMPORTANCE_DEFAULT));
            }
            Notification n = new Notification.Builder(c, CH)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .build();
            nm.notify(("rule" + title + body).hashCode(), n);
        } catch (Exception ignored) {
        }
    }
}
