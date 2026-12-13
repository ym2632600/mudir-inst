package com.abdullah.mudirinst;

import android.content.Context;
import org.json.JSONObject;

/** حالة الأوامر: القراءة من القناة الموقّعة، والكتابة في مساحة نتايج الجهاز. */
final class Tasks {
    private Tasks() {
    }

    /** الأمر الجاي من المالك مالوش حالة؛ الفاضي معناه لسه بانتظار القرار. */
    static boolean pending(org.json.JSONObject o) {
        if (o == null) {
            return false;
        }
        String s = o.optString("status");
        return s.isEmpty() || "pending".equals(s);
    }

    static boolean enabled(Context context) {
        return context.getSharedPreferences("p", 0).getBoolean("enabled", true);
    }

    static void setEnabled(Context context, boolean on) {
        if (!on) {
            Sess.end("أوقف الاستماع");
            UiSess.end("أوقف الاستماع");
        }
        context.getSharedPreferences("p", 0).edit().putBoolean("enabled", on).apply();
    }

    /** النتيجة بتتخزن مشفّرة بمفتاح إنست العام. */
    static void setEnc(String id, JSONObject payload) throws Exception {
        Context context = Api.ctx();
        // كل نتيجة بتقول جاية من أنهي جهاز، عشان لما يبقى فيه أكتر من جهاز ما يحصلش لبس.
        try {
            if (payload != null && !payload.has("deviceName")) {
                payload.put("deviceName", Dev.name(context));
            }
        } catch (Exception ignored) {
        }
        if (Pair.keyMode(context)) {
            JSONObject env = Crypto.seal(Pair.ownerPub(context), payload.toString());
            env.put("m", "key");
            Net.patch(context, "/res/" + Auth.uid(context) + "/" + id,
                    "{\"enc\":" + env.toString() + ",\"tokenHash\":" + JSONObject.quote(Pair.tokenHash(context)) + "}");
        } else {
            String body = "{\"result\":" + payload.toString()
                    + ",\"tokenHash\":" + JSONObject.quote(Pair.tokenHash(context)) + "}";
            Net.patch(context, "/res/" + Auth.uid(context) + "/" + id, body);
        }
    }

    static void set(String id, String field, String jsonValue) throws Exception {
        Context context = Api.ctx();
        Net.patch(context, "/res/" + Auth.uid(context) + "/" + id, "{\"" + field + "\":" + jsonValue + "}");
    }

    /** مراقب النتائج: لو الأمر فضل «منفّذ» من غير نتيجة، بيتقفل وبيتسجل بدل ما يعلّق للأبد. */
    private static final long WATCHDOG_MS = 120000L;

    private static void startWatchdog(final String id, final String type,
                                      final java.util.concurrent.atomic.AtomicBoolean finished) {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(WATCHDOG_MS);
                } catch (InterruptedException e) {
                    return;
                }
                if (finished.get()) {
                    return;
                }
                try {
                    if ("\"approved\"".equals(Api.status(Api.ctx(), id))) {
                        set(id, "status", "\"failed\"");
                        set(id, "error", org.json.JSONObject.quote("watchdog: مفيش نتيجة في 120 ثانية"));
                        Audit.add(Api.ctx(), id, type, "مراقب النتائج", "اتقفل: مفيش نتيجة في الوقت المحدد");
                        SessLog.add(Api.ctx(), "مراقب النتائج قفل أمر " + type);
                    }
                } catch (Exception ignored) {
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    static String decide(Context context, String id, boolean approve) {
        try {
            JSONObject task = Api.task(context, id);
            if (task == null) {
                return "الأمر غير موجود أو غير موقّع";
            }
            if (!pending(task)) {
                return "الأمر لم يعد بانتظار القرار";
            }
            if (Clock.now(context) > task.optLong("expiresAt", 0L)) {
                set(id, "status", "\"expired\"");
                return "انتهت المهلة";
            }
            if (!approve) {
                Cmd.markExecuted(context, id);
                set(id, "decidedAt", String.valueOf(System.currentTimeMillis()));
                set(id, "status", "\"rejected\"");
                SessLog.add(context, "رفضت أمر " + task.optString("type"));
                Audit.add(context, id, task.optString("type"), "قرار", "مرفوض");
                return "تم الرفض";
            }
            String type = task.optString("type");
            JSONObject params = task.optJSONObject("params") == null ? new JSONObject() : task.optJSONObject("params");
            Cmd.markExecuted(context, id);
            Inflight.begin(context, id, type);
            set(id, "decidedAt", String.valueOf(System.currentTimeMillis()));
            set(id, "status", "\"approved\"");
            final java.util.concurrent.atomic.AtomicBoolean finished =
                    new java.util.concurrent.atomic.AtomicBoolean(false);
            startWatchdog(id, type, finished);
            try {
            JSONObject result;
            if ("ui_plan".equals(type) || "app_test".equals(type)) {
                result = UiPlan.run(context, params);
            } else if ("install_app".equals(type)) {
                context.getSharedPreferences("p", 0).edit().putString("installTask", id).apply();
                result = Install.run(context, params);
            } else if (Mutation.isMutation(type)) {
                result = Mutation.run(context, type, params);
            } else {
                result = Collector.run(context, type, params);
            }
            SessLog.add(context, type + " نجح");
            try {
                setEnc(id, result);
                set(id, "status", "\"done\"");
                Audit.add(context, id, type, "قرار", "اتنفذ");
                return "تم التنفيذ";
            } catch (Exception net) {
                Outbox.put(context, id, result);
                Audit.add(context, id, type, "قرار", "اتنفذ والنتيجة في الطابور: " + net.getMessage());
                return "تم التنفيذ، والنتيجة هتتبعت لما الشبكة ترجع";
            }
            } finally {
                finished.set(true);
                Inflight.end(context, id);
            }
        } catch (Exception e) {
            JSONObject err = new JSONObject();
            try {
                err.put("error", String.valueOf(e.getMessage() == null ? e : e.getMessage()));
                setEnc(id, err);
                set(id, "status", "\"error\"");
            } catch (Exception net) {
                Outbox.put(context, id, err);
            }
            Audit.add(context, id, "?", "قرار", "فشل: " + e.getMessage());
            // الفشل لازم يوصل للمستخدم، مش يفضل في السجل بس.
            Notif.send(context, ("fail" + id).hashCode(), "فشل تنفيذ أمر",
                    "السبب: " + Pure.shortErr(String.valueOf(e.getMessage() == null ? e : e.getMessage())));
            SessLog.add(context, "فشل أمر واتبلّغ: " + Pure.shortErr(String.valueOf(e.getMessage())));
            return "فشل: " + e.getMessage();
        }
    }
}
