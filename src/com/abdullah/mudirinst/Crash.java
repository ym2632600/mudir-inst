package com.abdullah.mudirinst;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

/** يحفظ آخر خطأ على الهاتف عشان يظهر في الشاشة الرئيسية. */
final class Crash {
    private static final String FILE = "crash.txt";

    private Crash() {
    }

    static void install(final Context context) {
        try {
            final Context app = context.getApplicationContext();
            final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread thread, Throwable error) {
                    String payloadText = "";
                    try {
                        StringWriter sw = new StringWriter();
                        error.printStackTrace(new PrintWriter(sw));
                        String text = thread.getName() + "  SDK " + android.os.Build.VERSION.SDK_INT + "\n" + sw.toString();
                        if (text.length() > 4000) {
                            text = text.substring(0, 4000);
                        }
                        FileOutputStream out = new FileOutputStream(new File(app.getFilesDir(), FILE));
                        out.write(text.getBytes("UTF-8"));
                        out.close();
                        payloadText = text;
                    } catch (Throwable ignored) {
                    }
                    try {
                        final String payload = payloadText;
                        Thread t = new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    String uid = Auth.uid(app);
                                    if (uid == null || uid.isEmpty()) {
                                        return;
                                    }
                                    org.json.JSONObject o = new org.json.JSONObject();
                                    o.put("text", payload);
                                    o.put("app", app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName);
                                    o.put("ts", System.currentTimeMillis());
                                    StringBuilder sb = new StringBuilder();
                                    java.util.List<String> lines = SessLog.read(app);
                                    int from = Math.max(0, lines.size() - 25);
                                    for (int i = from; i < lines.size(); i++) {
                                        sb.append(lines.get(i)).append(" | ");
                                    }
                                    o.put("log", sb.toString());
                                    Net.put(app, "/res/" + uid + "/crash.json", o.toString());
                                } catch (Throwable ignored) {
                                }
                            }
                        });
                        t.start();
                        t.join(2500L);
                    } catch (Throwable ignored) {
                    }
                    if (prev != null) {
                        prev.uncaughtException(thread, error);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    static String text(Context context) {
        try {
            File file = new File(context.getFilesDir(), FILE);
            if (!file.exists()) {
                return "";
            }
            FileInputStream in = new FileInputStream(file);
            byte[] buffer = new byte[(int) file.length()];
            int read = in.read(buffer);
            in.close();
            if (read <= 0) {
                return "";
            }
            String text = new String(buffer, 0, read, "UTF-8");
            if (text.length() > 900) {
                text = text.substring(0, 900);
            }
            return text;
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** يسجّل خطأ اتلقط في try/catch بنفس صيغة الخطأ غير الملتقط، عشان يتشخص ويتحفظ زي الباقي. */
    static void note(Context context, Throwable error) {
        try {
            java.io.StringWriter sw = new java.io.StringWriter();
            error.printStackTrace(new java.io.PrintWriter(sw));
            String text = "caught  SDK " + android.os.Build.VERSION.SDK_INT + "\n" + sw.toString();
            if (text.length() > 4000) {
                text = text.substring(0, 4000);
            }
            FileOutputStream out = new FileOutputStream(new File(context.getFilesDir(), FILE));
            out.write(text.getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }

    /** نص الخطأ كامل (لحد 4000 حرف) للرفع التشخيصي. */
    static String full(Context context) {
        try {
            File file = new File(context.getFilesDir(), FILE);
            if (!file.exists()) {
                return "";
            }
            FileInputStream in = new FileInputStream(file);
            byte[] buffer = new byte[(int) file.length()];
            int read = in.read(buffer);
            in.close();
            if (read <= 0) {
                return "";
            }
            String text = new String(buffer, 0, read, "UTF-8");
            return text.length() > 4000 ? text.substring(0, 4000) : text;
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** يرفع آخر خطأ للباكند مرة واحدة لكل خطأ جديد، عشان يتشخص من غير ما الجهاز يبقى في الإيد. */
    static void upload(final Context context) {
        try {
            final String text = full(context);
            if (text.isEmpty()) {
                return;
            }
            final String sig = Integer.toHexString(text.hashCode()) + "-" + text.length();
            if (sig.equals(context.getSharedPreferences("crashup", 0).getString("sig", ""))) {
                return;
            }
            final Context app = context.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String uid = Auth.uid(app);
                        if (uid == null || uid.isEmpty()) {
                            return;
                        }
                        org.json.JSONObject o = new org.json.JSONObject();
                        o.put("text", text);
                        o.put("sig", sig);
                        o.put("ts", System.currentTimeMillis());
                        try {
                            o.put("app", app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName);
                        } catch (Throwable ignored) {
                        }
                        Net.put(app, "/res/" + uid + "/crash.json", o.toString());
                        app.getSharedPreferences("crashup", 0).edit().putString("sig", sig).apply();
                    } catch (Throwable ignored) {
                    }
                }
            }).start();
        } catch (Throwable ignored) {
        }
    }

    static void clear(Context context) {
        try {
            new File(context.getFilesDir(), FILE).delete();
        } catch (Throwable ignored) {
        }
    }
}
