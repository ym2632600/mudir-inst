package com.abdullah.mudirinst;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import org.json.JSONObject;

/**
 * الطرف المستقبِل للدفع. الملف ده بيتجمع في بناء Gradle بس، لأن بناء aapt2
 * مش عنده مكتبات Firebase. الرسالة نفسها مش بتعمل حاجة خطيرة: بتقول «في أمر
 * جديد» فالتطبيق يستعلم على طول بدل ما يستنى الستريم.
 */
public class Push extends FirebaseMessagingService {

    @Override
    public void onNewToken(final String token) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Net.patch(Push.this, "/dev/" + Auth.uid(Push.this),
                            "{\"fcm\":" + JSONObject.quote(token) + "}");
                    SessLog.add(Push.this, "توكن الدفع اتسجل");
                } catch (Throwable t) {
                    Health.fail(Push.this, "تسجيل توكن الدفع: " + t.getMessage());
                }
            }
        }, "fcm-token").start();
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        try {
            WatcherService.pollOnce(this);
            Keeper.beat(this);
            Health.ok(this);
        } catch (Throwable t) {
            Health.fail(this, "استعلام بعد دفع: " + t.getMessage());
        }
        try {
            if (Tasks.enabled(this) && Pair.linked(this)) {
                WatcherService.start(this);
            }
        } catch (Throwable ignored) {
        }
    }
}
