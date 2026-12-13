package com.abdullah.mudirinst;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.List;

/**
 * ملف تشخيص بضغطة: نسخة التطبيق، وحالة الاتصال وآخر خطأ، والصلاحيات،
 * وآخر سطور التدقيق والجلسات والكراش. الهدف إن المشكلة تتبعت في ملف واحد بدل وصف بالكلام.
 */
final class Diag {
    private Diag() {
    }

    static String text(Activity a) {
        StringBuilder sb = new StringBuilder();
        sb.append("mudir · تشخيص\n");
        try {
            sb.append("النسخة: ").append(a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName)
                    .append(" (").append(a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode).append(")\n");
        } catch (Throwable ignored) {
        }
        sb.append("أندرويد: ").append(Build.VERSION.RELEASE).append(" · SDK ").append(Build.VERSION.SDK_INT).append('\n');
        sb.append("الجهاز: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append("مربوط: ").append(Pair.linked(a) ? "أيوه" : "لأ")
                .append(Pair.linked(a) ? (Pair.keyMode(a) ? " (بمفتاح)" : " (بالكود)") : "").append('\n');
        sb.append("الاستماع: ").append(Tasks.enabled(a) ? "شغال" : "موقوف").append('\n');
        sb.append("متصل دلوقتي: ").append(WatcherService.connected ? "أيوه" : "لأ").append('\n');
        sb.append("آخر نبضة: ").append(Keeper.beatAt(a) <= 0 ? "مفيش" : ago(System.currentTimeMillis() - Keeper.beatAt(a))).append('\n');
        sb.append("آخر اتصال ناجح: ").append(Health.okAt(a) <= 0 ? "مفيش" : ago(System.currentTimeMillis() - Health.okAt(a))).append('\n');
        sb.append("مرات فشل متتالية: ").append(Health.fails(a)).append('\n');
        sb.append("آخر خطأ: ").append(Health.err(a).isEmpty() ? "مفيش" : Health.err(a)).append('\n');
        sb.append("فرق وقت السيرفر: ").append(Clock.offset(a)).append(" مللي\n");
        sb.append("الإشعارات: ").append(Notif.blocked(a) ? "مقفولة" : "مسموحة").append('\n');
        sb.append("استثناء البطارية: ").append(Power.exempt(a) ? "أيوه" : "لأ").append('\n');
        sb.append("خدمة الوصول: ").append(UiService.enabled() ? "شغالة" : "واقفة").append('\n');
        sb.append("الطابور: ").append(Outbox.size(a)).append(" نتيجة مستنية\n");
        sb.append("\n== آخر 30 سطر تدقيق ==\n");
        List<String> audit = Audit.tail(a, 30);
        for (int i = audit.size() - 1; i >= 0; i--) {
            sb.append(audit.get(i)).append('\n');
        }
        sb.append("\n== آخر 30 سطر جلسات ==\n");
        List<String> sess = SessLog.read(a);
        int from = Math.max(0, sess.size() - 30);
        for (int i = from; i < sess.size(); i++) {
            sb.append(sess.get(i)).append('\n');
        }
        String crash = Crash.text(a);
        if (crash != null && !crash.trim().isEmpty()) {
            sb.append("\n== آخر كراش ==\n").append(crash).append('\n');
        }
        return sb.toString();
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
        return h < 24 ? "من " + h + " ساعة" : "من " + (h / 24) + " يوم";
    }

    static void share(Activity a) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "mudir تشخيص");
            send.putExtra(Intent.EXTRA_TEXT, text(a));
            a.startActivity(Intent.createChooser(send, "ابعث التشخيص"));
        } catch (Throwable t) {
            Safe.toast(a, "تعذر فتح المشاركة");
        }
    }
}
