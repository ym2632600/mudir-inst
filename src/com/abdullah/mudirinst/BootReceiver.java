package com.abdullah.mudirinst;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/* loaded from: classes.dex */
public class BootReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
            Schedule.arm(context);
        } catch (Exception ignored) {
        }
        try {
            Keeper.arm(context);
        } catch (Exception ignored) {
        }
        if (Tasks.enabled(context)) {
            try {
                WatcherService.start(context);
            } catch (Exception unused) {
            }
        }
    }
}
