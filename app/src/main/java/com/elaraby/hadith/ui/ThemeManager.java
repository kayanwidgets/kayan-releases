package com.elaraby.hadith.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

/**
 * Light / dark / follow-system. The chosen mode is applied by handing the
 * activity a context whose uiMode is fixed, so values/ vs values-night/ and
 * drawable/ vs drawable-night/ resolve by themselves: one colour system, no
 * per-view switching code.
 */
public final class ThemeManager {

    public static final String PREFS = "settings";
    public static final String KEY_THEME = "theme_mode";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";
    public static final String AUTO = "auto";

    private ThemeManager() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String mode(Context ctx) {
        return prefs(ctx).getString(KEY_THEME, AUTO);
    }

    public static void setMode(Context ctx, String mode) {
        prefs(ctx).edit().putString(KEY_THEME, mode).apply();
    }

    public static final String KEY_SPEED = "playback_speed";
    /** the recitation speed the reader chose: 1x to 2.5x, pitch untouched */
    public static final float[] SPEEDS = {1f, 1.25f, 1.5f, 2f, 2.5f};
    public static final float DEFAULT_SPEED = 1.5f;   // he heard 2x as too fast

    public static float speed(Context ctx) {
        float v = prefs(ctx).getFloat(KEY_SPEED, DEFAULT_SPEED);
        for (float s : SPEEDS) if (Math.abs(s - v) < 0.01f) return s;
        return DEFAULT_SPEED;
    }

    public static void setSpeed(Context ctx, float v) {
        prefs(ctx).edit().putFloat(KEY_SPEED, v).apply();
    }

    public static boolean isDark(Context ctx) {
        String m = mode(ctx);
        if (DARK.equals(m)) return true;
        if (LIGHT.equals(m)) return false;
        int night = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * The largest system font scale this layout supports. Above it the app keeps its own
     * geometry and draws at this scale, so a very large setting cannot squeeze the screens
     * apart. Below it the user's setting is honoured as-is.
     */
    public static final float MAX_FONT_SCALE = 1.3f;

    /** Reading text (hadith body, adhkar, matn) may follow the system setting further than the chrome. */
    public static final float MAX_READING_SCALE = 2.0f;

    /** The system scale before it was capped, kept so reading text can go past the cap. */
    private static float rawScale = 1f;

    /** Context with the chosen mode and the supported font scale forced into the configuration. */
    public static Context wrap(Context base) {
        // The Application wraps the context first and caps the scale at MAX_FONT_SCALE, so a
        // later call sees the capped value. Keep the largest scale ever seen: that is the
        // user's own setting, and reading text is allowed to follow it further.
        float raw = base.getResources().getConfiguration().fontScale;
        if (raw > rawScale) rawScale = raw;
        if (rawScale <= 0) rawScale = 1f;
        String m = mode(base);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        boolean changed = false;
        if (!AUTO.equals(m)) {
            cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                    | (DARK.equals(m) ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
            changed = true;
        }
        if (cfg.fontScale > MAX_FONT_SCALE) {
            cfg.fontScale = MAX_FONT_SCALE;
            changed = true;
        }
        if (!changed) return base;
        Context ctx = base.createConfigurationContext(cfg);
        if (cfg.fontScale > 0) {
            android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
            dm.scaledDensity = dm.density * cfg.fontScale;
        }
        return ctx;
    }

    /** Multiplier that takes a reading text size from the capped scale to the user's own, up to 2.0. */
    public static float readingFactor(Context ctx) {
        float raw = rawScale;
        if (raw <= 0) raw = fontScale(ctx);
        float capped = Math.min(raw, MAX_FONT_SCALE);
        float want = Math.min(raw, MAX_READING_SCALE);
        if (capped <= 0) return 1f;
        return want / capped;
    }

    /** The scale the app is actually drawing at. */
    public static float fontScale(Context ctx) {
        float f = ctx.getResources().getConfiguration().fontScale;
        return f <= 0 ? 1f : Math.min(f, MAX_FONT_SCALE);
    }
}
