package com.abdullah.mudirinst;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بيتنادى في وقت الجدولة، وبيسلّم الشغل لـSchedule عشان يحترم وضع الموافقة. */
public class ScheduleReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Schedule.ACTION.equals(intent.getAction())) {
            return;
        }
        String id = intent.getStringExtra("id");
        if (id == null || id.isEmpty()) {
            return;
        }
        try {
            Schedule.fire(context, id);
        } catch (Exception e) {
            Audit.add(context, id, "sched", "جدولة", "خطأ: " + e.getMessage());
        }
    }
}
