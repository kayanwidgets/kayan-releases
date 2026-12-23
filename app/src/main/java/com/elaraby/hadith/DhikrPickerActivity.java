package com.elaraby.hadith;

import android.app.AlertDialog;
import android.graphics.PorterDuff;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.elaraby.hadith.tasbih.Dhikr;
import com.elaraby.hadith.tasbih.TasbihStore;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

import java.util.List;

/** The dhikr list: grouped, searchable, each entry with its source and default target. */
public class DhikrPickerActivity extends BaseActivity {

    private TasbihStore store;
    private List<Dhikr> all;
    private LinearLayout list;
    private String query = "";

    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new TasbihStore(this);
        all = Dhikr.all(store.customJson());
        setScreen(build(), false);
        fill();
    }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.color(this, R.color.bg));

        LinearLayout page = Ui.column(this);
        root.addView(page, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pad(bar, this, 14, 12, 14, 6);

        ImageView back = Ui.icon(this, R.drawable.ic_back, 24);
        back.setRotation(180f);
        back.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        FrameLayout backWrap = new FrameLayout(this);
        backWrap.setBackground(Ui.round(this, R.color.brand, 22));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
        blp.gravity = Gravity.CENTER;
        backWrap.addView(back, blp);
        backWrap.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        backWrap.setOnClickListener(v -> finish());
        bar.addView(backWrap);

        TextView title = Ui.text(this, "الأذكار", 17, R.color.brand, true);
        title.setTypeface(Ui.naskh(this));
        title.setGravity(Gravity.CENTER);
        title.setBackground(Ui.goldFrame(this, R.color.surface, 20));
        Ui.pad(title, this, 18, 10, 18, 10);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.setMarginStart(Ui.dp(this, 10));
        bar.addView(title, tp);

        page.addView(bar);

        EditText search = new EditText(this);
        search.setHint("ابحث في الأذكار");
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setTextSize(14);
        search.setTextColor(Ui.color(this, R.color.text_primary));
        search.setHintTextColor(Ui.color(this, R.color.text_secondary));
        search.setTypeface(Ui.cairo(this));
        search.setBackground(Ui.stroked(this, R.color.surface, 16, R.color.gold_edge, 1));
        Ui.pad(search, this, 14, 10, 14, 10);
        search.setId(1001);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) {
                query = s == null ? "" : s.toString().trim();
                fill();
            }
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.setMargins(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        page.addView(search, sp);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setFillViewport(true);
        list = Ui.column(this);
        Ui.pad(list, this, 14, 4, 14, 10);
        sv.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout add = Ui.row(this);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.goldFrame(this, R.color.brand, 18));
        Ui.pad(add, this, 16, 13, 16, 13);
        TextView addLabel = Ui.text(this, "أضف ذكرك", 15, R.color.on_brand, true);
        addLabel.setTypeface(Ui.naskh(this));
        add.addView(addLabel);
        add.setOnClickListener(v -> addCustom());
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.setMargins(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 12));
        page.addView(add, ap);

        return root;
    }

    private void fill() {
        if (list == null) return;
        list.removeAllViews();
        String q = norm(query);
        String lastGroup = null;
        int shown = 0;
        for (int i = 0; i < all.size(); i++) {
            Dhikr d = all.get(i);
            if (!q.isEmpty() && !norm(d.text).contains(q) && !norm(d.source).contains(q)
                    && !norm(d.group).contains(q)) {
                continue;
            }
            if (!d.group.equals(lastGroup)) {
                lastGroup = d.group;
                TextView head = Ui.text(this, d.group, 15, R.color.brand, true);
                head.setTypeface(Ui.display(this));
                Ui.pad(head, this, 6, shown == 0 ? 6 : 16, 6, 8);
                list.addView(head);
            }
            list.addView(row(i, d));
            shown++;
        }
        if (shown == 0) {
            TextView t = Ui.text(this, "لا يوجد ذكر بهذا البحث", 14, R.color.text_secondary, false);
            Ui.pad(t, this, 6, 30, 6, 6);
            list.addView(t);
        }
    }

    private View row(final int index, final Dhikr d) {
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.goldFrame(this, R.color.surface, 18));
        Ui.pad(card, this, 14, 12, 14, 12);

        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.START);
        TextView text = Ui.text(this, d.text, 16 * com.elaraby.hadith.ui.ThemeManager.readingFactor(this), R.color.text_primary, true);
        text.setTypeface(Ui.naskh(this));
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        text.setGravity(Gravity.RIGHT);
        text.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(text);

        String src = d.source.isEmpty() ? "ذكر خاص بك" : d.source;
        android.text.SpannableString span = new android.text.SpannableString(src);
        int cut = src.lastIndexOf(' ');
        if (!d.source.isEmpty() && cut > 0) {
            int from = cut + 1, to = src.length();
            span.setSpan(new android.text.style.ForegroundColorSpan(Ui.color(this, R.color.num_ink)),
                    from, to, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            span.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                    from, to, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            span.setSpan(new android.text.style.RelativeSizeSpan(1.15f),
                    from, to, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView source = Ui.caption(this, span);
        source.setTextDirection(View.TEXT_DIRECTION_RTL);
        source.setGravity(Gravity.RIGHT);
        source.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Ui.pad(source, this, 0, 6, 0, 0);
        col.addView(source);
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chip = Ui.text(this, TasbihActivity.ar(d.target), 15, R.color.num_ink, true);
        chip.setTypeface(Ui.naskh(this));
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(Ui.stroked(this, R.color.bg, 14, R.color.gold_edge, 1));
        Ui.pad(chip, this, 10, 6, 10, 6);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMarginStart(Ui.dp(this, 10));
        card.addView(chip, cp);

        boolean selected = index == store.dhikrIndex();
        if (selected) card.setBackground(Ui.goldFrame(this, R.color.surface_alt, 18));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 8));
        card.setLayoutParams(lp);
        card.setOnClickListener(v -> {
            store.setDhikrIndex(index);
            store.setTarget(d.target);
            setResult(RESULT_OK);
            finish();
        });
        return card;
    }

    private void addCustom() {
        EditText in = new EditText(this);
        in.setHint("اكتب الذكر");
        in.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("إضافة ذكر")
                .setView(in)
                .setPositiveButton("إضافة", (dd, w) -> {
                    String t = in.getText().toString().trim();
                    if (t.isEmpty()) return;
                    store.setCustomJson(Dhikr.addCustom(store.customJson(), t));
                    all = Dhikr.all(store.customJson());
                    store.setDhikrIndex(all.size() - 1);
                    store.setTarget(33);
                    fill();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static String norm(String s) {
        if (s == null) return "";
        String t = s.replace('\u064B', ' ').replace('\u064C', ' ').replace('\u064D', ' ')
                .replace('\u064E', ' ').replace('\u064F', ' ').replace('\u0650', ' ')
                .replace('\u0651', ' ').replace('\u0652', ' ').replace('\u0670', ' ')
                .replace('\u0640', ' ');
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه')
                .replace('ى', 'ي').replace('ئ', 'ي').replace('ؤ', 'و');
        return t.replaceAll("\\s+", " ").trim();
    }
}
