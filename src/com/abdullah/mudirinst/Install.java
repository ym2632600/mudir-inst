package com.abdullah.mudirinst;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.app.PendingIntent;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * تثبيت تطبيق من رابط: تنزيل، فحص الحجم والهاش، وبعدها جلسة تثبيت رسمية بتظهر شاشتها
 * وأنت اللي بتدوس «تثبيت». مفيش تثبيت صامت هنا.
 */
final class Install {
    private static final long MAX_BYTES = 120L * 1024L * 1024L;

    private Install() {
    }

    static JSONObject run(Context context, JSONObject params) throws Exception {
        String url = params.optString("url", "");
        if (url.isEmpty()) {
            throw new IllegalArgumentException("params.url required");
        }
        if (!url.startsWith("https://")) {
            throw new IllegalArgumentException("https_only");
        }
        String want = params.optString("sha256", "").toLowerCase(Locale.US).trim();

        File dir = new File(context.getCacheDir(), "dl");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("تعذر تجهيز مساحة التنزيل");
        }
        File file = new File(dir, "install.apk");
        long size = download(url, file);
        String hash = sha256(file);
        if (!want.isEmpty() && !want.equals(hash)) {
            file.delete();
            throw new IllegalStateException("hash_mismatch: " + hash);
        }
        if (size < 4096) {
            file.delete();
            throw new IllegalStateException("الملف صغير أوي إنه يكون APK");
        }

        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int session = installer.createSession(sp);
        PackageInstaller.Session s = installer.openSession(session);
        try {
            InputStream in = new FileInputStream(file);
            OutputStream out = s.openWrite("base.apk", 0L, size);
            byte[] buf = new byte[65536];
            int n;
            long total = 0;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                total += n;
            }
            out.flush();
            s.fsync(out);
            out.close();
            in.close();
            Intent done = new Intent(context, InstallReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(context, session, done,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            s.commit(pi.getIntentSender());
            JSONObject o = new JSONObject();
            o.put("downloaded", true);
            o.put("bytes", total);
            o.put("sha256", hash);
            o.put("session", session);
            o.put("status", "بانتظار موافقة التثبيت على الشاشة");
            return o;
        } finally {
            s.close();
            file.delete();
        }
    }

    private static long download(String url, File file) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "mudir-inst");
        try {
            int code = c.getResponseCode();
            if (code != 200) {
                throw new IllegalStateException("تنزيل فشل: HTTP " + code);
            }
            long len = c.getContentLengthLong();
            if (len > MAX_BYTES) {
                throw new IllegalStateException("الملف أكبر من الحد");
            }
            InputStream in = c.getInputStream();
            FileOutputStream out = new FileOutputStream(file);
            byte[] buf = new byte[65536];
            int n;
            long total = 0;
            try {
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > MAX_BYTES) {
                        throw new IllegalStateException("الملف أكبر من الحد");
                    }
                    out.write(buf, 0, n);
                }
            } finally {
                out.close();
                in.close();
            }
            return total;
        } finally {
            c.disconnect();
        }
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        FileInputStream in = new FileInputStream(f);
        try {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        } finally {
            in.close();
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) {
            sb.append(String.format(Locale.US, "%02x", b));
        }
        return sb.toString();
    }
}
