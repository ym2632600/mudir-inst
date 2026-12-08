package com.abdullah.mudirinst;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Crash.install(this);
        Crash.upload(this);
        Exit.check(this);
        try {
            Api.init(this);
            SessLog.init(this);
            Dev.ensure(this);
            Pair.migrate(this);
            WatcherService.channels(this);
        } catch (Throwable e) {
            SessLog.add(this, "بدء التطبيق: " + e);
        }
    }
}
