package com.elaraby.hadith.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** A reminder fired: show it, then put the same slot back for its next time. */
public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String kind = intent.getStringExtra("kind");
        int index = intent.getIntExtra("index", 0);
        if (kind == null) return;
        try {
            Notifier.show(context, kind, index);
        } catch (Exception ignored) {
        }
        try {
            Scheduler.schedule(context, kind, index);
        } catch (Exception ignored) {
        }
    }
}
