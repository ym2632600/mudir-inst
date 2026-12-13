package com.abdullah.mudirinst;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

/**
 * بيتنادى كل ربع ساعة: بيعيد تسليح نفسه الأول، وبعدها بيعمل استعلام حقيقي،
 * ولو الخدمة ميتة بيحاول يرجّعها.
 */
public class KeepReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Keeper.ACTION.equals(intent.getAction())) {
            return;
        }
        final Context c = context.getApplicationContext();
        // التسليح الأول، عشان لو اللي جاي بعده وقع، السلسلة تفضل ماشية.
        Keeper.arm(c);
        final BroadcastReceiver.PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                PowerManager.WakeLock wl = Power.hold(c, 60000L);
                int found = 0;
                try {
                    if (!Tasks.enabled(c) || !Pair.linked(c)) {
                        return;
                    }
                    boolean wasStale = Keeper.stale(c);
                    try {
                        found = WatcherService.pollOnce(c);
                        Keeper.beat(c);
                        Health.ok(c);
                    } catch (Throwable t) {
                        Health.fail(c, "استعلام دوري: " + t.getMessage());
                        Audit.add(c, "keep", "keep", "حارس", "الاستعلام الدوري فشل: " + Pure.shortErr(String.valueOf(t.getMessage())));
                    }
                    if (wasStale) {
                        try {
                            WatcherService.start(c);
                        } catch (Throwable ignored) {
                            // أندرويد ممكن يرفض تشغيل خدمة من الخلفية؛ الاستعلام اللي فوق بيغطي الحالة دي.
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    // لو في شغل بدأ، بنسيب الـWakeLock يخلص وقته لوحده (دقيقة) عشان الثريدز تكمّل.
                    if (found == 0) {
                        Power.release(wl);
                    }
                    try {
                        pending.finish();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }, "keep").start();
    }
}
