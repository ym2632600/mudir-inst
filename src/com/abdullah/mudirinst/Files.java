package com.abdullah.mudirinst;

import android.app.AppOpsManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Process;
import android.os.UserHandle;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
final class Files {
    static final String[] DANGER = {"CAMERA", "RECORD_AUDIO", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION", "READ_CONTACTS", "WRITE_CONTACTS", "GET_ACCOUNTS", "READ_SMS", "SEND_SMS", "RECEIVE_SMS", "READ_CALL_LOG", "WRITE_CALL_LOG", "CALL_PHONE", "READ_PHONE_STATE", "READ_PHONE_NUMBERS", "ANSWER_PHONE_CALLS", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE", "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO", "POST_NOTIFICATIONS", "BODY_SENSORS", "ACTIVITY_RECOGNITION", "NEARBY_WIFI_DEVICES", "BLUETOOTH_CONNECT", "BLUETOOTH_SCAN", "ACCESS_MEDIA_LOCATION", "READ_CALENDAR", "WRITE_CALENDAR"};

    Files() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static double mb(long j) {
        return Math.round(j / 100000.0d) / 10.0d;
    }

    static String rootPath() {
        return Environment.getExternalStorageDirectory().getAbsolutePath();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static File guardDir(String str) throws Exception {
        if (str == null || str.trim().isEmpty()) {
            throw new IllegalArgumentException("path required");
        }
        File canonicalFile = Environment.getExternalStorageDirectory().getCanonicalFile();
        File canonicalFile2 = new File(str.trim()).getCanonicalFile();
        String path = canonicalFile.getPath();
        String path2 = canonicalFile2.getPath();
        if (!path2.equals(path)) {
            if (!path2.startsWith(path + "/")) {
                throw new IllegalArgumentException("outside shared storage: " + path2);
            }
        }
        return canonicalFile2;
    }

    private static boolean skipDir(File file) {
        String absolutePath = file.getAbsolutePath();
        if (!absolutePath.startsWith(rootPath() + "/Android/data")) {
            if (!absolutePath.startsWith(rootPath() + "/Android/obb")) {
                return false;
            }
        }
        return true;
    }

    static void walk(File file, long[] jArr, long[] jArr2, long j, int[] iArr) {
        File[] listFiles;
        if (System.currentTimeMillis() <= j) {
            int i = iArr[0];
            iArr[0] = i - 1;
            if (i <= 0) {
                return;
            }
            if (file.isFile()) {
                jArr[0] = jArr[0] + file.length();
                jArr2[0] = jArr2[0] + 1;
            } else {
                if (skipDir(file) || (listFiles = file.listFiles()) == null) {
                    return;
                }
                for (File file2 : listFiles) {
                    walk(file2, jArr, jArr2, j, iArr);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject storageFull(Context context) throws Exception {
        JSONObject storage = Collector.storage();
        boolean z = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager();
        storage.put("all_files_access", z);
        File[] listFiles = Environment.getExternalStorageDirectory().listFiles();
        ArrayList arrayList = new ArrayList();
        long currentTimeMillis = System.currentTimeMillis() + 25000;
        if (listFiles != null) {
            for (File file : listFiles) {
                if (System.currentTimeMillis() > currentTimeMillis) {
                    break;
                }
                long[] jArr = new long[1];
                long[] jArr2 = new long[1];
                walk(file, jArr, jArr2, currentTimeMillis, new int[]{200000});
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("name", file.getName());
                jSONObject.put("dir", file.isDirectory());
                jSONObject.put("size_mb", mb(jArr[0]));
                jSONObject.put("files", jArr2[0]);
                arrayList.add(jSONObject);
            }
        }
        arrayList.sort(new Comparator() { // from class: com.abdullah.mudirinst.Files$$ExternalSyntheticLambda3
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Double.compare(((JSONObject) obj2).optDouble("size_mb"), ((JSONObject) obj).optDouble("size_mb"));
                return compare;
            }
        });
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < Math.min(15, arrayList.size()); i++) {
            jSONArray.put(arrayList.get(i));
        }
        storage.put("shared_top_level", jSONArray);
        storage.put("walk_complete", System.currentTimeMillis() <= currentTimeMillis);
        if (!z) {
            storage.put("note", "بدون إذن الوصول لكل الملفات تكون الأرقام جزئية");
        }
        return storage;
    }

    static void collect(File file, long j, List<File> list, long j2, int[] iArr) {
        File[] listFiles;
        if (System.currentTimeMillis() <= j2) {
            int i = iArr[0];
            iArr[0] = i - 1;
            if (i <= 0) {
                return;
            }
            if (file.isFile()) {
                if (file.length() >= j) {
                    list.add(file);
                }
            } else {
                if (skipDir(file) || (listFiles = file.listFiles()) == null) {
                    return;
                }
                for (File file2 : listFiles) {
                    collect(file2, j, list, j2, iArr);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject bigFiles(Context context, JSONObject jSONObject) throws Exception {
        String optString = jSONObject != null ? jSONObject.optString("folder", "") : "";
        double optDouble = jSONObject != null ? jSONObject.optDouble("min_mb", 50.0d) : 50.0d;
        int min = jSONObject != null ? Math.min(100, jSONObject.optInt("limit", 30)) : 30;
        File externalStorageDirectory = optString.isEmpty() ? Environment.getExternalStorageDirectory() : guardDir(optString);
        if (!externalStorageDirectory.isDirectory()) {
            throw new IllegalArgumentException("not a folder: " + externalStorageDirectory.getAbsolutePath());
        }
        ArrayList arrayList = new ArrayList();
        long currentTimeMillis = System.currentTimeMillis() + 30000;
        collect(externalStorageDirectory, (long) (1000000.0d * optDouble), arrayList, currentTimeMillis, new int[]{300000});
        arrayList.sort(new Comparator() { // from class: com.abdullah.mudirinst.Files$$ExternalSyntheticLambda4
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Long.compare(((File) obj2).length(), ((File) obj).length());
                return compare;
            }
        });
        JSONArray jSONArray = new JSONArray();
        int i = 0;
        while (i < Math.min(min, arrayList.size())) {
            File file = (File) arrayList.get(i);
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("path", file.getAbsolutePath());
            jSONObject2.put("size_mb", mb(file.length()));
            jSONObject2.put("modified", Collector.DF.format(new Date(file.lastModified())));
            jSONArray.put(jSONObject2);
            i++;
            currentTimeMillis = currentTimeMillis;
        }
        long j = currentTimeMillis;
        JSONObject jSONObject3 = new JSONObject();
        jSONObject3.put("folder", externalStorageDirectory.getAbsolutePath());
        jSONObject3.put("count", arrayList.size());
        jSONObject3.put("shown", jSONArray.length());
        jSONObject3.put("min_mb", optDouble);
        jSONObject3.put("complete", System.currentTimeMillis() <= j);
        jSONObject3.put("files", jSONArray);
        return jSONObject3;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject filesList(Context context, JSONObject jSONObject) throws Exception {
        String optString = jSONObject != null ? jSONObject.optString("path", "") : "";
        int min = jSONObject != null ? Math.min(500, jSONObject.optInt("limit", 200)) : 200;
        File guardDir = guardDir(optString);
        if (!guardDir.isDirectory()) {
            throw new IllegalArgumentException("not a folder: " + guardDir.getAbsolutePath());
        }
        File[] listFiles = guardDir.listFiles();
        Arrays.sort(listFiles == null ? new File[0] : listFiles, new Comparator() { // from class: com.abdullah.mudirinst.Files$$ExternalSyntheticLambda1
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Files.lambda$filesList$2((File) obj, (File) obj2);
            }
        });
        JSONArray jSONArray = new JSONArray();
        int i = 0;
        for (File file : listFiles == null ? new File[0] : listFiles) {
            if (i >= min) {
                break;
            }
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("name", file.getName());
            jSONObject2.put("dir", file.isDirectory());
            if (file.isFile()) {
                jSONObject2.put("size_mb", mb(file.length()));
            }
            jSONObject2.put("modified", Collector.DF.format(new Date(file.lastModified())));
            jSONArray.put(jSONObject2);
            i++;
        }
        JSONObject jSONObject3 = new JSONObject();
        jSONObject3.put("path", guardDir.getAbsolutePath());
        jSONObject3.put("count", listFiles != null ? listFiles.length : 0);
        jSONObject3.put("shown", i);
        jSONObject3.put("entries", jSONArray);
        return jSONObject3;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ int lambda$filesList$2(File file, File file2) {
        if (file.isDirectory() != file2.isDirectory()) {
            return file.isDirectory() ? -1 : 1;
        }
        return file.getName().compareToIgnoreCase(file2.getName());
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject writeFile(Context context, JSONObject jSONObject) throws Exception {
        String trim = jSONObject == null ? "" : jSONObject.optString("name", "").trim();
        String optString = jSONObject != null ? jSONObject.optString("text", "") : "";
        if (trim.isEmpty()) {
            throw new IllegalArgumentException("params.name required");
        }
        if (trim.contains("/") || trim.contains("\\") || trim.startsWith(".")) {
            throw new IllegalArgumentException("bad name (no slashes, not hidden)");
        }
        byte[] bytes = optString.getBytes("UTF-8");
        if (bytes.length > 200000) {
            throw new IllegalArgumentException("text too long (200KB max)");
        }
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver contentResolver = context.getContentResolver();
            String str = Environment.DIRECTORY_DOWNLOADS + "/mudir-inst/";
            Uri uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            Cursor query = contentResolver.query(uri, new String[]{"_id"}, "relative_path=? AND _display_name=?", new String[]{str, trim}, null);
            boolean z = query != null && query.moveToFirst();
            if (query != null) {
                query.close();
            }
            if (z) {
                throw new IllegalStateException("file_exists: Download/mudir-inst/" + trim);
            }
            ContentValues contentValues = new ContentValues();
            contentValues.put("_display_name", trim);
            contentValues.put("mime_type", "text/plain");
            contentValues.put("relative_path", str);
            Uri insert = contentResolver.insert(uri, contentValues);
            if (insert == null) {
                throw new IOException("insert failed");
            }
            OutputStream openOutputStream = contentResolver.openOutputStream(insert);
            if (openOutputStream == null) {
                throw new IOException("open failed");
            }
            openOutputStream.write(bytes);
            openOutputStream.close();
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("created", "Download/mudir-inst/" + trim);
            jSONObject2.put("bytes", bytes.length);
            return jSONObject2;
        }
        File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "mudir-inst");
        file.mkdirs();
        File file2 = new File(file, trim);
        if (file2.exists()) {
            throw new IllegalStateException("file_exists: " + file2.getAbsolutePath());
        }
        FileOutputStream fileOutputStream = new FileOutputStream(file2);
        fileOutputStream.write(bytes);
        fileOutputStream.close();
        JSONObject jSONObject3 = new JSONObject();
        jSONObject3.put("created", file2.getAbsolutePath());
        jSONObject3.put("bytes", bytes.length);
        return jSONObject3;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject downloadFile(Context context, JSONObject jSONObject) throws Exception {
        String url = jSONObject == null ? "" : jSONObject.optString("url", "").trim();
        String name = jSONObject == null ? "" : jSONObject.optString("name", "").trim();
        String want = jSONObject == null ? "" : jSONObject.optString("sha256", "").trim().toLowerCase(java.util.Locale.US);
        boolean overwrite = jSONObject != null && jSONObject.optBoolean("overwrite", false);
        if (url.isEmpty()) {
            throw new IllegalArgumentException("params.url required");
        }
        if (!url.startsWith("https://")) {
            throw new IllegalArgumentException("https_only");
        }
        if (name.isEmpty()) {
            throw new IllegalArgumentException("params.name required");
        }
        if (name.contains("/") || name.contains("\\") || name.startsWith(".")) {
            throw new IllegalArgumentException("bad name (no slashes, not hidden)");
        }
        long max = 314572800L;
        File tmp = new File(context.getCacheDir(), "dl-" + System.currentTimeMillis() + ".part");
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        long total = 0L;
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        conn.setInstanceFollowRedirects(true);
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        conn.setRequestProperty("User-Agent", "mudir-inst");
        try {
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("http_" + code);
            }
            if (conn.getContentLength() > max) {
                throw new IllegalArgumentException("too_big (max 300MB)");
            }
            java.io.InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(tmp);
            try {
                byte[] buf = new byte[65536];
                int read;
                while ((read = in.read(buf)) > 0) {
                    total += read;
                    if (total > max) {
                        throw new IllegalArgumentException("too_big (max 300MB)");
                    }
                    md.update(buf, 0, read);
                    out.write(buf, 0, read);
                }
            } finally {
                try {
                    in.close();
                } catch (Exception unused) {
                }
                out.close();
            }
        } catch (Exception e) {
            tmp.delete();
            throw e;
        } finally {
            conn.disconnect();
        }
        StringBuilder sb = new StringBuilder();
        byte[] digest = md.digest();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        String hash = sb.toString();
        if (!want.isEmpty() && !want.equals(hash)) {
            tmp.delete();
            throw new IllegalStateException("sha256_mismatch: " + hash);
        }
        String rel = Environment.DIRECTORY_DOWNLOADS + "/mudir-inst/";
        JSONObject result = new JSONObject();
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = context.getContentResolver();
            Uri uri = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            Cursor q = cr.query(uri, new String[]{"_id"}, "relative_path=? AND _display_name=?", new String[]{rel, name}, null);
            String existingId = q != null && q.moveToFirst() ? q.getString(0) : null;
            if (q != null) {
                q.close();
            }
            if (existingId != null) {
                if (!overwrite) {
                    tmp.delete();
                    throw new IllegalStateException("file_exists: Download/mudir-inst/" + name + " (use overwrite=true)");
                }
                cr.delete(Uri.withAppendedPath(uri, existingId), null, null);
            }
            ContentValues cv = new ContentValues();
            cv.put("_display_name", name);
            cv.put("mime_type", "application/octet-stream");
            cv.put("relative_path", rel);
            Uri insert = cr.insert(uri, cv);
            if (insert == null) {
                tmp.delete();
                throw new IOException("insert failed");
            }
            OutputStream os = cr.openOutputStream(insert);
            if (os == null) {
                tmp.delete();
                throw new IOException("open failed");
            }
            java.io.FileInputStream fis = new java.io.FileInputStream(tmp);
            try {
                byte[] buf2 = new byte[65536];
                int n;
                while ((n = fis.read(buf2)) > 0) {
                    os.write(buf2, 0, n);
                }
            } finally {
                fis.close();
                os.close();
            }
            tmp.delete();
            result.put("saved", "Download/mudir-inst/" + name);
            result.put("path", Environment.getExternalStorageDirectory().getAbsolutePath() + "/Download/mudir-inst/" + name);
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "mudir-inst");
            dir.mkdirs();
            File dest = new File(dir, name);
            if (dest.exists()) {
                if (!overwrite) {
                    tmp.delete();
                    throw new IllegalStateException("file_exists: " + dest.getAbsolutePath() + " (use overwrite=true)");
                }
                dest.delete();
            }
            if (!tmp.renameTo(dest)) {
                java.io.FileInputStream fis = new java.io.FileInputStream(tmp);
                FileOutputStream fos = new FileOutputStream(dest);
                try {
                    byte[] buf3 = new byte[65536];
                    int n2;
                    while ((n2 = fis.read(buf3)) > 0) {
                        fos.write(buf3, 0, n2);
                    }
                } finally {
                    fis.close();
                    fos.close();
                }
                tmp.delete();
            }
            result.put("saved", dest.getAbsolutePath());
            result.put("path", dest.getAbsolutePath());
        }
        result.put("bytes", total);
        result.put("size_mb", mb(total));
        result.put("sha256", hash);
        result.put("url", url);
        return result;
    }

    public static boolean usageGranted(Context context) {
        AppOpsManager appOpsManager = (AppOpsManager) context.getSystemService("appops");
        if (appOpsManager == null) {
            return false;
        }
        return Build.VERSION.SDK_INT >= 29 ? appOpsManager.unsafeCheckOpNoThrow("android:get_usage_stats", Process.myUid(), context.getPackageName()) == 0 : appOpsManager.checkOpNoThrow("android:get_usage_stats", Process.myUid(), context.getPackageName()) == 0;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject appsStorage(Context context) throws Exception {
        JSONObject out = new JSONObject();
        boolean usageGranted = usageGranted(context);
        out.put("usage_stats_granted", usageGranted);
        if (!usageGranted) {
            out.put("error", "usage_stats_permission_needed");
            return out;
        }
        if (Build.VERSION.SDK_INT < 26) {
            out.put("error", "needs_android_8_plus");
            return out;
        }
        StorageStatsManager ssm = (StorageStatsManager) context.getSystemService("storagestats");
        PackageManager pm = context.getPackageManager();
        UserHandle user = Process.myUserHandle();
        List<ApplicationInfo> installed = pm.getInstalledApplications(0);
        ArrayList arrayList = new ArrayList();
        long j = 0;
        long j2 = 0;
        long j3 = 0;
        for (ApplicationInfo ai : installed) {
            if ((ai.flags & 1) != 0 && (ai.flags & 128) == 0) {
                continue;
            }
            try {
                StorageStats stats = ssm.queryStatsForPackage(ai.storageUuid, ai.packageName, user);
                long appBytes = stats.getAppBytes();
                long dataBytes = stats.getDataBytes();
                long cacheBytes = stats.getCacheBytes();
                j += appBytes;
                j2 += dataBytes;
                j3 += cacheBytes;
                JSONObject row = new JSONObject();
                row.put("name", Collector.label(pm, ai));
                row.put("package", ai.packageName);
                row.put("app_mb", mb(appBytes));
                row.put("data_mb", mb(dataBytes));
                row.put("cache_mb", mb(cacheBytes));
                row.put("total_mb", mb(appBytes + dataBytes + cacheBytes));
                arrayList.add(row);
            } catch (Exception ignored) {
            }
        }
        arrayList.sort(new Comparator() { // from class: com.abdullah.mudirinst.Files$$ExternalSyntheticLambda2
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                int compare;
                compare = Double.compare(((JSONObject) obj2).optDouble("total_mb"), ((JSONObject) obj).optDouble("total_mb"));
                return compare;
            }
        });
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < Math.min(25, arrayList.size()); i++) {
            jSONArray.put(arrayList.get(i));
        }
        out.put("top", jSONArray);
        out.put("all_user_apps_mb", new JSONObject().put("app", mb(j)).put("data", mb(j2)).put("cache", mb(j3)).put("total", mb(j + j2 + j3)));
        return out;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static JSONObject permsReport(Context context, JSONObject jSONObject) throws Exception {
        int i;
        PackageManager packageManager = context.getPackageManager();
        List<PackageInfo> installedPackages = packageManager.getInstalledPackages(4096);
        HashSet hashSet = new HashSet(Arrays.asList(DANGER));
        ArrayList arrayList = new ArrayList();
        Iterator<PackageInfo> it = installedPackages.iterator();
        while (true) {
            i = 0;
            if (!it.hasNext()) {
                break;
            }
            PackageInfo next = it.next();
            if (!((next.applicationInfo.flags & 1) != 0 && (next.applicationInfo.flags & 128) == 0) && next.requestedPermissions != null) {
                JSONArray jSONArray = new JSONArray();
                while (i < next.requestedPermissions.length) {
                    String replace = next.requestedPermissions[i].replace("android.permission.", "");
                    if (hashSet.contains(replace) && (next.requestedPermissionsFlags[i] & 2) != 0) {
                        jSONArray.put(replace);
                    }
                    i++;
                }
                if (jSONArray.length() != 0) {
                    JSONObject jSONObject2 = new JSONObject();
                    jSONObject2.put("name", Collector.label(packageManager, next.applicationInfo));
                    jSONObject2.put("package", next.packageName);
                    jSONObject2.put("dangerous_granted", jSONArray);
                    jSONObject2.put("count", jSONArray.length());
                    arrayList.add(jSONObject2);
                }
            }
        }
        arrayList.sort(new Comparator() { // from class: com.abdullah.mudirinst.Files$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Files.lambda$permsReport$4((JSONObject) obj, (JSONObject) obj2);
            }
        });
        JSONArray jSONArray2 = new JSONArray();
        while (i < Math.min(80, arrayList.size())) {
            jSONArray2.put(arrayList.get(i));
            i++;
        }
        JSONObject jSONObject3 = new JSONObject();
        jSONObject3.put("user_apps_with_dangerous_permissions", arrayList.size());
        jSONObject3.put("apps", jSONArray2);
        return jSONObject3;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ int lambda$permsReport$4(JSONObject jSONObject, JSONObject jSONObject2) {
        return jSONObject2.optInt("count") - jSONObject.optInt("count");
    }
}
