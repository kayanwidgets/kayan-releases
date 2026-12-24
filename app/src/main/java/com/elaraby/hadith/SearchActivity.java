package com.elaraby.hadith;

import android.content.Context;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.Cards;
import com.elaraby.hadith.ui.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SearchActivity extends BaseActivity {

    private static final int PAGE = 200;
    public static final String EXTRA_QUERY = "query";

    private HadithRepository repo;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private int generation;

    private EditText input;
    private ListView list;
    private TextView count;
    private TextView promptLine;
    private View clearBtn;
    private View empty;
    private String filter = HadithRepository.ALL;
    private String sort = HadithRepository.SORT_RELEVANCE;
    private String babFilter = null;
    private final List<HadithRepository.Hit> raw = new ArrayList<>();
    private boolean loadingMore;
    private int totalMatches;
    private String lastQuery = "";
    private final List<HadithRepository.Hit> hits = new ArrayList<>();
    private Adapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            repo = HadithRepository.get(this);
        } catch (Exception e) {
            repo = null;
        }
        setScreen(build(), true);
        String preset = getIntent().getStringExtra(EXTRA_QUERY);
        if (preset != null && !preset.isEmpty()) {
            input.setText(preset);
            input.setSelection(input.getText().length());
            input.post(() -> input.scrollTo(0, 0));
            runSearch(preset);
        }
        input.requestFocus();
        // focusing and placing the caret before the first layout can leave the field
        // scrolled far past its own text (a million pixels, measured), so only the last
        // character shows at the edge. Whenever the text fits the field, the scroll is
        // forced back to the start of the line, on every layout, not just the first.
        input.post(() -> {
            if (input.getLayout() != null && input.getLayout().getLineWidth(0) <= input.getWidth()) {
                input.scrollTo(0, 0);
            }
        });
        input.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        }, 200);
    }

    @Override
    protected int tabIndex() {
        return TAB_SEARCH;
    }

    private View build() {
        LinearLayout page = Ui.column(this);

        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(head, this, 12, 12, 12, 0);
        ImageView back = Ui.icon(this, R.drawable.ic_back, 26);
        back.setRotation(180f);
        back.setColorFilter(Ui.color(this, R.color.text_primary), PorterDuff.Mode.SRC_IN);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = Ui.text(this, getString(R.string.search_results_title), 20, R.color.text_primary, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView lensTop = Ui.icon(this, R.drawable.i3_search, 30);
        lensTop.setOnClickListener(v -> input.requestFocus());
        head.addView(lensTop);
        page.addView(head);

        LinearLayout bar = Ui.row(this);
        Ui.pad(bar, this, 12, 10, 12, 8);

        FrameLayout box = new FrameLayout(this);
        box.setBackground(Ui.stroked(this, R.color.surface, 16, R.color.divider, 1));
        box.setMinimumHeight(Ui.dp(this, 48));
        LinearLayout.LayoutParams bp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.weight = 1f;
        bp.setMarginStart(Ui.dp(this, 10));

        input = new EditText(this);
        input.setId(R.id.search_input);
        input.setHintTextColor(Ui.color(this, R.color.text_muted));
        input.setTextColor(Ui.color(this, R.color.text_primary));
        input.setTextSize(14);
        input.setBackground(null);
        // The field never scrolls: it wraps. A single-line EditText keeps a horizontal scroll
        // offset, and that offset is the only way the letters can end up outside the drawn
        // area, which is exactly what 0.7.2 did (caret visible, nothing else). With wrapping
        // and no horizontal scrolling there is no offset anywhere in the drawing path, and a
        // query longer than the field stays readable to its last letter.
        input.setSingleLine(true);
        input.setHorizontallyScrolling(false);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        // after the wrapping calls, not before: they re-apply the input type, which puts the
        // default typeface back and drops Cairo
        input.setTypeface(Ui.cairo(this));
        // RIGHT, not START: the query starts at the right edge whatever the system language is
        input.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        // the field carries no icon of its own; the text sits inside its own padding,
        // clear of the clear button's lane, so a long query stays readable while typing
        input.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 8));
        LinearLayout field = Ui.row(this);
        field.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(field, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        input.setMinHeight(Ui.dp(this, 48));
        field.addView(input, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView clear = Ui.icon(this, R.drawable.i3_close, 20);
        clear.setOnClickListener(v -> {
            input.setText("");
            raw.clear();
            hits.clear();
            babFilter = null;
            adapter.notifyDataSetChanged();
            count.setText("");
            empty.setVisibility(View.VISIBLE);
            input.requestFocus();
        });
        clearBtn = clear;
        clear.setVisibility(View.GONE);
        // the clear button gets its own lane beside the text, not a layer on top of it:
        // laid over the field it cut into the first characters of the query
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                Ui.dp(this, 44), Ui.dp(this, 48));
        field.addView(clear, clp);

        bar.addView(box, bp);

        // المواضيع: one tap from search, same row as the field
        TextView topics = Ui.text(this, getString(R.string.topics), 11f, R.color.brand, true);
        topics.setTypeface(Ui.cairo(this));
        topics.setGravity(Gravity.CENTER);
        topics.setSingleLine(true);
        topics.setBackground(Ui.goldFrame(this, R.color.surface, 16));
        Ui.pad(topics, this, 9, 0, 9, 0);
        topics.setOnClickListener(v -> startActivity(new Intent(this, TopicsActivity.class)));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                Ui.dp(this, 78), Ui.dp(this, 48));
        tp.setMarginStart(Ui.dp(this, 8));
        tp.setMarginEnd(Ui.dp(this, 2));
        bar.addView(topics, tp);
        page.addView(bar);

        LinearLayout chips = Ui.row(this);
        Ui.pad(chips, this, 14, 2, 14, 8);
        final String[] labels = {getString(R.string.filter_all), getString(R.string.bukhari), getString(R.string.muslim)};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView p = Bars.pill(this, labels[i], i == 0);
            p.setOnClickListener(v -> {
                filter = idx == 0 ? HadithRepository.ALL
                        : (idx == 1 ? HadithRepository.BUKHARI : HadithRepository.MUSLIM);
                for (int k = 0; k < chips.getChildCount(); k++) {
                    TextView child = (TextView) chips.getChildAt(k);
                    boolean sel = k == idx;
                    child.setBackground(sel ? Ui.round(this, R.color.chip_selected, 20)
                            : Ui.round(this, R.color.chip_bg, 20));
                    child.setTextColor(Ui.color(this, sel ? R.color.chip_selected_text : R.color.text_secondary));
                }
                runSearch(input.getText().toString());
            });
            p.setMaxLines(1);
            p.setGravity(Gravity.CENTER);
            p.setAutoSizeTextTypeUniformWithConfiguration(8, 13, 1,
                    android.util.TypedValue.COMPLEX_UNIT_SP);
            p.setPadding(Ui.dp(this, 8), Ui.dp(this, 9), Ui.dp(this, 8), Ui.dp(this, 9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(Ui.dp(this, 6));
            chips.addView(p, lp);
        }
        page.addView(chips);

        // the field itself carries no placeholder any more: this line says what to
        // type, and it can wrap instead of being clipped by the field
        promptLine = Ui.text(this, getString(R.string.search_prompt), 12,
                R.color.text_muted, false);
        promptLine.setGravity(Gravity.CENTER);
        Ui.pad(promptLine, this, 18, 8, 18, 0);
        page.addView(promptLine);

        // his count pill: rounded, purple, centred under the search field
        count = Ui.text(this, "", 13, R.color.on_brand, true);
        count.setGravity(android.view.Gravity.CENTER);
        count.setBackground(Ui.round(this, R.color.brand, 20));
        Ui.pad(count, this, 22, 9, 22, 9);
        count.setVisibility(View.GONE);
        LinearLayout pillWrap = Ui.row(this);
        pillWrap.setGravity(android.view.Gravity.CENTER);
        Ui.pad(pillWrap, this, 16, 4, 16, 10);
        pillWrap.addView(count);
        page.addView(pillWrap);

        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        list = new ListView(this);
        list.setVerticalScrollBarEnabled(false);   // no grey bar anywhere
        list.setDivider(null);
        list.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 28));
        list.setClipToPadding(false);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {}
            @Override public void onScroll(android.widget.AbsListView v, int first, int visible, int total) {
                if (total > 0 && first + visible >= total - 4) loadMore();
            }
        });
        content.addView(list);

        empty = Bars.emptyState(this, getString(R.string.no_results), getString(R.string.no_results_hint));
        content.addView(empty);
        page.addView(content);

        // the mockup's two pill buttons: both wired to real behaviour
        LinearLayout tools = Ui.row(this);
        tools.setGravity(Gravity.CENTER);
        Ui.pad(tools, this, 14, 6, 14, 10);
        TextView sortPill = Bars.pill(this, getString(R.string.sort), false);
        sortPill.setOnClickListener(v -> showSort());
        TextView filterPill = Bars.pill(this, getString(R.string.filter), false);
        filterPill.setOnClickListener(v -> showFilter());
        LinearLayout.LayoutParams pp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.setMarginEnd(Ui.dp(this, 10));
        tools.addView(sortPill, pp);
        tools.addView(filterPill);
        page.addView(tools);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                if (clearBtn != null) clearBtn.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
                main.removeCallbacks(pending);
                main.postDelayed(pending, 220);
            }
        });
        input.setOnEditorActionListener((v, actionId, event) -> {
            main.removeCallbacks(pending);
            runSearch(input.getText().toString());
            return true;
        });
        return page;
    }

    private final Runnable pending = new Runnable() {
        @Override public void run() { runSearch(input.getText().toString()); }
    };


    /** الرقم لو البحث كله أرقام (عربية أو لاتينية)، وإلا -1 */
    private static int numberInQuery(String q) {
        if (q == null) return -1;
        String t = q.trim();
        if (t.isEmpty()) return -1;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch >= '0' && ch <= '9') b.append(ch);
            else if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + (ch - '\u0660')));
            else return -1;
        }
        try { return Integer.parseInt(b.toString()); } catch (NumberFormatException e) { return -1; }
    }

    private void runSearch(final String q) {
        final int gen = ++generation;
        final String f = filter;
        final String s0 = sort;
        lastQuery = q == null ? "" : q;
        com.elaraby.hadith.ui.Cards.setSearchedNumber(numberInQuery(q));
        loadingMore = false;
        if (q == null || q.trim().isEmpty() || repo == null) {
            hits.clear();
            adapter.notifyDataSetChanged();
            count.setText("");
            empty.setVisibility(View.VISIBLE);
            return;
        }
        worker.execute(() -> {
            List<HadithRepository.Hit> found;
            int total;
            try {
                found = repo.search(q, f, s0, PAGE, 0);
                total = repo.countMatches(q, f);
                // a book or chapter name can match without any body match: the header must not say zero
                if (total < found.size()) total = found.size();
            } catch (Exception e) {
                found = new ArrayList<>();
                total = 0;
            }
            final List<HadithRepository.Hit> res = found;
            final int t = total;
            main.post(() -> {
                if (gen != generation) return;
                raw.clear();
                raw.addAll(res);
                totalMatches = t;
                applyBab();
                adapter.notifyDataSetChanged();
                count.setText(t == 0 ? "" : getString(R.string.found_count,
                        com.elaraby.hadith.tasbih.Digits.ar(t)));
                count.setVisibility(t == 0 ? View.GONE : View.VISIBLE);
                // once he has typed, the instruction line is dead weight: it is the
                // difference between one whole result card and a sliver when the
                // keyboard is up
                if (promptLine != null) {
                    promptLine.setVisibility(q.trim().isEmpty() ? View.VISIBLE : View.GONE);
                }
                empty.setVisibility(hits.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    /** The list is a window on a longer result set: pull the next page as the reader reaches the end. */
    private void loadMore() {
        if (loadingMore || repo == null) return;
        if (lastQuery.trim().isEmpty()) return;
        if (raw.size() >= totalMatches) return;
        final int gen = generation;
        final String f = filter;
        final String s0 = sort;
        final int offset = raw.size();
        loadingMore = true;
        worker.execute(() -> {
            List<HadithRepository.Hit> more;
            try {
                more = repo.search(lastQuery, f, s0, PAGE, offset);
            } catch (Exception e) {
                more = new ArrayList<>();
            }
            final List<HadithRepository.Hit> res = more;
            main.post(() -> {
                loadingMore = false;
                if (gen != generation) return;
                if (res.isEmpty()) {
                    totalMatches = raw.size();
                    return;
                }
                for (HadithRepository.Hit h : res) {
                    boolean dup = false;
                    for (HadithRepository.Hit e : raw) if (e.id.equals(h.id)) { dup = true; break; }
                    if (!dup) raw.add(h);
                }
                applyBab();
            });
        });
    }

    private void applyBab() {
        hits.clear();
        if (babFilter == null) {
            hits.addAll(raw);
        } else {
            for (HadithRepository.Hit h : raw) {
                if (babFilter.equals(h.babTitle)) hits.add(h);
            }
        }
        adapter.notifyDataSetChanged();
        boolean emptyNow = hits.isEmpty();
        empty.setVisibility(emptyNow ? View.VISIBLE : View.GONE);
        if (raw.isEmpty()) {
            count.setText("");
            count.setVisibility(View.GONE);
        } else if (babFilter != null) {
            count.setText(getString(R.string.found_count,
                    com.elaraby.hadith.tasbih.Digits.ar(hits.size())));
            count.setVisibility(View.VISIBLE);
        }
    }

    private void showSort() {
        final String[] labels = {getString(R.string.sort_relevance), getString(R.string.sort_recent),
                getString(R.string.sort_number), getString(R.string.sort_collection)};
        final String[] values = {HadithRepository.SORT_RELEVANCE, HadithRepository.SORT_RECENT,
                HadithRepository.SORT_NUMBER, HadithRepository.SORT_COLLECTION};
        int checked = 0;
        for (int i = 0; i < values.length; i++) if (values[i] == sort) checked = i;
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.sort)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    sort = values[which];
                    babFilter = null;
                    d.dismiss();
                    runSearch(input.getText().toString());
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showFilter() {
        final List<String> babs = new ArrayList<>();
        for (HadithRepository.Hit h : raw) {
            String b = h.babTitle == null ? "" : h.babTitle.trim();
            if (!b.isEmpty() && !babs.contains(b)) babs.add(b);
        }
        if (babs.size() < 2) {
            // nothing to narrow down: say so instead of showing an empty control
            android.widget.Toast.makeText(this, getString(R.string.filter_none), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        final String[] labels = new String[babs.size() + 1];
        labels[0] = getString(R.string.all_babs);
        for (int i = 0; i < babs.size(); i++) labels[i + 1] = babs.get(i);
        int checked = 0;
        if (babFilter != null) {
            int idx = babs.indexOf(babFilter);
            if (idx >= 0) checked = idx + 1;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.filter_bab)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    babFilter = which == 0 ? null : babs.get(which - 1);
                    d.dismiss();
                    applyBab();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return hits.size(); }
        @Override public Object getItem(int position) { return hits.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            HadithRepository.Hit hit = hits.get(position);
            View v = Cards.resultRow(SearchActivity.this, hit, true, lastQuery, x -> open(hit.id));
            LinearLayout wrap = Ui.column(SearchActivity.this);
            // a hadith that does not contain his word, but sits in a chapter whose title does,
            // says so instead of looking like a wrong result
            if (hit.fromBab) {
                TextView chip = Ui.text(SearchActivity.this, getString(R.string.from_bab), 11,
                        R.color.text_muted, true);
                chip.setGravity(Gravity.START);
                Ui.margin(chip, SearchActivity.this, 8, 0, 0, 4);
                wrap.addView(chip);
            }
            wrap.addView(v, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            wrap.setPadding(0, 0, 0, Ui.dp(SearchActivity.this, 10));
            return wrap;
        }
    }

    private void open(String id) {
        Intent i = new Intent(this, HadithDetailActivity.class);
        i.putExtra(HadithDetailActivity.EXTRA_ID, id);
        startActivity(i);
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
