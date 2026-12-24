package com.elaraby.hadith.daily;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import com.elaraby.hadith.MainActivity;
import com.elaraby.hadith.AdhkarChapterActivity;
import com.elaraby.hadith.AdhkarListActivity;
import com.elaraby.hadith.R;
import com.elaraby.hadith.ui.ThemeManager;
import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.data.AdhkarOrder;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays one list from start to end with the app closed and the phone locked: every card its own
 * recording, in the order he arranged. A card the dataset has no recording for is passed over
 * rather than given its neighbour's voice.
 */
public class AdhkarPlayService extends Service {

    public static final String CHANNEL = "adhkar_play";
    /** true while a recitation is running, so a screen can show the right button */
    public static volatile boolean running = false;
    /**
     * The record playing right now. A screen that was opened from the notification reads this
     * instead of starting over, so the card it shows is the one the service is actually playing.
     */
    public static volatile String currentId = null;
    /** the service says which record it is on, so the card can follow the run */
    public static final String ACTION_AT = "com.elaraby.hadith.PLAY_AT";
    public static final String ACTION_STATE = "com.elaraby.hadith.PLAY_STATE";
    /** the last record of the list finished: the screen shows «تم بفضل الله» and the phone is told */
    public static final String ACTION_DONE = "com.elaraby.hadith.PLAY_DONE";
    private static final int NOTIF_ID = 7302;

