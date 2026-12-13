package com.abdullah.mudirinst;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.PowerManager;
import android.widget.Toast;

/**
 * استثناء التطبيق من توفير الطاقة. ده أهم سبب بيوقف الخدمة على جهاز حقيقي،
 * فبنقيسه فعليًا بدل ما نفترضه، وبنفتح الإعداد الصح على طول.
 */
public class Power {

    static boolean exempt(Context c) {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    /** على أجهزة الصين فيه طبقة زيادة: "بدء تلقائي" غير استثناء الطاقة. */
    static String oemHint() {
        String m = String.valueOf(android.os.Build.MANUFACTURER);
        if (m.matches("(?i)xiaomi|redmi|poco|oppo|vivo|realme|oneplus|huawei|honor|meizu|tecno|infinix")) {
            return "فعّل \"بدء تلقائي\" للتطبيق من إعدادات " + m;
        }
        return "";
    }

    /** WakeLock قصير ومقصود: بناخده وقت الاستعلام أو التنفيذ وبنسيبه على طول. */
    static PowerManager.WakeLock hold(Context c, long ms) {
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm == null) {
                return null;
            }
            PowerManager.WakeLock wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mudir:work");
            wl.setReferenceCounted(false);
            wl.acquire(Math.max(5000L, ms));
            return wl;
        } catch (Throwable t) {
            return null;
        }
    }

    static void release(PowerManager.WakeLock wl) {
        try {
            if (wl != null && wl.isHeld()) {
                wl.release();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * «بدء تلقائي» عند الشركات الصينية. بنجرّب الشاشات المعروفة بالاسم،
     * ولو مفيش واحدة منهم اشتغلت بنرجع لصفحة التطبيق نفسها.
     */
    static void autostart(Activity a) {
        String[][] known = {
                {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
                {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"},
                {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
        };
        for (String[] c : known) {
            try {
                Intent i = new Intent();
                i.setComponent(new android.content.ComponentName(c[0], c[1]));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return;
            } catch (Throwable ignored) {
            }
        }
        try {
            a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + a.getPackageName())));
        } catch (Throwable t) {
            Toast.makeText(a, oemHint().isEmpty() ? "افتح إعدادات النظام وابحث عن بدء تلقائي" : oemHint(), Toast.LENGTH_LONG).show();
        }
    }

    static void ask(Activity a) {
        if (exempt(a)) {
            Toast.makeText(a, "التطبيق مستثنى بالفعل", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
        } catch (Exception e) {
            try {
                a.startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e2) {
                Toast.makeText(a, "افتح إعدادات النظام ← البطارية ← توفير الطاقة ← Mudir", Toast.LENGTH_LONG).show();
            }
        }
    }
}
