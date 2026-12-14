package com.abdullah.mudirinst;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Crash.install(this);
        Crash.upload(this);
        try {
            Api.init(this);
            SessLog.init(this);
            Dev.ensure(this);
            Pair.migrate(this);
            WatcherService.channels(this);
            Keeper.arm(this);
            // توكن الدفع: بينادى بالانعكاس لأن الملف موجود في بناء Gradle بس
            try {
                Class.forName("com.abdullah.mudirinst.PushStart")
                        .getMethod("ensure", android.content.Context.class)
                        .invoke(null, this);
            } catch (Throwable ignored) {
            }
        } catch (Throwable e) {
            SessLog.add(this, "بدء التطبيق: " + e);
        }
        // طابور النتايج بيتفرّغ أول ما التطبيق يفتح، مش بس لما الستريم يتصل.
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Outbox.flush(App.this);
                } catch (Throwable ignored) {
                }
                try {
                    Inflight.reconcile(App.this);
                } catch (Throwable ignored) {
                }
            }
        }, "boot").start();
        Net.watch(this);
    }
}
