package com.abdullah.mudirinst;

import android.content.Context;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * توكن الدفع مش بيتولد لوحده: لازم حد يطلبه. من غير الطلب ده، الخدمة ما بتتنادى
 * بـonNewToken أبدًا، فالتوكن ما يتسجلش، والسكربت يبعت لأجهزة ما يعرفهاش.
 *
 * <p>الملف ده بيتجمع في بناء Gradle بس (فيه Firebase)، والتطبيق بيناديه بالانعكاس
 * عشان بناء aapt2 يفضل شغال من غير مكتبات Firebase.
 */
public final class PushStart {
    private static volatile String last;

    private PushStart() {
    }

    /** بيطلب التوكن ويسجّله في /dev/&lt;uid&gt;/fcm. آمن إنه يتنادى أكتر من مرة. */
    public static void ensure(final Context c) {
        try {
            FirebaseMessaging.getInstance().getToken()
                    .addOnCompleteListener(new OnCompleteListener<String>() {
                        @Override
                        public void onComplete(Task<String> task) {
                            if (!task.isSuccessful() || task.getResult() == null) {
                                Health.fail(c, "طلب توكن الدفع فشل");
                                return;
                            }
                            save(c, task.getResult());
                        }
                    });
        } catch (Throwable t) {
            Health.fail(c, "Firebase مش جاهز: " + t.getMessage());
        }
    }

    /** التسجيل نفسه: على خيط منفصل، والكتابة على نفس مسار الخدمة. */
    static void save(final Context c, final String token) {
        if (token == null || token.isEmpty() || token.equals(last)) {
            return;
        }
        last = token;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String uid = Auth.uid(c);
                    if (uid == null || uid.isEmpty()) {
                        return;
                    }
                    Net.patch(c, "/dev/" + uid, "{\"fcm\":" + org.json.JSONObject.quote(token) + "}");
                    SessLog.add(c, "توكن الدفع اتسجل");
                } catch (Throwable t) {
                    Health.fail(c, "تسجيل توكن الدفع: " + t.getMessage());
                }
            }
        }, "fcm-token").start();
    }
}
