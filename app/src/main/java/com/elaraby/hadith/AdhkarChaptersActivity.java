package com.elaraby.hadith;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.data.Adhkar;
import com.elaraby.hadith.ui.Ui;
import com.elaraby.hadith.ui.BaseActivity;


/**
 * The book's chapters, in the book's order. Reached from his «أذكار متنوعة» tile (every chapter)
 * and from «أذكار الدعاء» (only the chapters whose title is a supplication), and from the search
 * field in the library, where the same box narrows the list as it is typed.
 *
 * The counts on the rows are the dataset's own number of records per chapter, never a guess.
 */
public class AdhkarChaptersActivity extends BaseActivity {

    public static final String EXTRA_DUAS = "duas_only";
    public static final String EXTRA_SEARCH = "open_search";
    /** only the chapters carrying this theme, as the library row it was opened from */
    public static final String EXTRA_THEME = "theme";
    /** the chapters that no library row claims */
    public static final String EXTRA_REST = "rest";

    private LinearLayout list;
    private EditText box;
    private boolean duasOnly;
    private String theme;
    private boolean rest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Adhkar.load(this);
        duasOnly = getIntent().getBooleanExtra(EXTRA_DUAS, false);
        theme = getIntent().getStringExtra(EXTRA_THEME);
        rest = getIntent().getBooleanExtra(EXTRA_REST, false);
        setScreen(build(), false);
        fill("");
        if (getIntent().getBooleanExtra(EXTRA_SEARCH, false) && box != null) {
            box.requestFocus();
        }
    }

    private View build() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(bar, this, 12, 10, 12, 8);

        ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setBackground(Ui.round(this, R.color.brand, 999));
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView title = Ui.text(this, duasOnly ? "أذكار الدعاء" : "أذكار متنوعة", 17,
                R.color.brand, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        bar.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(bar);

        box = new EditText(this);
        box.setHint("ابحث في الأذكار");
        box.setSingleLine(true);
        box.setInputType(InputType.TYPE_CLASS_TEXT);
        box.setTextSize(14);
        box.setTextColor(Ui.color(this, R.color.text_primary));
        box.setHintTextColor(Ui.color(this, R.color.text_muted));
        box.setTypeface(Ui.cairo(this));
        box.setBackground(Ui.stroked(this, R.color.surface, 22, R.color.gold_edge, 1));
        Ui.pad(box, this, 16, 10, 16, 10);
        box.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) { fill(s.toString()); }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.setMargins(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 10));
        page.addView(box, bp);

        ScrollView scroll = Ui.scroll(this);
        scroll.setFillViewport(true);
        list = Ui.column(this);
        Ui.pad(list, this, 16, 0, 16, 16);
        scroll.addView(list);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private void fill(String query) {
        if (list == null) return;
        list.removeAllViews();
        String q = normalize(query.trim());
        int shown = 0;
        for (Adhkar.Chapter ch : Adhkar.chapters()) {
            if (duasOnly && !isDua(ch)) continue;
            String t = Adhkar.themeOf(ch.num);
            if (theme != null && !theme.equals(t)) continue;
            if (rest && (ch.num == 27 || Adhkar.T_SLEEP.equals(t) || Adhkar.T_PRAYER.equals(t)
                    || Adhkar.T_DUA.equals(t))) continue;
            if (!q.isEmpty() && !matches(ch, q)) continue;
            list.addView(row(ch));
            shown++;
        }
        if (shown == 0) {
            TextView none = Ui.text(this, "لا ذكر بهذا البحث", 14, R.color.text_muted, false);
            none.setGravity(Gravity.CENTER);
            Ui.pad(none, this, 0, 24, 0, 0);
            list.addView(none);
        }
    }

    /** the book's own supplication chapters: their titles begin with الدعاء */
    private boolean isDua(Adhkar.Chapter ch) {
        return normalize(ch.title).startsWith("الدعاء");
    }

    private boolean matches(Adhkar.Chapter ch, String q) {
        if (normalize(ch.title).contains(q)) return true;
        for (Adhkar.Dhikr d : ch.items) {
            if (normalize(d.text).contains(q)) return true;
            if (normalize(d.textFor("evening")).contains(q)) return true;
        }
        return false;
    }

    /** comparison only: strip the vowel marks so a plain-typed search still finds the record */
    private String normalize(String s) {
        if (s == null) return "";
        return s.replaceAll("[\u0617-\u061A\u064B-\u0652\u0670\u06D6-\u06ED\u0640]", "")
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي');
    }

    private View row(Adhkar.Chapter ch) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.stroked(this, R.color.surface, 16, R.color.gold_edge, 1));
        Ui.pad(row, this, 14, 12, 14, 12);

        TextView t = Ui.text(this, ch.title, 14.5f, R.color.text_primary, true);
        t.setTypeface(Ui.naskh(this));
        row.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView n = Ui.text(this, com.elaraby.hadith.tasbih.Digits.ar(ch.dhikrCount()), 13, R.color.brand, true);
        row.addView(n);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(lp);
        row.setOnClickListener(v -> {
            Intent i = new Intent(this, AdhkarChapterActivity.class);
            i.putExtra(AdhkarChapterActivity.EXTRA_CHAPTER, ch.num);
            i.putExtra(AdhkarChapterActivity.EXTRA_TITLE, ch.title);
            startActivity(i);
        });
        return row;
    }
}
