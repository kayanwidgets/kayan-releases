package com.elaraby.hadith;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

/**
 * مصادر التطبيق: كل نص في التطبيق يُنسب إلى طبعته أو إلى الملف الذي أُخذ منه،
 * صفًّا صفًّا، حتى يعرف القارئ من أين جاءت كل كلمة.
 */
public class SourcesActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(build());
    }

    private View build() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.color(this, R.color.bg));
        root.addView(Bars.top(this, getString(R.string.sources), true));

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 18, 8, 18, 28);
        scroll.addView(body);

        body.addView(section(R.string.sources_narrations));
        body.addView(card(new String[][]{
                {getString(R.string.src_bukhari_name), getString(R.string.src_bukhari_use)},
                {getString(R.string.src_muslim_name), getString(R.string.src_muslim_use)},
                {getString(R.string.src_vowel_muslim_name), getString(R.string.src_vowel_muslim_use)},
                {getString(R.string.src_vowel_irshad_name), getString(R.string.src_vowel_irshad_use)},
        }));

        body.addView(section(R.string.sources_sharh));
        body.addView(card(new String[][]{
                {getString(R.string.src_fath_name), getString(R.string.src_fath_use)},
                {getString(R.string.src_umdat_name), getString(R.string.src_umdat_use)},
                {getString(R.string.src_irshad_name), getString(R.string.src_irshad_use)},
                {getString(R.string.src_ibnbattal_name), getString(R.string.src_ibnbattal_use)},
                {getString(R.string.src_nawawi_name), getString(R.string.src_nawawi_use)},
                {getString(R.string.src_maziri_name), getString(R.string.src_maziri_use)},
        }));

        body.addView(section(R.string.sources_other));
        body.addView(card(new String[][]{
                {getString(R.string.src_takhrij_name), getString(R.string.src_takhrij_use)},
                {getString(R.string.src_quran_name), getString(R.string.src_quran_use)},
                {getString(R.string.src_benefits_name), getString(R.string.src_benefits_use)},
                {getString(R.string.src_asbab_name), getString(R.string.src_asbab_use)},
        }));

        TextView foot = Ui.caption(this, getString(R.string.sources_foot));
        Ui.margin(foot, this, 0, 14, 0, 0);
        body.addView(foot);

        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private TextView section(int res) {
        TextView t = Ui.text(this, getString(res), 12.5f, R.color.text_muted, true);
        Ui.margin(t, this, 4, 16, 4, 6);
        return t;
    }

    private View card(String[][] rows) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.round(this, R.color.surface, 16));
        Ui.pad(card, this, 14, 6, 14, 6);
        for (int i = 0; i < rows.length; i++) {
            LinearLayout row = Ui.column(this);
            Ui.pad(row, this, 0, 10, 0, 10);
            row.addView(Ui.text(this, rows[i][0], 13.5f, R.color.text_primary, true));
            Ui.spacer(this, 4);
            row.addView(Ui.caption(this, rows[i][1]));
            card.addView(row);
            if (i < rows.length - 1) {
                View line = new View(this);
                line.setBackgroundColor(Ui.color(this, R.color.gold_edge_soft));
                card.addView(line, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1))));
            }
        }
        return card;
    }
}
