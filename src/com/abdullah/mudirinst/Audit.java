package com.abdullah.mudirinst;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * سجل التدقيق: كل أمر، مين قرره، وإيه اللي حصل. على الجهاز بس، ومفيش رفع لأي مكان.
 *
 * <p>السطر: الوقت | نوع الأمر | أول 8 من المعرّف | الوضع | النتيجة
 */
final class Audit {
    private static final String FILE = "audit.log";
    private static final int MAX_LINES = 400;

    private Audit() {
    }

    static synchronized void add(Context c, String id, String type, String mode, String result) {
        try {
            String when = new SimpleDateFormat("d/M HH:mm:ss", Locale.US).format(new Date());
            String shortId = id == null ? "" : (id.length() > 8 ? id.substring(0, 8) : id);
            String line = when + " | " + type + " | " + shortId + " | " + mode + " | " + result + "\n";
            File f = new File(c.getFilesDir(), FILE);
            FileOutputStream out = new FileOutputStream(f, true);
            try {
                out.write(line.getBytes("UTF-8"));
            } finally {
                out.close();
            }
            trim(c, f);
        } catch (Exception ignored) {
        }
    }

    private static void trim(Context c, File f) {
        try {
            List<String> lines = readAll(c);
            if (lines.size() <= MAX_LINES) {
                return;
            }
            List<String> keep = lines.subList(lines.size() - MAX_LINES, lines.size());
            StringBuilder sb = new StringBuilder();
            for (String s : keep) {
                sb.append(s).append('\n');
            }
            FileOutputStream out = new FileOutputStream(f, false);
            try {
                out.write(sb.toString().getBytes("UTF-8"));
            } finally {
                out.close();
            }
        } catch (Exception ignored) {
        }
    }

    static List<String> readAll(Context c) {
        List<String> out = new ArrayList<>();
        try {
            File f = new File(c.getFilesDir(), FILE);
            if (!f.exists()) {
                return out;
            }
            BufferedReader r = new BufferedReader(new FileReader(f));
            try {
                String line;
                while ((line = r.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        out.add(line);
                    }
                }
            } finally {
                r.close();
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** آخر عدد من السطور، الأحدث الأول. */
    static List<String> tail(Context c, int n) {
        List<String> all = readAll(c);
        List<String> out = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && out.size() < n; i--) {
            out.add(all.get(i));
        }
        return out;
    }

    static void clear(Context c) {
        try {
            new File(c.getFilesDir(), FILE).delete();
        } catch (Exception ignored) {
        }
    }
}
