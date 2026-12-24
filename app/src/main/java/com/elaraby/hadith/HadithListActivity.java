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
import com.elaraby.hadith.ui.Cards;
import com.elaraby.hadith.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/** The hadiths of one باب (or of a whole كتاب when bab is 0). */
public class HadithListActivity extends BaseActivity {

    public static final String EXTRA_COLL = "coll";
    public static final String EXTRA_KITAB = "kitab_n";
    public static final String EXTRA_BAB = "bab_n";
    public static final String EXTRA_TITLE = "title";

    private static final int PAGE = 200;
    private BaseAdapter adapterRef;

    private final List<HadithRepository.Hit> items = new ArrayList<>();
    private String coll = HadithRepository.BUKHARI;
    private int kitabN, babN, total;
    private boolean loadingMore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String c = getIntent().getStringExtra(EXTRA_COLL);
        if (c != null) coll = c;
        kitabN = getIntent().getIntExtra(EXTRA_KITAB, 1);
        babN = getIntent().getIntExtra(EXTRA_BAB, 0);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title == null) title = getString(R.string.hadiths);
        try {
            HadithRepository repo = HadithRepository.get(this);
            total = repo.countInBab(coll, kitabN, babN);
            items.addAll(repo.byBab(coll, kitabN, babN, PAGE, 0));
        } catch (Exception ignored) {
        }
        setScreen(build(title), false);
    }

    private View build(String title) {
        LinearLayout page = Ui.column(this);
        page.addView(Bars.top(this, title, true));

        ListView list = new ListView(this);
        list.setVerticalScrollBarEnabled(false);   // he asked for the grey bar to be gone
        list.setDivider(null);
        list.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 14));
        list.setClipToPadding(false);
        adapterRef = new BaseAdapter() {
            @Override public int getCount() { return items.size(); }
            @Override public Object getItem(int position) { return items.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                final HadithRepository.Hit hit = items.get(position);
                LinearLayout wrap = Ui.column(HadithListActivity.this);
                wrap.setPadding(0, 0, 0, Ui.dp(HadithListActivity.this, 10));
                wrap.addView(Cards.resultRow(HadithListActivity.this, hit, true,
                        v -> open(hit.id)));
                return wrap;
            }
        };
        list.setAdapter(adapterRef);
        list.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {}
            @Override public void onScroll(android.widget.AbsListView v, int first, int visible, int count) {
                if (count > 0 && first + visible >= count - 4) loadMore();
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** A باب can hold more than one page; keep pulling as the reader reaches the end. */
    private void loadMore() {
        if (loadingMore || items.size() >= total) return;
        loadingMore = true;
        final int offset = items.size();
        new Thread(() -> {
            List<HadithRepository.Hit> more;
            try {
                more = HadithRepository.get(this).byBab(coll, kitabN, babN, PAGE, offset);
            } catch (Exception e) {
                more = new ArrayList<>();
            }
            final List<HadithRepository.Hit> res = more;
            runOnUiThread(() -> {
                loadingMore = false;
                if (res.isEmpty()) { total = items.size(); return; }
                items.addAll(res);
                if (adapterRef != null) adapterRef.notifyDataSetChanged();
            });
        }).start();
    }

    private void open(String id) {
        Intent i = new Intent(this, HadithDetailActivity.class);
        i.putExtra(HadithDetailActivity.EXTRA_ID, id);
        startActivity(i);
    }
}
