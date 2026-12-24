package com.elaraby.hadith.daily;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.elaraby.hadith.notify.Scheduler;

/**
 * Alarms do not survive a reboot, and they are wrong the moment the clock or
 * the time zone changes: put every reminder back in all three cases.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            DailyScheduler.ensureScheduled(context);
            Scheduler.rescheduleAll(context);
            AdhkarAuto.scheduleAll(context);
        }
    }
}
