package com.abdullah.mudirinst;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

/** الإشعارات: هل مسموحة، وإرسال بسيط موحّد. */
final class Notif {
    private Notif() {
    }

    /**
     * لو الإشعارات مقفولة، أي طلب موافقة بيروح في الهوا من غير أي خطأ.
     * لازم نعرف ده قبل ما نحسب الأمر «اتعرض».
     */
    static boolean blocked(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return true;
            }
            if (!nm.areNotificationsEnabled()) {
                return true;
            }
            if (Build.VERSION.SDK_INT >= 33
                    && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                return true;
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    static void send(Context c, int id, String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(WatcherService.CH_REQ) == null) {
                WatcherService.channels(c);
            }
            Notification.Builder b = WatcherService.builder(c, WatcherService.CH_REQ)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true);
            nm.notify(id, b.build());
        } catch (Throwable ignored) {
        }
    }
}