    private MediaPlayer player;
    private PowerManager.WakeLock lock;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private final List<Adhkar.Dhikr> queue = new ArrayList<>();
    private final List<Integer> reps = new ArrayList<>();
    private int at = 0;
    /** which repetition of the current card is playing: the book's count is how many times it is said */
    private int rep = 0;
    private String which = AdhkarAuto.MORNING;
    private String startDhikr;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getStringExtra("which") != null) {
            which = intent.getStringExtra("which");
        }
        if (intent != null && intent.getStringExtra("filter") != null) {
            which = intent.getStringExtra("filter");
        }
        if (intent != null && intent.getStringExtra("start_id") != null) {
            startDhikr = intent.getStringExtra("start_id");
        }
        if (intent != null && "stop".equals(intent.getAction())) {
            // stopping must stop: the player is released here, before anything else can start,
            // and no advance runs, so the next record never begins on its own
            releasePlayer();
            currentId = null;
            state(false);
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        Adhkar.load(this);
        buildQueue();
        if (queue.isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        at = 0;
        rep = 0;
        if (startDhikr != null) {
            for (int k = 0; k < queue.size(); k++) {
                if (startDhikr.equals(queue.get(k).id)) { at = k; break; }
            }
        }
        startInForeground();   // after the queue is known, so the tap can name the record
        playCurrent();
        return START_NOT_STICKY;
    }

    private void buildQueue() {
        queue.clear();
        Adhkar.Chapter ch = Adhkar.chapter(27);
        if (ch == null) return;
        List<Adhkar.Dhikr> list = AdhkarOrder.apply(this, 27, which, ch.items(which));
        for (Adhkar.Dhikr d : list) {
            // تسجيل الصباح لا يُشغَّل في قائمة المساء حين تختلف الصيغة المطبوعة
            if (!d.hasAudioFor(which)) continue;
            queue.add(d);
            reps.add(d.target > 0 ? d.target : 1);
        }
    }


    /**
     * الدوسة على الإشعار تفتح الذكر اللي بيتشغّل دلوقتي، مش الصفحة الرئيسية:
     * الرئيسية ← قائمة الأذكار ← كارت الذكر، فالرجوع بيرجع خطوة خطوة.
     */
    private Notification buildNotification() {
        int pflags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) pflags |= PendingIntent.FLAG_IMMUTABLE;

        Intent card = new Intent(this, AdhkarChapterActivity.class);
        card.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, 27);
        card.putExtra(AdhkarChapterActivity.EXTRA_FILTER, which);
        if (at >= 0 && at < queue.size()) {
            card.putExtra(AdhkarChapterActivity.EXTRA_ID, queue.get(at).id);
        }
        card.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        TaskStackBuilder stack = TaskStackBuilder.create(this);
        stack.addNextIntent(new Intent(this, MainActivity.class));
        stack.addNextIntent(new Intent(this, AdhkarListActivity.class));
        stack.addNextIntent(card);
        PendingIntent pi = stack.getPendingIntent(12, pflags);

        Intent stop = new Intent(this, AdhkarPlayService.class);
        stop.setAction("stop");
        PendingIntent stopPi = PendingIntent.getService(this, 13, stop, pflags);

        String nowTitle = AdhkarAuto.MORNING.equals(which) ? "أذكار الصباح" : "أذكار المساء";
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(nowTitle)
                .setContentText("اضغط للرجوع إلى الذكر الذي يعمل الآن")
                .setOngoing(true)
                .setContentIntent(pi)
                .addAction(new Notification.Action.Builder(null, "إيقاف", stopPi).build())
                .build();
    }

    /** the card on screen changes with every track, so the tap target has to change with it */
    private void refreshNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, buildNotification());
    }

    private void startInForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "تشغيل الأذكار",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("يظهر أثناء تشغيل الأذكار تلقائيًا");
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
        }
        Notification n = buildNotification();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    private void playCurrent() {
        if (at >= queue.size()) {
            // القائمة خلصت: الإشعار بيفضل يطلع حتى لو التطبيق مقفول
            com.elaraby.hadith.notify.Notifier.adhkarDone(this,
                    AdhkarAuto.MORNING.equals(which) ? "أذكار الصباح" : "أذكار المساء");
            Intent done = new Intent(ACTION_DONE);
            done.setPackage(getPackageName());
            sendBroadcast(done);
            state(false);
            stopSelf();
            return;
        }
        Adhkar.Dhikr d = queue.get(at);
        try {
            AssetFileDescriptor afd = getAssets().openFd(d.audioFor(which));
            // one player at a time: a start that arrives while something is playing replaces it
            // instead of stacking a second voice on top
            releasePlayer();
            final MediaPlayer mp = new MediaPlayer();
            player = mp;
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            // a callback from a player we already let go of must not move the queue
            mp.setOnCompletionListener(x -> {
                if (x != player) return;
                releasePlayer();
                advance();
                playCurrent();
            });
            mp.setOnErrorListener((x, what, extra) -> {
                if (x != player) return true;
                releasePlayer();
                advance();
                playCurrent();
                return true;
            });
            mp.prepare();
            mp.start();
            currentId = d.id;
            applySpeed(mp);   // after start(): a pre-start PlaybackParams is dropped on many devices
            state(true);
            refreshNotification();
            Intent now = new Intent(ACTION_AT);
            now.setPackage(getPackageName());
            now.putExtra("id", d.id);
            sendBroadcast(now);
        } catch (Exception e) {
            releasePlayer();
            advance();
            playCurrent();
        }
    }


    /** the reader's speed, with the pitch kept as recorded */
    private void applySpeed(android.media.MediaPlayer mp) {
        if (mp == null || android.os.Build.VERSION.SDK_INT < 23) return;
        float v = ThemeManager.speed(this);
        if (Math.abs(v - 1f) < 0.01f) return;
        try {
            mp.setPlaybackParams(new android.media.PlaybackParams()
                    .setSpeed(v).setPitch(1f));
        } catch (Exception ignored) {
        }
    }

    /** one more turn of the same card while its count lasts, then the next card */
    private void advance() {
        rep++;
        if (at < reps.size() && rep < reps.get(at)) return;
        at++;
        rep = 0;
    }

    private void releasePlayer() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            player.release();
            player = null;
        }
    }

    private void holdWake() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hadith:adhkar-auto");
            lock.setReferenceCounted(false);
            lock.acquire(45 * 60 * 1000L);
        }
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audio != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build())
                    .build();
            audio.requestAudioFocus(focus);
        }
    }

    private void dropWake() {
        if (lock != null && lock.isHeld()) lock.release();
        lock = null;
        if (audio != null && focus != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audio.abandonAudioFocusRequest(focus);
        }
        audio = null;
        focus = null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        holdWake();
    }

    /** tells any open screen whether a recitation is running */
    private void state(boolean on) {
        running = on;
        Intent i = new Intent(ACTION_STATE);
        i.setPackage(getPackageName());
        i.putExtra("playing", on);
        sendBroadcast(i);
    }

    @Override
    public void onDestroy() {
        currentId = null;
        state(false);
        releasePlayer();
        dropWake();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
