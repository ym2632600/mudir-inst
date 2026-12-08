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
                Toast.makeText(a, "افتح إعدادات النظام ← البطارية ← توفير الطاقة ← مدير إنست", Toast.LENGTH_LONG).show();
            }
        }
    }
}
