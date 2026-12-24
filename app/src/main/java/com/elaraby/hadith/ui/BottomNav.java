package com.elaraby.hadith.ui;

import android.content.Context;
import android.graphics.PorterDuff;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.elaraby.hadith.R;

/**
 * Five-tab bottom bar in his order: home, adhkar, favourites, search, settings. Adhkar is the new
 * item and carries the raised circle. The bar keeps its height; only the circle lifts.
 */
public final class BottomNav {

    private BottomNav() {}

    public static View build(final BaseActivity a, int selected) {
        LinearLayout bar = Ui.row(a);
        bar.setBackgroundColor(Ui.color(a, R.color.nav_bg));
        bar.setElevation(Ui.dp(a, 12));
        bar.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 8));
        int[] icons = {R.drawable.i3_home, R.drawable.i3_misbaha, R.drawable.i3_bookmark,
                R.drawable.i3_search, R.drawable.i3_settings};
        int[] labels = {R.string.home, R.string.adhkar, R.string.favourites, R.string.search,
                R.string.settings};
        for (int i = 0; i < icons.length; i++) {
            final int tab = i;
            LinearLayout item = Ui.column(a);
            item.setGravity(Gravity.CENTER);
            item.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            // the file marks the open tab with its label alone: every icon keeps its colour, no ring
            ImageView ic = Ui.icon(a, icons[i], 28);
            ic.setAlpha(i == selected ? 1f : 0.72f);
            item.addView(ic);
            TextView tv = Ui.text(a, a.getString(labels[i]), 10.5f,
                    i == selected ? R.color.brand : R.color.text_muted, i == selected);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tp.topMargin = Ui.dp(a, 3);
            item.addView(tv, tp);
            item.setOnClickListener(v -> {
                if (tab != selected) a.openTab(tab);
            });
            bar.addView(item);
        }
        return bar;
    }
}
