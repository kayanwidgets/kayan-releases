package com.elaraby.hadith;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.elaraby.hadith.data.ContentDb;
import com.elaraby.hadith.ui.BaseActivity;
import com.elaraby.hadith.ui.Ui;

/** Fast splash: identity colours, logo, name, one quiet entrance animation. */
public class SplashActivity extends BaseActivity {

    private static final long HOLD_MS = 850;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackground(Ui.gradientRadii(this, R.color.header_start, R.color.header_end, 0, 0));

        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.art_splash);
        art.setScaleType(ImageView.ScaleType.FIT_XY);
        root.addView(art, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout center = Ui.column(this);
        center.setGravity(Gravity.CENTER);
        center.setPadding(0, 0, 0, Ui.dp(this, 140));

        ImageView logo = Ui.icon(this, R.drawable.ic_logo, 96);
        center.addView(logo);

        TextView name = Ui.text(this, getString(R.string.app_name), 30, R.color.header_title, true);
        name.setTypeface(Ui.title(this));
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = Ui.dp(this, 18);
        center.addView(name, np);

        TextView tag = Ui.text(this, getString(R.string.app_tagline), 13, R.color.header_sub, false);
        tag.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.dp(this, 8);
        center.addView(tag, tp);

        View rule = new View(this);
        rule.setBackgroundColor(Ui.color(this, R.color.gold));
        LinearLayout.LayoutParams rp = Ui.lp(Ui.dp(this, 64), Math.max(1, Ui.dp(this, 2)));
        rp.topMargin = Ui.dp(this, 20);
        rp.gravity = Gravity.CENTER_HORIZONTAL;
        center.addView(rule, rp);

        // the one-time content copy says what it is doing, so the first launch is a short wait
        // with a number on it rather than a frozen screen
        final TextView prep = Ui.text(this, "", 12, R.color.header_sub, false);
        prep.setGravity(Gravity.CENTER);
        prep.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = Ui.dp(this, 14);
        center.addView(prep, pp);

        root.addView(center, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
        forceRtl();

        logo.setAlpha(0f);
        logo.setScaleX(0.85f);
        logo.setScaleY(0.85f);
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420).start();
        center.setTranslationY(Ui.dp(this, 12));
        center.animate().translationY(0).setDuration(420).start();

        final long started = System.currentTimeMillis();
        ContentDb.ensureInstalledAsync(this, percent -> runOnUiThread(() -> {
            if (isFinishing() || percent >= 100) return;
            prep.setVisibility(View.VISIBLE);
            prep.setText(getString(R.string.preparing_content_pct, percent));
        }), () -> {
            long left = HOLD_MS - (System.currentTimeMillis() - started);
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isFinishing()) return;
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }, Math.max(0, left));
        });
    }

    @Override
    public void onBackPressed() {
        // no-op on splash
    }
}
