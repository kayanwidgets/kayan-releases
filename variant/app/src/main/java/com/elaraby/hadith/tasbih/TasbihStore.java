package com.elaraby.hadith.tasbih;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the tasbih keeps between runs: SharedPreferences only, so a killed
 * process loses nothing and there is no write race with the counter.
 */
public final class TasbihStore {

    private static final String FILE = "tasbih";

    private static final String K_COUNT = "count";
    private static final String K_TARGET = "target";
    private static final String K_DHIKR = "dhikr_index";
    private static final String K_CUSTOM = "custom_dhikr";
    private static final String K_TOTAL = "total";
    private static final String K_GOAL_SHOWN = "goal_shown";
    private static final String K_LAST_AT = "last_session_at";
    private static final String K_SESSIONS = "sessions";
    private static final String K_VIBRATE = "vibrate";
    private static final String K_CLICK = "click";
    private static final String K_GOAL_ALERT = "goal_alert";
    private static final String K_BUBBLE_X = "bubble_x";
    private static final String K_BUBBLE_Y = "bubble_y";
    private static final String K_BUBBLE_COLOR = "bubble_color";
    private static final String K_BUBBLE_SIZE = "bubble_size";
    private static final String K_BUBBLE_ALPHA = "bubble_alpha";
    private static final String K_BUBBLE_SHOW_COUNT = "bubble_show_count";
    private static final String K_BUBBLE_PAUSED = "bubble_paused";

    private final SharedPreferences p;

    public TasbihStore(Context c) {
        p = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public android.content.SharedPreferences prefs() { return p; }

    public int count() { return p.getInt(K_COUNT, 0); }
    public int target() { return Math.max(1, p.getInt(K_TARGET, 33)); }
    public int dhikrIndex() { return p.getInt(K_DHIKR, 0); }
    public String customJson() { return p.getString(K_CUSTOM, ""); }
    public int total() { return p.getInt(K_TOTAL, 0); }
    public long lastSessionAt() { return p.getLong(K_LAST_AT, 0); }
    public boolean vibrate() { return p.getBoolean(K_VIBRATE, true); }
    public boolean click() { return p.getBoolean(K_CLICK, true); }
    public boolean goalAlert() { return p.getBoolean(K_GOAL_ALERT, true); }

    public int bubbleX() { return p.getInt(K_BUBBLE_X, 24); }
    public int bubbleY() { return p.getInt(K_BUBBLE_Y, 240); }
    public int bubbleColor() { return p.getInt(K_BUBBLE_COLOR, 0xFF4B1E8C); }
    public int bubbleSize() { return p.getInt(K_BUBBLE_SIZE, 64); }
    public int bubbleAlpha() { return p.getInt(K_BUBBLE_ALPHA, 92); }
    public boolean bubbleShowCount() { return p.getBoolean(K_BUBBLE_SHOW_COUNT, true); }
    public boolean bubblePaused() { return p.getBoolean(K_BUBBLE_PAUSED, false); }

    public void setCount(int v) {
        int n = Math.max(0, v);
        if (n == 0) p.edit().putBoolean(K_GOAL_SHOWN, false).apply();
        p.edit().putInt(K_COUNT, n).apply();
    }
    public void setTarget(int v) { p.edit().putInt(K_TARGET, Math.max(1, v)).apply(); }
    public void setDhikrIndex(int v) {
        p.edit().putInt(K_DHIKR, Math.max(0, v)).putBoolean(K_GOAL_SHOWN, false).apply();
    }

    /** The completion mark is shown once per section, not on every lap. */
    public boolean goalShown() { return p.getBoolean(K_GOAL_SHOWN, false); }

    public void setGoalShown(boolean v) { p.edit().putBoolean(K_GOAL_SHOWN, v).apply(); }
    public void setCustomJson(String v) { p.edit().putString(K_CUSTOM, v == null ? "" : v).apply(); }
    public void setVibrate(boolean v) { p.edit().putBoolean(K_VIBRATE, v).apply(); }
    public void setClick(boolean v) { p.edit().putBoolean(K_CLICK, v).apply(); }
    public void setGoalAlert(boolean v) { p.edit().putBoolean(K_GOAL_ALERT, v).apply(); }

    public void setBubbleX(int v) { p.edit().putInt(K_BUBBLE_X, v).apply(); }
    public void setBubbleY(int v) { p.edit().putInt(K_BUBBLE_Y, v).apply(); }
    public void setBubbleColor(int v) { p.edit().putInt(K_BUBBLE_COLOR, v).apply(); }
    public void setBubbleSize(int v) { p.edit().putInt(K_BUBBLE_SIZE, v).apply(); }
    public void setBubbleAlpha(int v) { p.edit().putInt(K_BUBBLE_ALPHA, v).apply(); }
    public void setBubbleShowCount(boolean v) { p.edit().putBoolean(K_BUBBLE_SHOW_COUNT, v).apply(); }
    public void setBubblePaused(boolean v) { p.edit().putBoolean(K_BUBBLE_PAUSED, v).apply(); }

    /** One tap: keeps the running count and the lifetime total in step. */
    public synchronized int tap() {
        int c = count() + 1;
        p.edit().putInt(K_COUNT, c).putInt(K_TOTAL, total() + 1)
                .putLong(K_LAST_AT, System.currentTimeMillis()).apply();
        return c;
    }

    /** Reset to zero, banking the finished session in the log first. */
    public synchronized void reset() {
        int c = count();
        if (c > 0) {
            List<Session> s = sessions();
            s.add(0, new Session(System.currentTimeMillis(), c));
            while (s.size() > 50) s.remove(s.size() - 1);
            saveSessions(s);
        }
        // the goal mark belongs to the session being closed: a fresh count must be able to
        // reach the goal and hear about it again, otherwise the alert fires once in a lifetime
        p.edit().putInt(K_COUNT, 0).putBoolean(K_GOAL_SHOWN, false)
                .putLong(K_LAST_AT, System.currentTimeMillis()).apply();
    }

    public static final class Session {
        public final long at;
        public final int count;

        public Session(long at, int count) {
            this.at = at;
            this.count = count;
        }
    }

    public List<Session> sessions() {
        List<Session> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(p.getString(K_SESSIONS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                out.add(new Session(o.optLong("at", 0), o.optInt("count", 0)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void saveSessions(List<Session> list) {
        JSONArray arr = new JSONArray();
        for (Session s : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("at", s.at);
                o.put("count", s.count);
                arr.put(o);
            } catch (Exception ignored) {
            }
        }
        p.edit().putString(K_SESSIONS, arr.toString()).apply();
    }

    public void clearSessions() {
        // commit, not apply: the screen re-reads these the moment the dialog closes
        p.edit().putString(K_SESSIONS, "[]").putInt(K_TOTAL, 0)
                .putLong(K_LAST_AT, 0).putBoolean(K_GOAL_SHOWN, false).commit();
    }
}
