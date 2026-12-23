package com.elaraby.hadith.ui;

import android.app.Activity;
import android.graphics.PorterDuff;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.elaraby.hadith.R;

/** One row in a book / chapter list. */
public final class ListRow {

    private ListRow() {}

    public static View build(Activity a, String title, String subtitle, boolean arrow,
                             View.OnClickListener click) {
        LinearLayout row = Ui.row(a);
        row.setBackground(Ui.stroked(a, R.color.surface, 16, R.color.divider, 1));
        row.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));

        LinearLayout col = Ui.column(a);
        col.addView(Ui.text(a, title, 14.5f, R.color.text_primary, true));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = Ui.text(a, subtitle, 11.5f, R.color.text_muted, false);
            Ui.margin(s, a, 0, 2, 0, 0);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (arrow) {
            ImageView iv = Ui.icon(a, R.drawable.ic_back, 18);
            iv.setRotation(180f);
            iv.setColorFilter(Ui.color(a, R.color.text_muted), PorterDuff.Mode.SRC_IN);
            row.addView(iv);
        }
        row.setOnClickListener(click);
        return row;
    }
}
