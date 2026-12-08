package com.abdullah.mudirinst;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.Settings;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Date;
import org.json.JSONObject;

/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes.dex */
public final class Mutation {
    static final String[] TYPES = {"download_file", "delete_file", "move_file", "uninstall_app", "set_brightness", "set_screen_timeout", "set_ringer", "set_volume"};

    static String ringerName(int i) {
        return i == 2 ? "عادي" : i == 1 ? "اهتزاز" : "صامت";
    }

    Mutation() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean isMutation(String str) {
        for (String str2 : TYPES) {
            if (str2.equals(str)) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    public static String detail(Context context, String str, JSONObject jSONObject) throws Exception {
        char c;
        if ("download_file".equals(str)) {
            String dUrl = jSONObject == null ? "" : jSONObject.optString("url", "").trim();
            String dName = jSONObject == null ? "" : jSONObject.optString("name", "").trim();
            String dSha = jSONObject == null ? "" : jSONObject.optString("sha256", "").trim();
            if (!dUrl.startsWith("https://")) {
                throw new IllegalArgumentException("الرابط لازم يبدأ بـhttps");
            }
            if (dName.isEmpty() || dName.contains("/") || dName.contains("\\")) {
                throw new IllegalArgumentException("اسم الملف مطلوب، بدون مسارات");
            }
            StringBuilder sbD = new StringBuilder("سينزل ملف من الإنترنت ويُكتب في مجلد التنزيلات:");
            sbD.append("\n\nالاسم: ").append(dName);
            sbD.append("\nمن: ").append(dUrl);
            sbD.append("\nإلى: Download/mudir-inst/").append(dName);
            sbD.append(dSha.isEmpty() ? "\n\nبدون بصمة محددة: الملف هيُكتب زي ما نزل." : "\n\nهيُتحقق من بصمة SHA-256 قبل الحفظ، ولو مش مطابقة الملف بيتمسح.");
            sbD.append("\n\nأقصى حجم: 300 م.ب");
            return sbD.toString();
        }
        str.hashCode();
        switch (str.hashCode()) {
            case -1208379046:
                if (str.equals("set_ringer")) {
                    c = 0;
                    break;
                }
                c = 65535;
                break;
            case -1122239600:
                if (str.equals("delete_file")) {
                    c = 1;
                    break;
                }
                c = 65535;
                break;
            case -1088367209:
                if (str.equals("set_volume")) {
                    c = 2;
                    break;
                }
                c = 65535;
                break;
            case -805334716:
                if (str.equals("uninstall_app")) {
                    c = 3;
                    break;
                }
                c = 65535;
                break;
            case -497702389:
                if (str.equals("set_screen_timeout")) {
                    c = 4;
                    break;
                }
                c = 65535;
                break;
            case 1068051754:
                if (str.equals("move_file")) {
                    c = 5;
                    break;
                }
                c = 65535;
                break;
            case 1951568974:
                if (str.equals("set_brightness")) {
                    c = 6;
                    break;
                }
                c = 65535;
                break;
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
                int ringerConst = ringerConst(jSONObject.optString("mode", ""));
                return "سيتغير وضع الرنين:\n\nمن: " + ringerName(((AudioManager) context.getSystemService("audio")).getRingerMode()) + "\nإلى: " + ringerName(ringerConst);
            case 1:
                File guardDir = Files.guardDir(jSONObject.optString("path", ""));
                if (guardDir.isDirectory()) {
                    throw new IllegalArgumentException("المجلدات لا تُحذف، ملف واحد فقط: " + guardDir.getAbsolutePath());
                }
                if (!guardDir.isFile()) {
                    throw new IllegalArgumentException("الملف غير موجود: " + guardDir.getAbsolutePath());
                }
                return "سيُحذف هذا الملف نهائيًا ولا يمكن التراجع:\n\n" + guardDir.getAbsolutePath() + "\n\nالحجم: " + Files.mb(guardDir.length()) + " م.ب\nآخر تعديل: " + Collector.DF.format(new Date(guardDir.lastModified()));
            case 2:
                String optString = jSONObject.optString("stream", "");
                int streamConst = streamConst(optString);
                int clampPct = clampPct(jSONObject.optInt("percent", -1));
                AudioManager audioManager = (AudioManager) context.getSystemService("audio");
                return "سيغير مستوى صوت «" + streamName(optString) + "»:\n\nمن: " + ((audioManager.getStreamVolume(streamConst) * 100) / Math.max(1, audioManager.getStreamMaxVolume(streamConst))) + "%\nإلى: " + clampPct + "%";
            case 3:
                String checkApp = checkApp(context, jSONObject.optString("package", "").trim());
                PackageManager packageManager = context.getPackageManager();
                ApplicationInfo applicationInfo = packageManager.getApplicationInfo(checkApp, 0);
                return "سيُطلب من النظام إزالة هذا التطبيق، وستظهر لك شاشة النظام للتأكيد أو الإلغاء:\n\n" + ((Object) packageManager.getApplicationLabel(applicationInfo)) + "\n" + checkApp + "\nالحجم: " + Files.mb(new File(applicationInfo.sourceDir).length()) + " م.ب";
            case 4:
                needWrite(context);
                int optInt = jSONObject.optInt("seconds", -1);
                if (optInt < 5 || optInt > 1800) {
                    throw new IllegalArgumentException("seconds must be 5..1800");
                }
                return "ستتغير مهلة قفل الشاشة:\n\nمن: " + (Settings.System.getInt(context.getContentResolver(), "screen_off_timeout", 30000) / 1000) + " ثانية\nإلى: " + optInt + " ثانية";
            case 5:
                File guardDir2 = Files.guardDir(jSONObject.optString("from", ""));
                File guardDir3 = Files.guardDir(jSONObject.optString("to", ""));
                if (guardDir2.isDirectory() || guardDir3.isDirectory()) {
                    throw new IllegalArgumentException("ملف واحد فقط، لا مجلدات");
                }
                if (!guardDir2.isFile()) {
                    throw new IllegalArgumentException("الملف غير موجود: " + guardDir2.getAbsolutePath());
                }
                if (guardDir3.exists()) {
                    throw new IllegalArgumentException("الوجهة موجودة بالفعل ولن تُستبدل: " + guardDir3.getAbsolutePath());
                }
                return "سيُنقل هذا الملف (بدون استبدال أي ملف):\n\nمن: " + guardDir2.getAbsolutePath() + "\n\nإلى: " + guardDir3.getAbsolutePath() + "\n\nالحجم: " + Files.mb(guardDir2.length()) + " م.ب";
            case 6:
                needWrite(context);
                int clampPct2 = clampPct(jSONObject.optInt("percent", -1));
                int i = (Settings.System.getInt(context.getContentResolver(), "screen_brightness", 128) * 100) / 255;
                boolean z = Settings.System.getInt(context.getContentResolver(), "screen_brightness_mode", 0) == 1;
                StringBuilder sb = new StringBuilder("سيتغير سطوع الشاشة:\n\nمن: ");
                sb.append(i);
                sb.append("%");
                sb.append(z ? " (وضع تلقائي حاليًا، سيتحول ليدوي)" : "");
                sb.append("\nإلى: ");
                sb.append(clampPct2);
                sb.append("%");
                return sb.toString();
            default:
                throw new IllegalArgumentException("unsupported");
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    public static JSONObject run(Context context, String str, JSONObject jSONObject) throws Exception {
        char c;
        if ("download_file".equals(str)) {
            return Files.downloadFile(context, jSONObject);
        }
        str.hashCode();
        switch (str.hashCode()) {
            case -1208379046:
                if (str.equals("set_ringer")) {
                    c = 0;
                    break;
                }
                c = 65535;
                break;
            case -1122239600:
                if (str.equals("delete_file")) {
                    c = 1;
                    break;
                }
                c = 65535;
                break;
            case -1088367209:
                if (str.equals("set_volume")) {
                    c = 2;
                    break;
                }
                c = 65535;
                break;
            case -805334716:
                if (str.equals("uninstall_app")) {
                    c = 3;
                    break;
                }
                c = 65535;
                break;
            case -497702389:
                if (str.equals("set_screen_timeout")) {
                    c = 4;
                    break;
                }
                c = 65535;
                break;
            case 1068051754:
                if (str.equals("move_file")) {
                    c = 5;
                    break;
                }
                c = 65535;
                break;
            case 1951568974:
                if (str.equals("set_brightness")) {
                    c = 6;
                    break;
                }
                c = 65535;
                break;
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
                int ringerConst = ringerConst(jSONObject.optString("mode", ""));
                AudioManager audioManager = (AudioManager) context.getSystemService("audio");
                audioManager.setRingerMode(ringerConst);
                return new JSONObject().put("ringer", ringerName(audioManager.getRingerMode()));
            case 1:
                File guardDir = Files.guardDir(jSONObject.optString("path", ""));
                if (!guardDir.isFile()) {
                    throw new IllegalArgumentException("file_missing");
                }
                long length = guardDir.length();
                String absolutePath = guardDir.getAbsolutePath();
                if (!guardDir.delete()) {
                    throw new IllegalStateException("delete_failed (قد يحتاج إذن الوصول لكل الملفات)");
                }
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("deleted", absolutePath);
                jSONObject2.put("freed_mb", Files.mb(length));
                jSONObject2.put("still_exists", guardDir.exists());
                return jSONObject2;
            case 2:
                int streamConst = streamConst(jSONObject.optString("stream", ""));
                int clampPct = clampPct(jSONObject.optInt("percent", -1));
                AudioManager audioManager2 = (AudioManager) context.getSystemService("audio");
                audioManager2.setStreamVolume(streamConst, Math.round((clampPct * audioManager2.getStreamMaxVolume(streamConst)) / 100.0f), 0);
                return new JSONObject().put("stream", jSONObject.optString("stream", "")).put("percent", (audioManager2.getStreamVolume(streamConst) * 100) / Math.max(1, audioManager2.getStreamMaxVolume(streamConst)));
            case 3:
                String checkApp = checkApp(context, jSONObject.optString("package", "").trim());
                Intent intent = new Intent("android.intent.action.DELETE", Uri.parse("package:" + checkApp));
                intent.addFlags(268435456);
                context.startActivity(intent);
                JSONObject jSONObject3 = new JSONObject();
                jSONObject3.put("uninstall_screen_shown", true);
                jSONObject3.put("package", checkApp);
                jSONObject3.put("note", "التأكيد النهائي من شاشة النظام");
                return jSONObject3;
            case 4:
                needWrite(context);
                int optInt = jSONObject.optInt("seconds", -1);
                if (optInt < 5 || optInt > 1800) {
                    throw new IllegalArgumentException("seconds must be 5..1800");
                }
                if (!Settings.System.putInt(context.getContentResolver(), "screen_off_timeout", optInt * 1000)) {
                    throw new IllegalStateException("write_failed");
                }
                return new JSONObject().put("screen_timeout_seconds", Settings.System.getInt(context.getContentResolver(), "screen_off_timeout", 0) / 1000);
            case 5:
                File guardDir2 = Files.guardDir(jSONObject.optString("from", ""));
                File guardDir3 = Files.guardDir(jSONObject.optString("to", ""));
                if (!guardDir2.isFile()) {
                    throw new IllegalArgumentException("source_missing");
                }
                if (guardDir3.exists()) {
                    throw new IllegalArgumentException("destination_exists");
                }
                File parentFile = guardDir3.getParentFile();
                if (parentFile != null) {
                    parentFile.mkdirs();
                }
                if (!guardDir2.renameTo(guardDir3)) {
                    copy(guardDir2, guardDir3);
                    if (!guardDir2.delete()) {
                        throw new IllegalStateException("copied_but_source_delete_failed");
                    }
                }
                JSONObject jSONObject4 = new JSONObject();
                jSONObject4.put("moved_from", guardDir2.getAbsolutePath());
                jSONObject4.put("moved_to", guardDir3.getAbsolutePath());
                jSONObject4.put("size_mb", Files.mb(guardDir3.length()));
                return jSONObject4;
            case 6:
                needWrite(context);
                int clampPct2 = clampPct(jSONObject.optInt("percent", -1));
                Settings.System.putInt(context.getContentResolver(), "screen_brightness_mode", 0);
                if (!Settings.System.putInt(context.getContentResolver(), "screen_brightness", Math.max(1, (clampPct2 * 255) / 100))) {
                    throw new IllegalStateException("write_failed");
                }
                return new JSONObject().put("brightness_percent", (Settings.System.getInt(context.getContentResolver(), "screen_brightness", 0) * 100) / 255).put("auto_mode", false);
            default:
                throw new IllegalArgumentException("unsupported");
        }
    }

    static String checkApp(Context context, String str) throws Exception {
        if (str.isEmpty()) {
            throw new IllegalArgumentException("params.package required");
        }
        String blockedReason = Policy.blockedReason(str);
        if (blockedReason != null) {
            throw new IllegalArgumentException("blocked_category: " + blockedReason);
        }
        if ((context.getPackageManager().getApplicationInfo(str, 0).flags & 1) == 0) {
            return str;
        }
        throw new IllegalArgumentException("system_app_refused");
    }

    static void needWrite(Context context) throws Exception {
        if (!Settings.System.canWrite(context)) {
            throw new IllegalStateException("write_settings_permission_needed: فعّل «تعديل إعدادات النظام» من قائمة الصلاحيات في التطبيق");
        }
    }

    static int clampPct(int i) {
        if (i < 0 || i > 100) {
            throw new IllegalArgumentException("percent must be 0..100");
        }
        return i;
    }

    static int ringerConst(String str) {
        if ("normal".equals(str)) {
            return 2;
        }
        if ("vibrate".equals(str)) {
            return 1;
        }
        if ("silent".equals(str)) {
            return 0;
        }
        throw new IllegalArgumentException("mode must be normal|vibrate|silent");
    }

    static int streamConst(String str) {
        if ("ring".equals(str)) {
            return 2;
        }
        if ("media".equals(str)) {
            return 3;
        }
        if ("notification".equals(str)) {
            return 5;
        }
        if ("alarm".equals(str)) {
            return 4;
        }
        throw new IllegalArgumentException("stream must be ring|media|notification|alarm");
    }

    static String streamName(String str) {
        str.hashCode();
        char c = 65535;
        switch (str.hashCode()) {
            case 3500592:
                if (str.equals("ring")) {
                    c = 0;
                    break;
                }
                break;
            case 92895825:
                if (str.equals("alarm")) {
                    c = 1;
                    break;
                }
                break;
            case 103772132:
                if (str.equals("media")) {
                    c = 2;
                    break;
                }
                break;
            case 595233003:
                if (str.equals("notification")) {
                    c = 3;
                    break;
                }
                break;
        }
        switch (c) {
            case 0:
                return "الرنين";
            case 1:
                return "المنبه";
            case 2:
                return "الوسائط";
            case 3:
                return "الإشعارات";
            default:
                return str;
        }
    }

    static void copy(File file, File file2) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        FileOutputStream fileOutputStream = new FileOutputStream(file2);
        byte[] bArr = new byte[65536];
        while (true) {
            int read = fileInputStream.read(bArr);
            if (read <= 0) {
                fileInputStream.close();
                fileOutputStream.close();
                return;
            }
            fileOutputStream.write(bArr, 0, read);
        }
    }
}
