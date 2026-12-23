package com.elaraby.hadith.ui;

import android.app.Activity;
import android.graphics.PorterDuff;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.elaraby.hadith.R;

/** Top bar and small reusable controls. */
public final class Bars {

    private Bars() {}

    public static LinearLayout top(Activity a, String title, boolean back) {
        LinearLayout bar = Ui.row(a);
        bar.setBackgroundColor(Ui.color(a, R.color.bg));
        Ui.pad(bar, a, 12, 12, 12, 8);
        if (back) {
            ImageView iv = Ui.icon(a, R.drawable.ic_back, 26);
            // the asset points left; in RTL the back arrow points right
            iv.setRotation(180f);
            iv.setColorFilter(Ui.color(a, R.color.text_primary), PorterDuff.Mode.SRC_IN);
            iv.setOnClickListener(v -> a.finish());
            bar.addView(iv);
        }
        TextView t = Ui.text(a, title, 18, R.color.text_primary, true);
        t.setTypeface(Ui.naskh(a));
        t.setTextSize(21);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.setMarginStart(Ui.dp(a, 12));
        bar.addView(t, tp);

        View spacer = new View(a);
        bar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        return bar;
    }

    public static View action(Activity a, LinearLayout bar, int iconRes, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(a);
        ImageView iv = Ui.icon(a, iconRes, 22);
        iv.setColorFilter(Ui.color(a, R.color.text_primary), PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22));
        p.gravity = Gravity.CENTER;
        f.addView(iv, p);
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
        f.setOnClickListener(click);
        bar.addView(f);
        return f;
    }

    /** A 3D icon action: kept in its own colours, no tint. */
    public static View actionArt(Activity a, LinearLayout bar, int iconRes, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(a);
        ImageView iv = Ui.icon(a, iconRes, 26);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26));
        p.gravity = Gravity.CENTER;
        f.addView(iv, p);
        f.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 44)));
        f.setOnClickListener(click);
        bar.addView(f);
        return f;
    }

    /** Rounded pill button used for filters and actions. */
    public static TextView pill(Activity a, String label, boolean selected) {
        TextView t = Ui.text(a, label, 13,
                selected ? R.color.chip_selected_text : R.color.text_secondary, selected);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(a, 16), Ui.dp(a, 9), Ui.dp(a, 16), Ui.dp(a, 9));
        t.setBackground(selected ? Ui.round(a, R.color.chip_selected, 20)
                : Ui.round(a, R.color.chip_bg, 20));
        return t;
    }

    public static View emptyState(Activity a, String title, String hint) {
        LinearLayout l = Ui.column(a);
        l.setGravity(Gravity.CENTER);
        Ui.pad(l, a, 32, 48, 32, 48);
        ImageView icon = Ui.icon(a, R.drawable.ic_book, 56);
        icon.setAlpha(0.5f);
        l.addView(icon, new LinearLayout.LayoutParams(Ui.dp(a, 56), Ui.dp(a, 56)));
        TextView t = Ui.text(a, title, 17, R.color.text_primary, true);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(a, 16);
        l.addView(t, tp);
        if (hint != null) {
            TextView h = Ui.text(a, hint, 13, R.color.text_secondary, false);
            h.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams hp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            hp.topMargin = Ui.dp(a, 8);
            l.addView(h, hp);
        }
        return l;
    }
}
