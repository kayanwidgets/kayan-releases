    private void loadExtras() {
        try {
            takhrij = HadithExtras.takhrij(this, hadith.id);
            extra = HadithExtras.extra(this, hadith.id);
            parallels = HadithExtras.parallels(this, hadith.id, 1);
        } catch (Exception e) {
            takhrij = null;
            extra = null;
            parallels = null;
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

    /** الشرح والفوائد ومعاني الكلمات والدرجة — only rows the source marks accepted. */
    private View sharhCard() {
        LinearLayout card = sourcedCard();
        card.addView(Ui.section(this, getString(R.string.sharh)));
        if (!extra.grade.isEmpty()) {
            TextView grade = Bars.pill(this, extra.grade, true);
            Ui.margin(grade, this, 0, 8, 0, 0);
            card.addView(grade, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (!extra.explanation.isEmpty()) {
            Ui.spacer(this, 10);
            card.addView(body(extra.explanation));
        }
        if (!extra.benefits.isEmpty()) {
            Ui.spacer(this, 12);
            card.addView(label(getString(R.string.benefits)));
            card.addView(body(extra.benefits));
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
                Ui.margin(meaning, this, 10, 0, 0, 0);
                row.addView(meaning, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(row);
            }
        }
        if (!extra.reference.isEmpty()) {
            Ui.spacer(this, 10);
            card.addView(Ui.caption(this, extra.reference));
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

    /** The same hadith as worded in another collection. */
    private View parallelCard() {
        HadithExtras.Parallel p = parallels.get(0);
        LinearLayout card = sourcedCard();
        card.addView(Ui.section(this, "رواية أخرى"));
        Ui.spacer(this, 6);
        card.addView(Ui.caption(this, p.collection + (p.otherId.isEmpty() ? "" : " · " + p.otherId)));
        Ui.spacer(this, 8);
        card.addView(body(p.text));
        return card;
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

