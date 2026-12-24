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

/** The كتب of one collection. */
public class BooksActivity extends BaseActivity {

    public static final String EXTRA_COLL = "coll";

    private final List<HadithRepository.Kitab> books = new ArrayList<>();
    private String coll = HadithRepository.BUKHARI;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String c = getIntent().getStringExtra(EXTRA_COLL);
        if (c != null) coll = c;
        try {
            books.addAll(HadithRepository.get(this).kitabs(coll));
        } catch (Exception ignored) {
        }
        String title = HadithRepository.BUKHARI.equals(coll)
                ? getString(R.string.bukhari) : getString(R.string.muslim);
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
            @Override public int getCount() { return books.size(); }
            @Override public Object getItem(int position) { return books.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                final HadithRepository.Kitab b = books.get(position);
                LinearLayout wrap = Ui.column(BooksActivity.this);
                wrap.setPadding(0, 0, 0, Ui.dp(BooksActivity.this, 8));
                wrap.addView(ListRow.build(BooksActivity.this, b.title,
                        com.elaraby.hadith.tasbih.Digits.ar(b.count) + " حديث", true, v -> open(b)));
                return wrap;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private void open(HadithRepository.Kitab b) {
        // Some كتب hold a single un-titled group (the rows before the first باب):
        // there is nothing to choose between, so go straight to the hadiths.
        try {
            List<HadithRepository.Bab> babs = HadithRepository.get(this).babs(coll, b.n);
            if (babs.size() == 1 && babs.get(0).title.isEmpty()) {
                Intent one = new Intent(this, HadithListActivity.class);
                one.putExtra(HadithListActivity.EXTRA_COLL, coll);
                one.putExtra(HadithListActivity.EXTRA_KITAB, b.n);
                one.putExtra(HadithListActivity.EXTRA_BAB, babs.get(0).n);
                one.putExtra(HadithListActivity.EXTRA_TITLE, b.title);
                startActivity(one);
                return;
            }
        } catch (Exception ignored) {
        }
        Intent i = new Intent(this, ChaptersActivity.class);
        i.putExtra(ChaptersActivity.EXTRA_COLL, coll);
        i.putExtra(ChaptersActivity.EXTRA_KITAB, b.n);
        i.putExtra(ChaptersActivity.EXTRA_TITLE, b.title);
        startActivity(i);
    }
}
