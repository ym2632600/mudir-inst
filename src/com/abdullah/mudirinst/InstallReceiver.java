package com.abdullah.mudirinst;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

import org.json.JSONObject;

/** نتيجة جلسة التثبيت: بيفتح شاشة التأكيد لو النظام طلبها، ويسجل النتيجة النهائية. */
public class InstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(confirm);
                    Audit.add(context, "install", "install_app", "النظام", "شاشة تأكيد التثبيت اتفتحت");
                    return;
                } catch (Exception e) {
                    Audit.add(context, "install", "install_app", "النظام", "تعذر فتح شاشة التأكيد: " + e);
                    return;
                }
            }
        }
        String text;
        if (status == PackageInstaller.STATUS_SUCCESS) {
            text = "التثبيت تم";
        } else {
            text = "التثبيت متمّش: " + (message == null ? String.valueOf(status) : message);
        }
        Audit.add(context, "install", "install_app", "النظام", text);
        SessLog.add(context, text);
        final String taskId = context.getSharedPreferences("p", 0).getString("installTask", "");
        if (taskId.isEmpty()) {
            return;
        }
        final Context app = context.getApplicationContext();
        final boolean ok = status == PackageInstaller.STATUS_SUCCESS;
        final int code = status;
        final String note = message;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject o = new JSONObject();
                    o.put("installed", ok);
                    o.put("status", code);
                    if (note != null) {
                        o.put("message", note);
                    }
                    try {
                        Tasks.setEnc(taskId, o);
                        Tasks.set(taskId, "status", ok ? "\"done\"" : "\"error\"");
                    } catch (Exception net) {
                        Outbox.put(app, taskId, o);
                    }
                    app.getSharedPreferences("p", 0).edit().remove("installTask").apply();
                } catch (Exception ignored) {
                }
            }
        }).start();
    }
}
