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

public class FavouritesActivity extends BaseActivity {

    private HadithRepository repo;
    private final List<HadithRepository.Hit> items = new ArrayList<>();
    private BaseAdapter adapter;
    private View empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            repo = HadithRepository.get(this);
        } catch (Exception e) {
            repo = null;
        }
        setScreen(build(), true);
    }

    @Override
    protected int tabIndex() {
        return TAB_FAV;
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.addView(Bars.top(this, getString(R.string.favourites), false));

        ListView list = new ListView(this);
        list.setVerticalScrollBarEnabled(false);   // no grey bar anywhere
        list.setDivider(null);
        list.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 14));
        list.setClipToPadding(false);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return items.size(); }
            @Override public Object getItem(int position) { return items.get(position); }
            @Override public long getItemId(int position) { return position; }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                final HadithRepository.Hit hit = items.get(position);
                LinearLayout wrap = Ui.column(FavouritesActivity.this);
                wrap.addView(Cards.resultRow(FavouritesActivity.this, hit, true,
                        v -> open(hit.id)));
                wrap.setPadding(0, 0, 0, Ui.dp(FavouritesActivity.this, 10));
                return wrap;
            }
        };
        list.setAdapter(adapter);

        // the empty state sits over the list, centred, not pushed to the foot of the page
        android.widget.FrameLayout content = new android.widget.FrameLayout(this);
        content.addView(list, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        empty = Bars.emptyState(this, getString(R.string.empty_favourites),
                getString(R.string.empty_favourites_hint));
        content.addView(empty, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        page.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private void reload() {
        items.clear();
        if (repo != null) {
            try {
                items.addAll(repo.favourites());
            } catch (Exception ignored) {
            }
        }
        if (adapter != null) adapter.notifyDataSetChanged();
        if (empty != null) empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void open(String id) {
        Intent i = new Intent(this, HadithDetailActivity.class);
        i.putExtra(HadithDetailActivity.EXTRA_ID, id);
        startActivity(i);
    }
}
