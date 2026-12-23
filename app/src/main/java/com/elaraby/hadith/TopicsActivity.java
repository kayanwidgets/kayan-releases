package com.elaraby.hadith;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Topics;
import com.elaraby.hadith.tasbih.Digits;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

import java.util.List;

/** الموضوعات: chapters grouped by a word the source itself uses in its titles. */
public class TopicsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreen(build(), false);
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Ui.color(this, R.color.topic_bg));
        View bar = Bars.top(this, getString(R.string.topics_title), true);
        bar.setBackgroundColor(Ui.color(this, R.color.topic_bg));
        page.addView(bar);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 4, 16, 24);
        sv.addView(body);
        page.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        List<Topics.Topic> topics = Topics.all(this);
        if (topics.isEmpty()) {
            body.addView(Bars.emptyState(this, getString(R.string.no_data),
                    getString(R.string.no_data_hint)));
            return page;
        }

        body.addView(note());
        body.addView(Ui.spacer(this, 14));

        // two per row: a name and what is behind it, nothing that needs a tap to read
        LinearLayout row = null;
        for (int i = 0; i < topics.size(); i++) {
            if (i % 2 == 0) {
                row = Ui.row(this);
                row.setBaselineAligned(false);
                body.addView(row);
                body.addView(Ui.spacer(this, 10));
            }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 1) p.setMarginStart(Ui.dp(this, 10));
            row.addView(tile(topics.get(i)), p);
            if (i % 2 == 0) {
                View gap = new View(this);
                row.addView(gap, new LinearLayout.LayoutParams(Ui.dp(this, 10), 1));
            }
        }
        return page;
    }

    private View note() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.goldFrame(this, R.color.topic_note, 18));
        Ui.pad(card, this, 14, 12, 14, 12);
        TextView t = Ui.text(this, getString(R.string.topics_note), 12.5f,
                R.color.topic_sub, false);
        t.setLineSpacing(Ui.dp(this, 5), 1f);
        card.addView(t);
        return card;
    }

    private View tile(final Topics.Topic t) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.stroked(this, R.color.topic_tile, 16, R.color.topic_edge, 1));
        Ui.pad(card, this, 12, 11, 12, 11);
        card.setGravity(Gravity.CENTER);

        TextView name = Ui.text(this, t.name, 14.5f, R.color.topic_title, true);
        name.setTypeface(Ui.naskh(this));
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(name);

        TextView sub = Ui.text(this, getString(R.string.topics_count,
                Digits.ar(t.chapters), Digits.ar(t.hadiths)), 11.5f, R.color.topic_sub, false);
        sub.setGravity(Gravity.CENTER);
        // shrink to fit rather than wrap or clip: a wrapped «باب · حديث» pair reads
        // worse than the same pair a point smaller
        sub.setMaxLines(1);
        sub.setEllipsize(null);
        sub.setAutoSizeTextTypeUniformWithConfiguration(8, 12, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        sub.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams sp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(this, 3);
        card.addView(sub, sp);

        return card;
    }
}
