package com.abdullah.mudirinst;

import android.content.Context;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * طابور نتايج محلي: الأمر بيتنفذ على الجهاز حتى لو الشبكة قطعت في نص الطريق،
 * والنتيجة بتتحفظ هنا وبتتبعت أول ما الشبكة ترجع، بدل ما تضيع.
 */
final class Outbox {
    private Outbox() {
    }

    private static final Object LOCK = new Object();

    private static File file(Context c) {
        return new File(c.getFilesDir(), "outbox.jsonl");
    }

    static void put(Context c, String id, JSONObject payload) {
        synchronized (LOCK) {
            try {
                JSONObject e = new JSONObject();
                e.put("id", id);
                e.put("at", System.currentTimeMillis());
                e.put("payload", payload);
                FileWriter w = new FileWriter(file(c), true);
                try {
                    w.write(e.toString());
                    w.write("\n");
                } finally {
                    w.close();
                }
            } catch (Exception ignored) {
            }
        }
        // بعد الحفظ، بنحاول نبعتها على طول في الخلفية بدل ما نستنى اتصال جديد.
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(2000L);
                } catch (InterruptedException ignored) {
                }
                flush(c);
            }
        }, "outbox").start();
    }

    static int size(Context c) {
        synchronized (LOCK) {
            try {
                return read(file(c)).size();
            } catch (Exception e) {
                return 0;
            }
        }
    }

    private static List<String> read(File f) throws IOException {
        List<String> out = new ArrayList<String>();
        if (!f.exists()) {
            return out;
        }
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
        try {
            String l;
            while ((l = r.readLine()) != null) {
                if (l.trim().length() > 0) {
                    out.add(l);
                }
            }
        } finally {
            r.close();
        }
        return out;
    }

    /** بيحاول يبعت كل اللي في الطابور، وبيرجع عدد اللي اتبعت فعلًا. */
    static int flush(Context c) {
        synchronized (LOCK) {
            File f = file(c);
            List<String> lines;
            try {
                lines = read(f);
            } catch (Exception e) {
                return 0;
            }
            if (lines.isEmpty()) {
                return 0;
            }
            List<String> left = new ArrayList<String>();
            int sent = 0;
            for (String line : lines) {
                try {
                    JSONObject e = new JSONObject(line);
                    Tasks.setEnc(e.getString("id"), e.getJSONObject("payload"));
                    Tasks.set(e.getString("id"), "status", "\"done\"");
                    sent++;
                } catch (Exception ex) {
                    left.add(line);
                }
            }
            try {
                if (left.isEmpty()) {
                    f.delete();
                } else {
                    FileWriter w = new FileWriter(f, false);
                    try {
                        for (String l : left) {
                            w.write(l);
                            w.write("\n");
                        }
                    } finally {
                        w.close();
                    }
                }
            } catch (Exception ignored) {
            }
            if (sent > 0) {
                Audit.add(c, "outbox", "outbox", "طابور النتايج", "اتبعت " + sent + " نتيجة كانت معلقة");
                SessLog.add(c, "اتبعت " + sent + " نتيجة من الطابور");
            }
            return sent;
        }
    }
}
