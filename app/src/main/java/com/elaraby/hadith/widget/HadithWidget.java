package com.elaraby.hadith.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

import com.elaraby.hadith.HadithDetailActivity;
import com.elaraby.hadith.R;
import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.daily.DailyPicker;

/**
 * حديث اليوم on the launcher: the day's hadith, the same words as the card in
 * the app, refreshed at midnight, tap opens that hadith.
 */
public class HadithWidget extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.elaraby.hadith.WIDGET_REFRESH";

    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(c, mgr, id);
        DailyAlarm.scheduleNext(c);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager mgr, int id, Bundle options) {
        update(c, mgr, id);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(c);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(c, HadithWidget.class));
            for (int id : ids) update(c, mgr, id);
            DailyAlarm.scheduleNext(c);
        }
    }

    static void update(Context c, AppWidgetManager mgr, int id) {
        Bundle o = mgr.getAppWidgetOptions(id);
        int minW = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        boolean small = minW > 0 && minW < 180;
        mgr.updateAppWidget(id, build(c, small));
    }

    /**
     * The widget's contents for a given cell size. A RemoteViews layout cannot be
     * relied on for a font that carries the ﷺ ligature, so the widget writes the
     * honourific out in full instead of risking an empty box on the launcher.
     */
    public static RemoteViews build(Context c, boolean small) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_hadith);

        Hadith h = null;
        try {
            h = DailyPicker.today(c);
        } catch (Exception ignored) {
        }
        if (h == null) {
            v.setTextViewText(R.id.widget_label, c.getString(R.string.hadith_of_day));
            v.setTextViewText(R.id.widget_body, c.getString(R.string.no_data));
            v.setTextViewText(R.id.widget_meta, "");
        } else {
            v.setTextViewText(R.id.widget_label, c.getString(R.string.hadith_of_day));
            v.setTextViewText(R.id.widget_body, body(h.text, small ? 110 : 300));
            String meta = com.elaraby.hadith.ui.Cards.sourceName(c, h.coll)
                    + (!small && !h.citation().isEmpty()
                        ? " · " + c.getString(R.string.number) + " " + com.elaraby.hadith.prayer.PrayerTimes.digits(h.citation()) : "");
            v.setTextViewText(R.id.widget_meta, meta);

            Intent open = new Intent(c, HadithDetailActivity.class);
            open.putExtra(HadithDetailActivity.EXTRA_ID, h.id);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            v.setOnClickPendingIntent(R.id.widget_root,
                    PendingIntent.getActivity(c, 0, open, flags));
        }

        // the widget follows the app's own theme, not the launcher's
        boolean night = com.elaraby.hadith.ui.ThemeManager.DARK
                .equals(com.elaraby.hadith.ui.ThemeManager.mode(c));
        // The widget follows the app's own two palettes.
        v.setInt(R.id.widget_root, "setBackgroundColor", night ? 0xFF170B2B : 0xFFFBF4E4);
        v.setTextColor(R.id.widget_label, night ? 0xFFD9B8FF : 0xFF4B1E8C);
        v.setTextColor(R.id.widget_body, night ? 0xFFF3ECFF : 0xFF2B1745);
        v.setTextColor(R.id.widget_meta, night ? 0xFFE8C766 : 0xFF8A6A1F);
        v.setTextViewTextSize(R.id.widget_body, android.util.TypedValue.COMPLEX_UNIT_SP, small ? 12f : 14f);

        return v;
    }

    /** Cuts on a word boundary, so the last visible line is never a half word. */
    static String body(String s, int max) {
        if (s == null) return "";
        String t = WidgetText.forWidget(s).trim();
        if (t.length() <= max) return t;
        String cut = t.substring(0, max);
        int sp = cut.lastIndexOf(' ');
        if (sp > 0) cut = cut.substring(0, sp);   // always end on a whole word
        return cut.trim() + "…";
    }
}
