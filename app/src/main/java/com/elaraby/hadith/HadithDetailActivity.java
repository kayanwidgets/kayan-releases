package com.elaraby.hadith;

import android.app.AlertDialog;
import android.content.ClipData;
import android.graphics.Bitmap;
import android.net.Uri;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.elaraby.hadith.data.Hadith;
import com.elaraby.hadith.data.HadithExtras;
import com.elaraby.hadith.data.HadithRepository;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Bars;
import com.elaraby.hadith.ui.Cards;
import com.elaraby.hadith.ui.Ui;
import com.elaraby.hadith.share.ShareCard;
import com.elaraby.hadith.share.ShareProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

public class HadithDetailActivity extends BaseActivity {

    public static final String EXTRA_ID = "hadith_id";

    private HadithRepository repo;
    private Hadith hadith;
    private ImageView favIcon;
    private TextView favLabel;
    private HadithExtras.Takhrij takhrij;
    private HadithExtras.Extra extra;
    private HadithExtras.Sharh sharhRow;
    private HadithExtras.Sharh sharhExtraRow;
    private String asbabText;
    private HadithExtras.Sharh sharhThirdRow;
    private HadithExtras.Sharh sharhFourthRow;
    private HadithExtras.Sharh sharhFifthRow;
    private boolean sharhExpected;
    private List<HadithExtras.Parallel> parallels;
    private List<HadithExtras.Narration> narrations;
    private HadithExtras.Narration parentRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String id = getIntent().getStringExtra(EXTRA_ID);
        try {
            repo = HadithRepository.get(this);
            hadith = id == null ? null : repo.get(id);
        } catch (Exception e) {
            hadith = null;
        }
        if (hadith == null) {
            setScreen(Bars.emptyState(this, getString(R.string.no_results), null), false);
            return;
        }
        loadExtras();
        setScreen(build(), false);
    }

    private View build() {
        LinearLayout page = Ui.column(this);

        LinearLayout bar = Bars.top(this, "تفاصيل الحديث", true);
        page.addView(bar);

        ScrollView scroll = Ui.scroll(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout body = Ui.column(this);
        Ui.pad(body, this, 16, 14, 16, 28);
        body.addView(hadithCard());
        Ui.spacer(this, 12);
        body.addView(infoCard());
        if (parentRow != null) {
            Ui.spacer(this, 12);
            body.addView(narrationParentCard());
        }
        if (takhrij != null) {
            Ui.spacer(this, 12);
            body.addView(takhrijCard());
        }
        // Both books show the same card in the same place. A row we hold, a row that says
        // the edition carries nothing, and a row we do not hold at all all land here, so a
        // Bukhari hadith never reads as a different-looking gap from a Muslim one.
        if (sharhRow != null || sharhExpected) {
            Ui.spacer(this, 12);
            body.addView(sharhMainCard());
            if (sharhExtraRow != null && !sharhExtraRow.text.isEmpty()) {
                Ui.spacer(this, 12);
                body.addView(sharhExtraCard());
            }
            if (sharhThirdRow != null && !sharhThirdRow.text.isEmpty()) {
                Ui.spacer(this, 12);
                body.addView(sharhThirdCard());
            }
            if (sharhFourthRow != null && !sharhFourthRow.text.isEmpty()) {
                Ui.spacer(this, 12);
                body.addView(sharhFourthCard());
            }
            if (sharhFifthRow != null && !sharhFifthRow.text.isEmpty()) {
                Ui.spacer(this, 12);
                body.addView(sharhFifthCard());
            }
            if (narrations != null && !narrations.isEmpty()) {
                Ui.spacer(this, 12);
                body.addView(narrationListCard());
            }
            if (sharhRow != null && extraHasContent(extra)) {
                Ui.spacer(this, 12);
                body.addView(sharhCard(getString(R.string.sharh_other_source)));
            }
        } else if (extra != null) {
            Ui.spacer(this, 12);
            body.addView(sharhCard(getString(R.string.sharh)));
        }
        if (asbabText != null && !asbabText.isEmpty()) {
            Ui.spacer(this, 12);
            body.addView(asbabCard());
        }
        if (extra != null && !extra.benefits.isEmpty()) {
            Ui.spacer(this, 12);
            body.addView(benefitsCard());
        }
        if (parallels != null && !parallels.isEmpty()) {
            Ui.spacer(this, 12);
            body.addView(parallelCard());
        }
        scroll.addView(body);
        page.addView(scroll);
        View wave = wave();
        page.addView(wave, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 34)));
        page.addView(actionBar());
        return page;
    }

    /** His purple wave running along the foot of the page, behind the button. */
    private View wave() {
        return new View(this) {
            private final android.graphics.Path path = new android.graphics.Path();
            private final android.graphics.Paint fill = new android.graphics.Paint(
                    android.graphics.Paint.ANTI_ALIAS_FLAG);
            private final android.graphics.Paint line = new android.graphics.Paint(
                    android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                int w = getWidth(), h = getHeight();
                fill.setColor(Ui.color(HadithDetailActivity.this, R.color.brand));
                fill.setAlpha(46);
                line.setColor(Ui.color(HadithDetailActivity.this, R.color.gold));
                line.setAlpha(70);
                line.setStyle(android.graphics.Paint.Style.STROKE);
                line.setStrokeWidth(Ui.dp(HadithDetailActivity.this, 1.5f));

                path.reset();
                path.moveTo(0, h * 0.55f);
                path.cubicTo(w * 0.28f, h * 0.10f, w * 0.62f, h * 0.95f, w, h * 0.42f);
                path.lineTo(w, h);
                path.lineTo(0, h);
                path.close();
                canvas.drawPath(path, fill);

                path.reset();
                path.moveTo(0, h * 0.55f);
                path.cubicTo(w * 0.28f, h * 0.10f, w * 0.62f, h * 0.95f, w, h * 0.42f);
                canvas.drawPath(path, line);
            }
        };
    }

    private View hadithCard() {
        // his first card carries the quill-and-book art in its top corner
        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(Ui.goldFrame(this, R.color.surface, 22));
        frame.setElevation(Ui.dp(this, 3));

        LinearLayout card = Ui.column(this);
        // top padding clears the corner art so the opening words never run under it
        Ui.pad(card, this, 18, 52, 18, 18);
        frame.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout art = Ui.row(this);
        art.setGravity(Gravity.BOTTOM);
        ImageView book = Ui.icon(this, R.drawable.i3_book_open, 40);
        art.addView(book);
        ImageView quill = Ui.icon(this, R.drawable.i3_quill, 34);
        Ui.margin(quill, this, 0, 0, -6, 6);
        art.addView(quill);
        FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.gravity = Gravity.TOP | Gravity.START;
        ap.setMarginStart(Ui.dp(this, 6));
        ap.topMargin = Ui.dp(this, 4);
        frame.addView(art, ap);

        // the hadith opens with its own words, large and purple, as in his design
        String matn = hadith.matn == null ? "" : hadith.matn.replace('\n', ' ').trim();
        String opening = Cards.openingWords(matn.isEmpty() ? hadith.text : matn, 7);
        // the title is the opening of the matn: mark it as cut when it is cut, and do not
        // leave a lone opening quote hanging over a sentence that never closes it
        String whole = (matn.isEmpty() ? hadith.text : matn).trim();
        if (opening.length() < whole.length()) {
            while (opening.endsWith("،") || opening.endsWith(":") || opening.endsWith("؛")) {
                opening = opening.substring(0, opening.length() - 1).trim();
            }
            opening = opening + "…";
        }
        if (opening.startsWith("«") && !opening.endsWith("»") && !opening.endsWith("…»")) {
            opening = opening.substring(1).trim();
        }
        TextView title = Ui.text(this, opening, 24, R.color.brand, true);
        title.setTypeface(Ui.display(this));
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(Ui.dp(this, 4), 1f);
        card.addView(title);

        String meta = Cards.sourceName(this, hadith.coll)
                + (hadith.citation().isEmpty() ? "" : " · " + getString(R.string.number) + " " + com.elaraby.hadith.prayer.PrayerTimes.digits(hadith.citation()));
        TextView metaView = Ui.text(this, meta, 12.5f, R.color.text_secondary, false);
        metaView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams metaLp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        metaLp.topMargin = Ui.dp(this, 8);
        card.addView(metaView, metaLp);

        ImageView rule = new ImageView(this);
        rule.setImageResource(R.drawable.art_divider);
        LinearLayout.LayoutParams rlp = Ui.lp(Ui.dp(this, 150), Ui.dp(this, 12));
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        rlp.topMargin = Ui.dp(this, 10);
        card.addView(rule, rlp);

        TextView text = Ui.text(this, hadith.text, 21 * com.elaraby.hadith.ui.ThemeManager.readingFactor(this), R.color.text_primary, false);
        text.setTypeface(Ui.naskh(this));
        text.setLineSpacing(Ui.dp(this, 12), 1f);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(this, 18);
        card.addView(text, tp);

        // where the vowelized text comes from - one named edition per row
        // the source line belongs under the body only when the body itself is vowelized;
        // for the unspliced rows the block below carries its own source line
        if (!hadith.matnBlock && hadith.matnSrc != null && !hadith.matnSrc.trim().isEmpty()) {
            String line = getString(R.string.tashkeel_from) + " " + hadith.matnSrc.trim()
                    + (hadith.matnRef == null || hadith.matnRef.trim().isEmpty()
                       ? "" : " — " + hadith.matnRef.trim());
            TextView src = Ui.text(this, line, 11.5f, R.color.text_secondary, false);
            src.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 10);
            card.addView(src, slp);
        }

        // the body could not be spliced without changing a letter, so the vowelized
        // matn is shown as its own text, with its own source, not as a replacement
        if (hadith.matnBlock) {
            TextView head = Ui.text(this, getString(R.string.matn_vowelized_title), 13, R.color.brand, true);
            head.setTypeface(Ui.display(this));
            head.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams hlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.topMargin = Ui.dp(this, 18);
            card.addView(head, hlp);

            TextView vmatn = Ui.text(this, hadith.matnVowelized, 20 * com.elaraby.hadith.ui.ThemeManager.readingFactor(this), R.color.text_primary, false);
            vmatn.setTypeface(Ui.naskh(this));
            vmatn.setLineSpacing(Ui.dp(this, 10), 1f);
            vmatn.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams vlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            vlp.topMargin = Ui.dp(this, 8);
            card.addView(vmatn, vlp);

            String vline = getString(R.string.tashkeel_from) + " " + hadith.matnSrc.trim()
                    + (hadith.matnRef == null || hadith.matnRef.trim().isEmpty()
                       ? "" : " — " + hadith.matnRef.trim());
            TextView vsrc = Ui.text(this, vline, 11.5f, R.color.text_secondary, false);
            vsrc.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams vsp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            vsp.topMargin = Ui.dp(this, 6);
            card.addView(vsrc, vsp);
        }
        return frame;
    }

    private View infoCard() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.stroked(this, R.color.surface, 22, R.color.divider, 1));
        Ui.pad(card, this, 18, 4, 18, 4);

        addRow(card, R.drawable.ic_narrator_mono, getString(R.string.narrator), hadith.companion());
        addRow(card, R.drawable.ic_book_mono, getString(R.string.source), Cards.sourceName(this, hadith.coll));
        addRow(card, R.drawable.ic_books_mono, getString(R.string.book), hadith.kitabTitle);
        addRow(card, R.drawable.ic_books_mono, getString(R.string.chapter), hadith.babTitle);
        String chain = hadith.chain();
        if (!chain.isEmpty()) addRow(card, R.drawable.ic_books_mono, "الإسناد", chain);
        return card;
    }

    private void addRow(LinearLayout card, int icon, String label, String value) {
        LinearLayout row = Ui.row(this);
        Ui.pad(row, this, 0, 11, 0, 11);
        row.setGravity(Gravity.TOP);
        row.addView(Ui.icon(this, icon, 20));

        LinearLayout col = Ui.column(this);
        Ui.margin(col, this, 10, 0, 0, 0);
        col.addView(Ui.text(this, label, 11.5f, R.color.text_secondary, false));
        String v = (value == null || value.trim().isEmpty()) ? getString(R.string.not_available) : value;
        TextView val = Ui.text(this, v, 13.5f, R.color.text_primary, false);
        if ("الإسناد".equals(label)) {
            val.setTextSize(12.5f);
            val.setTypeface(Ui.naskh(this));
        }
        col.addView(val);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
        View line = new View(this);
        line.setBackgroundColor(Ui.color(this, R.color.gold_edge_soft));
        card.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1))));
    }

    private void loadExtras() {
        try {
            takhrij = HadithExtras.takhrij(this, hadith.id);
            extra = HadithExtras.extra(this, hadith.id);
            sharhRow = HadithExtras.sharh(this, hadith.id);
            sharhExtraRow = HadithExtras.sharhExtra(this, hadith.id);
            asbabText = HadithExtras.asbab(this, hadith.id);
            sharhThirdRow = HadithExtras.sharhExtra(this, hadith.id, "irshad");
            sharhFourthRow = HadithExtras.sharhExtra(this, hadith.id, "ibnbattal");
            sharhFifthRow = HadithExtras.sharhExtra(this, hadith.id, "maziri");
            sharhExpected = HadithExtras.hasSharh(this, hadith.coll);
            parallels = HadithExtras.parallels(this, hadith.id, 1);
            narrations = HadithExtras.narrations(this, hadith.id, 40);
            parentRow = HadithExtras.parentOf(this, hadith.id);
        } catch (Exception e) {
            takhrij = null;
            extra = null;
            sharhRow = null;
            sharhExtraRow = null;
            asbabText = null;
            sharhThirdRow = null;
            sharhFourthRow = null;
            sharhFifthRow = null;
            parallels = null;
            narrations = null;
            parentRow = null;
        }
    }

    /** التخريج: where the hadith is recorded, with the source's own caveat. */
    private View takhrijCard() {
        LinearLayout card = sourcedCard();
        card.addView(Ui.section(this, getString(R.string.takhrij)));
        Ui.spacer(this, 8);
        if (!takhrij.books.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String b : takhrij.books) {
                if (sb.length() > 0) sb.append("، ");
                sb.append(b);
            }
            if (takhrij.agreed) sb.append(" — متّفق عليه");
            card.addView(Ui.text(this, sb.toString(), 14, R.color.text_primary, false));
        }
        if (!takhrij.caveat.isEmpty()) {
            TextView caveat = Ui.caption(this, takhrij.caveat);
            caveat.setTextSize(11.5f);
            caveat.setAlpha(0.9f);
            Ui.margin(caveat, this, 0, 8, 0, 0);
            card.addView(caveat);
        }
        if (!takhrij.source.isEmpty()) {
            TextView src = Ui.caption(this, getString(R.string.source) + ": " + takhrij.source);
            src.setTextSize(11);
            Ui.margin(src, this, 0, 6, 0, 0);
            card.addView(src);
        }
        return card;
    }

    /** Nothing but Arabic ever reaches the screen: a reason with Latin letters is dropped. */
    private String arabicOnly(String s) {
        if (s == null || s.trim().isEmpty()) return "";
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) return "";
        }
        return s.trim();
    }

    /**
     * الشرح — المنهاج للنووي في مسلم، وفتح الباري لابن حجر في البخاري، وثلاث حالات تختلف
     * عن بعضها بالعين قبل القراءة: شرح لهذا الحديث، شرح لرواية أخرى من مثله، ولا شرح.
     */
    private View sharhMainCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.sharh), R.drawable.ic_book_mono));

        if (sharhRow == null || "none".equals(sharhRow.kind) || sharhRow.text.isEmpty()) {
            Ui.spacer(this, 10);
            // never a bare «غير متوفر»: say which sharh did not cover it here, then why
            String head = hadith != null && "muslim".equals(hadith.coll)
                    ? getString(R.string.sharh_not_here_muslim)
                    : getString(R.string.sharh_not_here_bukhari);
            card.addView(Ui.text(this, head, 14.5f, R.color.text_primary, true));
            // a row that says «none» carries the source's own reason; a row we do not hold
            // at all can only say that it is not there
            String why = sharhRow == null ? getString(R.string.sharh_absent_note)
                    : arabicOnly(sharhRow.reason);
            if (!why.isEmpty()) {
                Ui.spacer(this, 6);
                card.addView(Ui.caption(this, why));
            }
            return card;
        }

        // what the commentary actually covers, said before the text: a note on the chain,
        // on the باب, or on the fuller hadith this narration abridges is never the matn's own
        int scopeNote = 0;
        if ("isnad".equals(sharhRow.scope)) scopeNote = R.string.sharh_scope_isnad;
        else if ("abridged".equals(sharhRow.kind)) scopeNote = R.string.sharh_scope_abridged;
        else if ("bab".equals(sharhRow.kind)) scopeNote = R.string.sharh_scope_bab;
        if (scopeNote != 0) {
            TextView scope = Ui.caption(this, getString(scopeNote));
            Ui.margin(scope, this, 0, 10, 0, 0);
            card.addView(scope);
        }
        if ("shared".equals(sharhRow.kind)) {
            TextView tag = Bars.pill(this, sharhRow.sourceRef > 0
                    ? getString(R.string.sharh_other_narration_num, sharhRow.sourceRef)
                    : getString(R.string.sharh_other_narration), false);
            Ui.margin(tag, this, 0, 10, 0, 0);
            card.addView(tag, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        Ui.spacer(this, 10);
        card.addView(body(sharhRow.text));
        Ui.spacer(this, 12);
        card.addView(Ui.caption(this, getString("bukhari".equals(hadith.coll)
                ? R.string.sharh_credit_bukhari : R.string.sharh_credit_muslim)));
        return card;
    }

    /**
     * الشرح الثاني — عمدة القاري. A card of its own, with its own name and its own
     * edition line: two sharhs are never merged into one text.
     */
    private View sharhExtraCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.sharh2), R.drawable.ic_book_mono));
        Ui.spacer(this, 10);
        card.addView(body(sharhExtraRow.text));
        Ui.spacer(this, 12);
        card.addView(Ui.caption(this, getString(R.string.sharh_credit_umdat)));
        Ui.spacer(this, 4);
        card.addView(Ui.caption(this, getString(R.string.sharh2_edition)));
        return card;
    }

    /** سبب ورود الحديث: the book's own words, with the book and the page under them. */
    private View asbabCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.asbab), R.drawable.ic_book_mono));
        Ui.spacer(this, 10);
        card.addView(body(asbabText));
        Ui.spacer(this, 12);
        card.addView(Ui.caption(this, getString(R.string.asbab_credit)));
        return card;
    }

    /** الشرح الثالث — إرشاد الساري للقسطلاني, its own card and its own name. */
    private View sharhThirdCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.sharh3), R.drawable.ic_book_mono));
        Ui.spacer(this, 10);
        card.addView(body(sharhThirdRow.text));
        Ui.spacer(this, 12);
        card.addView(Ui.caption(this, getString(R.string.sharh_credit_irshad)));
        return card;
    }

    /** الشرح الرابع — شرح ابن بطال, its own card and its own name. */
    /** A narration that belongs under another row: say so, and make the parent one tap away. */
    private View narrationParentCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.narr_this_is_child), R.drawable.ic_book_mono));
        Ui.spacer(this, 8);
        card.addView(body(getString(R.string.narr_child_note, String.valueOf(parentRow.number))));
        Ui.spacer(this, 10);
        TextView open = Ui.text(this, getString(R.string.narr_open_parent, String.valueOf(parentRow.number)),
                13, R.color.brand_deep, true);
        open.setGravity(Gravity.CENTER);
        open.setBackground(Ui.goldFrame(this, R.color.surface, 14));
        Ui.pad(open, this, 12, 8, 12, 8);
        open.setOnClickListener(v -> {
            Intent i = new Intent(this, HadithDetailActivity.class);
            i.putExtra(EXTRA_ID, parentRow.id);
            startActivity(i);
        });
        card.addView(open);
        return card;
    }

    /** Every narration filed under the same printed number, so none of them is orphaned. */
    private View narrationListCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.narr_others), R.drawable.ic_book_mono));
        Ui.spacer(this, 6);
        card.addView(Ui.caption(this, getString(R.string.narr_others_note)));
        for (int k = 0; k < narrations.size(); k++) {
            final HadithExtras.Narration n = narrations.get(k);
            Ui.spacer(this, 10);
            LinearLayout row = Ui.column(this);
            row.setBackground(Ui.round(this, R.color.surface, 12));
            Ui.pad(row, this, 12, 10, 12, 10);
            TextView head = Ui.text(this, getString(R.string.narr_number, String.valueOf(n.number)),
                    12, R.color.brand_deep, true);
            row.addView(head);
            Ui.spacer(this, 4);
            row.addView(Ui.caption(this, n.snippet));
            row.setOnClickListener(v -> {
                Intent i = new Intent(this, HadithDetailActivity.class);
                i.putExtra(EXTRA_ID, n.id);
                startActivity(i);
            });
            card.addView(row);
        }
        return card;
    }

    private View sharhFourthCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.sharh4), R.drawable.ic_book_mono));
        Ui.spacer(this, 10);
        card.addView(body(sharhFourthRow.text));
        Ui.spacer(this, 12);
        card.addView(Ui.caption(this, getString(R.string.sharh_credit_ibnbattal)));
        return card;
    }

    /** الشرح الثاني لمسلم — إكمال المعلم للقاضي عياض, its own card and name. */
    private View sharhFifthCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.sharh5), R.drawable.ic_book_mono));
        Ui.spacer(this, 10);
        card.addView(body(sharhFifthRow.text));
        Ui.spacer(this, 12);
        card.addView(Ui.caption(this, getString(R.string.sharh_credit_iyad)));
        return card;
    }

    /** الشرح والفوائد ومعاني الكلمات والدرجة — only rows the source marks accepted. */
    /** Does the secondary source actually have anything for this row? */
    private boolean extraHasContent(HadithExtras.Extra e) {
        return e != null && !(e.explanation.isEmpty() && e.benefits.isEmpty()
                && e.grade.isEmpty() && e.words.isEmpty());
    }

    private View sharhCard(String header) {
        LinearLayout card = sourcedCard();
        View head = pillHeader(header, R.drawable.ic_book_mono);
        if (!extra.grade.isEmpty()) {
            // The grade sits on the header line, not on a line of its own.
            LinearLayout headRow = Ui.row(this);
            headRow.setGravity(Gravity.CENTER_VERTICAL);
            headRow.addView(head, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            headRow.addView(Bars.pill(this, extra.grade, true));
            card.addView(headRow);
        } else {
            card.addView(head);
        }
        if (!extra.explanation.isEmpty()) {
            Ui.spacer(this, 10);
            card.addView(body(extra.explanation));
        }

        if (!extra.words.isEmpty()) {
            Ui.spacer(this, 12);
            card.addView(label(getString(R.string.word_meanings)));
            for (String[] pair : extra.words) {
                LinearLayout row = Ui.row(this);
                row.setGravity(Gravity.TOP);
                Ui.pad(row, this, 0, 4, 0, 4);
                row.addView(Ui.text(this, pair[0], 13, R.color.brand, true));
                TextView meaning = Ui.text(this, pair[1], 13, R.color.text_primary, false);
                meaning.setTypeface(Ui.naskh(this));
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                mlp.setMarginStart(Ui.dp(this, 10));
                row.addView(meaning, mlp);
                card.addView(row);
            }
        }
        if (!extra.reference.isEmpty()) {
            // The source's bibliography stays available but collapsed: it is a
            // list of editions, and open it buries the explanation.
            Ui.spacer(this, 10);
            final TextView refText = Ui.caption(this, extra.reference);
            refText.setTextSize(11.5f);
            refText.setVisibility(View.GONE);
            Ui.margin(refText, this, 0, 6, 0, 0);
            TextView toggle = Ui.text(this, "المراجع ▾", 12.5f, R.color.brand, true);
            toggle.setOnClickListener(v -> {
                boolean show = refText.getVisibility() != View.VISIBLE;
                refText.setVisibility(show ? View.VISIBLE : View.GONE);
                toggle.setText(show ? "المراجع ▴" : "المراجع ▾");
            });
            card.addView(toggle);
            card.addView(refText);
        }
        if (!extra.source.isEmpty()) {
            Ui.spacer(this, 8);
            TextView credit = Ui.caption(this, getString(R.string.source) + ": " + extra.source);
            credit.setTextSize(11.5f);
            if (!extra.sourceUrl.isEmpty()) {
                credit.setTextColor(Ui.color(this, R.color.brand));
                credit.setOnClickListener(v -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(extra.sourceUrl)));
                    } catch (Exception ignored) {
                    }
                });
            }
            card.addView(credit);
        }
        return card;
    }

    /** الفوائد as a list, each line opened with a gold check. */
    private View benefitsCard() {
        LinearLayout card = sourcedCard();
        card.addView(pillHeader(getString(R.string.benefits), R.drawable.ic_info_mono));
        Ui.spacer(this, 8);
        String[] lines = extra.benefits.split("\n|•");
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.TOP);
            Ui.pad(row, this, 0, 5, 0, 5);
            row.addView(Ui.text(this, "✓", 14, R.color.gold, true));
            TextView text = body(line);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginStart(Ui.dp(this, 8));
            row.addView(text, lp);
            card.addView(row);
        }
        return card;
    }

    /** A purple rounded pill used as a section header inside a card. */
    private View pillHeader(String text, int iconRes) {
        LinearLayout pill = Ui.row(this);
        pill.setBackground(Ui.round(this, R.color.brand, 18));
        Ui.pad(pill, this, 14, 8, 14, 8);
        ImageView ic = Ui.icon(this, iconRes, 16);
        ic.setColorFilter(Ui.color(this, R.color.on_brand), PorterDuff.Mode.SRC_IN);
        pill.addView(ic);
        TextView t = Ui.text(this, text, 14, R.color.on_brand, true);
        Ui.margin(t, this, 8, 0, 0, 0);
        pill.addView(t);
        LinearLayout wrap = Ui.row(this);
        wrap.addView(pill);
        return wrap;
    }

    /** The same hadith as worded in another collection. */
    private View parallelCard() {
        HadithExtras.Parallel p = parallels.get(0);
        LinearLayout card = sourcedCard();
        card.addView(Ui.section(this, "رواية أخرى"));
        Ui.spacer(this, 6);
        card.addView(Ui.caption(this, parallelLabel(p)));
        Ui.spacer(this, 8);
        card.addView(body(p.text));
        return card;
    }

    /** «سنن ابن ماجه · ٣٩» — never the raw id, which is Latin and internal. */
    private String parallelLabel(HadithExtras.Parallel p) {
        String name = HadithExtras.collectionName(p.collection);
        String num = "";
        int colon = p.otherId.indexOf(':');
        if (colon >= 0) {
            String tail = p.otherId.substring(colon + 1);
            try {
                num = com.elaraby.hadith.prayer.PrayerTimes.digits(Integer.parseInt(tail));
            } catch (Exception e) {
                num = "";
            }
        }
        return num.isEmpty() ? name : name + " · " + num;
    }

    private LinearLayout sourcedCard() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.stroked(this, R.color.surface_alt, 22, R.color.divider, 1));
        Ui.pad(card, this, 18, 16, 18, 16);
        return card;
    }

    private TextView label(String text) {
        TextView t = Ui.text(this, text, 13, R.color.text_secondary, true);
        Ui.margin(t, this, 0, 0, 0, 6);
        return t;
    }

    private TextView body(String text) {
        TextView t = Ui.text(this, text, 14.5f, R.color.text_primary, false);
        t.setTypeface(Ui.naskh(this));
        t.setLineSpacing(Ui.dp(this, 8), 1f);
        return t;
    }

    /** «نسخ الحديث» and «مشاركة» side by side, always in reach under the favourite button. */
    private View copyShareRow() {
        LinearLayout row = Ui.row(this);
        View copyBtn = actionPill(R.drawable.i3_copy, getString(R.string.copy_hadith));
        View shareBtn = actionPill(R.drawable.i3_share, getString(R.string.share));
        copyBtn.setOnClickListener(v -> copy());
        shareBtn.setOnClickListener(v -> share());
        row.addView(copyBtn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margin(shareBtn, this, 10, 0, 0, 0);
        row.addView(shareBtn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private View actionPill(int iconRes, String label) {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(Ui.stroked(this, R.color.surface, 22, R.color.gold_edge, 1));
        Ui.pad(pill, this, 8, 10, 8, 10);
        ImageView ic = Ui.icon(this, iconRes, 22);
        // the icon owns its 22dp box and the label gets what is left, so neither can run over
        // the other at a large bold font
        pill.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        TextView t = Ui.text(this, label, 14, R.color.brand, true);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        Ui.margin(t, this, 6, 0, 0, 0);
        pill.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return pill;
    }

    /** One wide purple button, as in his design. */
    private View actionBar() {
        LinearLayout bar = Ui.column(this);
        bar.setBackgroundColor(Ui.color(this, R.color.bg));
        Ui.pad(bar, this, 16, 8, 16, 18);

        LinearLayout btn = Ui.row(this);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.round(this, R.color.brand, 26));
        Ui.pad(btn, this, 18, 15, 18, 15);
        favIcon = Ui.icon(this, R.drawable.i3_bookmark, 22);
        btn.addView(favIcon);
        favLabel = Ui.text(this, getString(R.string.add_favourite), 15, R.color.on_brand, true);
        Ui.margin(favLabel, this, 10, 0, 0, 0);
        btn.addView(favLabel);
        btn.setOnClickListener(v -> toggleFavourite());
        bar.addView(btn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Ui.spacer(this, 10);
        bar.addView(copyShareRow(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tintFav();
        return bar;
    }

    private void tintFav() {
        if (favIcon == null) return;
        favIcon.setImageResource(R.drawable.i3_bookmark);
        favIcon.setAlpha(hadith.favourite ? 1f : 0.75f);
        favLabel.setText(hadith.favourite ? R.string.remove_favourite : R.string.add_favourite);
    }

    private void toggleFavourite() {
        hadith.favourite = !hadith.favourite;
        repo.setFavourite(hadith.id, hadith.coll, hadith.favourite);
        tintFav();
        Toast.makeText(this, hadith.favourite ? R.string.added_favourite : R.string.removed_favourite,
                Toast.LENGTH_SHORT).show();
    }

    private String shareText() {
        StringBuilder sb = new StringBuilder();
        sb.append(hadith.text).append("\n\n");
        sb.append(Cards.sourceName(this, hadith.coll));
        if (!hadith.citation().isEmpty()) {
            sb.append(" · ").append(getString(R.string.number)).append(" ").append(com.elaraby.hadith.prayer.PrayerTimes.digits(hadith.citation()));
        }
        if (!hadith.companion().isEmpty()) {
            sb.append("\n").append(getString(R.string.narrator)).append(": ").append(hadith.companion());
        }
        sb.append("\n\n").append(getString(R.string.app_name));
        return sb.toString();
    }

    /** The hadith text exactly as it sits in the database, diacritics and all, nothing added. */
    private void copy() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), hadith.text));
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void share() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.share_how)
                .setItems(new CharSequence[]{
                        getString(R.string.share_as_image),
                        getString(R.string.share_as_text)}, (d, which) -> {
                    if (which == 0) shareImage();
                    else shareTextNow();
                })
                .show();
    }

    private void shareTextNow() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, shareText());
        startActivity(Intent.createChooser(i, getString(R.string.share)));
    }

    /** Renders the card in the app's own identity and hands the PNG to another app. */
    private void shareImage() {
        try {
            java.util.List<Bitmap> pages = ShareCard.buildPages(this, hadith);
            // a hadith that would need a dozen photos is not a photo any more: send its text
            // rather than a pile of images, and never a cut one
            if (pages.size() > 8) {
                shareTextNow();
                return;
            }
            String tag = hadith.citation().isEmpty() ? hadith.id.replace(':', '-') : hadith.citation();
            java.util.ArrayList<Uri> uris = new java.util.ArrayList<>();
            for (int p = 0; p < pages.size(); p++) {
                File f = new File(ShareProvider.dir(this), "hadith-" + hadith.coll + "-" + tag
                        + (pages.size() > 1 ? "-" + (p + 1) : "") + ".png");
                FileOutputStream out = new FileOutputStream(f);
                pages.get(p).compress(Bitmap.CompressFormat.PNG, 100, out);
                out.close();
                uris.add(ShareProvider.uriFor(f));
            }
            Intent i;
            if (uris.size() == 1) {
                i = new Intent(Intent.ACTION_SEND);
                i.putExtra(Intent.EXTRA_STREAM, uris.get(0));
            } else {
                i = new Intent(Intent.ACTION_SEND_MULTIPLE);
                i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
            }
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_TEXT, shareText());
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, getString(R.string.share)));
        } catch (Exception e) {
            Toast.makeText(this, R.string.share_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
