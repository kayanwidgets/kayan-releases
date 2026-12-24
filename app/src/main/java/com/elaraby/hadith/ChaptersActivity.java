package com.elaraby.hadith;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;

import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.ListRow;
import com.elaraby.hadith.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/** The أبواب of one كتاب. */
public class ChaptersActivity extends BaseActivity {

    public static final String EXTRA_COLL = "coll";
    public static final String EXTRA_KITAB = "kitab_n";
    public static final String EXTRA_TITLE = "kitab_title";

    private final List<HadithRepository.Bab> chapters = new ArrayList<>();
    private String coll = HadithRepository.BUKHARI;
    private int kitabN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String c = getIntent().getStringExtra(EXTRA_COLL);
        if (c != null) coll = c;
        kitabN = getIntent().getIntExtra(EXTRA_KITAB, 1);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title == null) title = getString(R.string.chapters);
        try {
            chapters.addAll(HadithRepository.get(this).babs(coll, kitabN));
        } catch (Exception ignored) {
        }
        setScreen(build(title), false);
    }

    private View build(String title) {
        LinearLayout page = Ui.column(this);
        page.addView(Bars.top(this, title, true));

        ListView list = new ListView(this);
        list.setVerticalScrollBarEnabled(false);   // no grey bar anywhere
        list.setDivider(null);
        list.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 14));
        list.setClipToPadding(false);
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return chapters.size(); }
            @Override public Object getItem(int position) { return chapters.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                final HadithRepository.Bab ch = chapters.get(position);
                LinearLayout wrap = Ui.column(ChaptersActivity.this);
                wrap.setPadding(0, 0, 0, Ui.dp(ChaptersActivity.this, 8));
                // a باب with no title in the data is shown as what it is, never
                // as an invented "باب 0"
                // an untitled باب reads as a note under a neutral title, never as a
                // missing field and never as an invented "باب 0"
                String name = ch.title.isEmpty() ? getString(R.string.bab_untitled_short) : ch.title;
                String sub = (ch.title.isEmpty() ? getString(R.string.bab_untitled_note) + " · " : "")
                        + com.elaraby.hadith.tasbih.Digits.ar(ch.count) + " حديث";
                wrap.addView(ListRow.build(ChaptersActivity.this, name, sub, true, v -> open(ch)));
                return wrap;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private void open(HadithRepository.Bab ch) {
        Intent i = new Intent(this, HadithListActivity.class);
        i.putExtra(HadithListActivity.EXTRA_COLL, coll);
        i.putExtra(HadithListActivity.EXTRA_KITAB, kitabN);
        i.putExtra(HadithListActivity.EXTRA_BAB, ch.n);
        i.putExtra(HadithListActivity.EXTRA_TITLE, ch.title.isEmpty() ? getString(R.string.bab_untitled) : ch.title);
        startActivity(i);
    }
}
