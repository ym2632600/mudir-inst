package com.abdullah.mudirinst;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;

/**
 * سبب خروج آخر عملية، من أندرويد نفسه (أندرويد 11 وأعلى).
 *
 * <p>بيقري نوع الخروج ووقته بس: مفيش نص خطأ ولا سجل ولا أي بيانات تانية.
 * بيتبعت مرة واحدة لكل خروج جديد، عشان لو العملية اتقتلت من النظام (ANR أو ذاكرة)
 * يبان السبب الحقيقي بدل التخمين.
 */
final class Exit {
    private static final String SEEN = "exit_seen.ts";

    private Exit() {
    }

    static void check(final Context context) {
        if (Build.VERSION.SDK_INT < 30) {
            return;
        }
        try {
            final Context app = context.getApplicationContext();
            ActivityManager am = (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) {
                return;
            }
            List<android.app.ApplicationExitInfo> list =
                    am.getHistoricalProcessExitReasons(app.getPackageName(), 0, 5);
            if (list == null || list.isEmpty()) {
                return;
            }
            android.app.ApplicationExitInfo last = list.get(0);
            long ts = last.getTimestamp();
            if (ts <= seen(app)) {
                return;
            }
            remember(app, ts);
            int reason = last.getReason();
            String name = name(reason);
            SessLog.add(app, "خروج العملية السابقة: " + name);
            if (!worth(reason)) {
                return;
            }
            final JSONObject payload = new JSONObject();
            payload.put("reason", reason);
            payload.put("reason_name", name);
            payload.put("ts", ts);
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String uid = Auth.uid(app);
                        if (uid == null || uid.isEmpty()) {
                            return;
                        }
                        Net.put(app, "/res/" + uid + "/exit.json", payload.toString());
                    } catch (Throwable ignored) {
                    }
                }
            });
            t.start();
            t.join(2500L);
        } catch (Throwable ignored) {
        }
    }

    /** الخروج العادي اللي المستخدم طلبه مش محتاج تقرير؛ اللي يستاهل هو القتل والإغلاق المفاجئ. */
    private static boolean worth(int reason) {
        if (reason == android.app.ApplicationExitInfo.REASON_EXIT_SELF
                || reason == android.app.ApplicationExitInfo.REASON_USER_REQUESTED
                || reason == android.app.ApplicationExitInfo.REASON_USER_STOPPED
                || reason == 15 // REASON_PACKAGE_STATE_CHANGE (أحدث من الـSDK اللي بنبني عليه)
                || reason == 16) { // REASON_PACKAGE_UPDATED
            return false;
        }
        return true;
    }

    private static String name(int reason) {
        switch (reason) {
            case android.app.ApplicationExitInfo.REASON_EXIT_SELF:
                return "exit_self";
            case android.app.ApplicationExitInfo.REASON_SIGNALED:
                return "signaled";
            case android.app.ApplicationExitInfo.REASON_LOW_MEMORY:
                return "low_memory";
            case android.app.ApplicationExitInfo.REASON_CRASH:
                return "crash";
            case android.app.ApplicationExitInfo.REASON_CRASH_NATIVE:
                return "crash_native";
            case android.app.ApplicationExitInfo.REASON_ANR:
                return "anr";
            case android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE:
                return "init_failure";
            case android.app.ApplicationExitInfo.REASON_PERMISSION_CHANGE:
                return "permission_change";
            case android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE:
                return "excessive_resource_usage";
            case android.app.ApplicationExitInfo.REASON_USER_REQUESTED:
                return "user_requested";
            case android.app.ApplicationExitInfo.REASON_USER_STOPPED:
                return "user_stopped";
            case android.app.ApplicationExitInfo.REASON_DEPENDENCY_DIED:
                return "dependency_died";
            case android.app.ApplicationExitInfo.REASON_OTHER:
                return "other";
            case android.app.ApplicationExitInfo.REASON_FREEZER:
                return "freezer";
            case 15: // REASON_PACKAGE_STATE_CHANGE
                return "package_state_change";
            case 16: // REASON_PACKAGE_UPDATED
                return "package_updated";
            default:
                return "unknown_" + reason;
        }
    }

    private static long seen(Context app) {
        try {
            File f = new File(app.getFilesDir(), SEEN);
            if (!f.exists()) {
                return 0L;
            }
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[24];
            int n = in.read(b);
            in.close();
            if (n <= 0) {
                return 0L;
            }
            return Long.parseLong(new String(b, 0, n, "UTF-8").trim());
        } catch (Throwable e) {
            return 0L;
        }
    }

    private static void remember(Context app, long ts) {
        try {
            FileOutputStream out = new FileOutputStream(new File(app.getFilesDir(), SEEN));
            out.write(String.valueOf(ts).getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }
}
