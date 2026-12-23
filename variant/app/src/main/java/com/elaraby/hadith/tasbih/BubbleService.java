package com.elaraby.hadith.tasbih;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.ui.Ui;
import com.elaraby.hadith.R;

/**
 * The real floating tasbih: a SYSTEM_ALERT_WINDOW view over other apps, kept alive by a
 * foreground service. Drag to move, tap to count.
 */
public final class BubbleService extends Service {

    public static final String CHANNEL = "tasbih_bubble";
    public static final int NOTIFICATION_ID = 4711;

    /** the circle's floor and ceiling, in dp of diameter: it is always square */
    private static final int MIN_W = 240;
    private static final int MAX_W = 340;
    private static final int DEFAULT_W = 280;

    private WindowManager window;
    private CirclePanelView panel;
    private WindowManager.LayoutParams params;
    private TasbihStore store;
    private int sizeW = MIN_W;

    public static boolean running;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        store = new TasbihStore(this);
        window = (WindowManager) getSystemService(WINDOW_SERVICE);
        startInForeground();
        addBubble();
        running = true;
    }

    private void startInForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL,
                        getString(R.string.bubble_channel), NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, BubbleService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.i3_tasbih_counter)
                .setContentTitle(getString(R.string.bubble_title))
                .setContentText(getString(R.string.bubble_text))
                .setOngoing(true)
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(null,
                        getString(R.string.bubble_stop), stop).build());
        startForeground(NOTIFICATION_ID, b.build());
    }

    private void addBubble() {
        int saved = store.bubbleSize();
        sizeW = saved >= MIN_W && saved <= MAX_W ? saved : DEFAULT_W;
        panel = new CirclePanelView(this);
        panel.setNight(isNight());
        panel.setListener(new CirclePanelView.Listener() {
            @Override public void onCount() { tap(); }
            @Override public void onChangeDhikr() { pickDhikr(); }
            @Override public void onClose() { stopSelf(); }
            @Override public void onDragBy(int dx, int dy) {
                params.x += dx;
                params.y += dy;
                try { window.updateViewLayout(panel, params); } catch (Exception ignored) { }
            }
            @Override public void onDragEnd() {
                store.setBubbleX(params.x);
                store.setBubbleY(params.y);
            }
            @Override public void onResize(float factor) { resize(factor); }
        });

        params = new WindowManager.LayoutParams(
                Ui.dp(this, sizeW), Ui.dp(this, sizeW),
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = store.bubbleX();
        params.y = store.bubbleY();
        refresh();
        // the page or the picker can change the dhikr and the count while the bubble is up
        store.prefs().registerOnSharedPreferenceChangeListener(prefsListener);
        try {
            window.addView(panel, params);
        } catch (Exception ignored) {
            stopSelf();
        }
    }

    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener prefsListener =
            (prefs, key) -> refresh();

    /** opens the dhikr list in the app; the bubble stays and follows the pick */
    private void pickDhikr() {
        try {
            android.content.Intent i = new android.content.Intent(this,
                    com.elaraby.hadith.DhikrPickerActivity.class);
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    /** Rebuilds the circle from the store: dhikr name, count, goal and the lit beads. */
    private void refresh() {
        if (panel == null) return;
        panel.setNight(isNight());
        java.util.List<Dhikr> all = Dhikr.all(store.customJson());
        int idx = Math.max(0, Math.min(all.size() - 1, store.dhikrIndex()));
        Dhikr d = all.get(idx);
        int c = store.count();
        int t = store.target();
        panel.setState(d.text, c, t, Digits.ar(c), getString(R.string.bubble_target, Digits.ar(t)));
    }

    private void resize(float factor) {
        int next = Math.max(MIN_W, Math.min(MAX_W, Math.round(sizeW * factor)));
        if (next == sizeW || params == null) return;
        sizeW = next;
        params.width = Ui.dp(this, sizeW);
        params.height = Ui.dp(this, sizeW);
        try { window.updateViewLayout(panel, params); } catch (Exception ignored) { }
        store.setBubbleSize(sizeW);
    }

    private boolean isNight() {
        return (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private void tap() {
        int c = store.tap();
        refresh();
        // the same completion alert as the page: once per lap, even in the background
        if (c >= store.target() && store.goalAlert() && !store.goalShown()) {
            store.setGoalShown(true);
            try {
                android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v != null) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        v.vibrate(android.os.VibrationEffect.createWaveform(
                                new long[]{0, 90, 90, 90, 90, 240}, -1));
                    } else {
                        v.vibrate(new long[]{0, 90, 90, 90, 90, 240}, -1);
                    }
                }
            } catch (Throwable ignored) {
            }
            com.elaraby.hadith.notify.Notifier.tasbihGoal(this, store.target());
        }
        if (store.vibrate()) {
            try {
                android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v != null && Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(android.os.VibrationEffect.createOneShot(18,
                            android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "stop".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        try { store.prefs().unregisterOnSharedPreferenceChangeListener(prefsListener); } catch (Throwable ignored) { }
        if (panel != null) {
            try {
                window.removeView(panel);
            } catch (Exception ignored) {
            }
            panel = null;
        }
        stopForeground(true);
        super.onDestroy();
    }

    public static void start(Context c) {
        Intent i = new Intent(c, BubbleService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(i);
        else c.startService(i);
    }
}
