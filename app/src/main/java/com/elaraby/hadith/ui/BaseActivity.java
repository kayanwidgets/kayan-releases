package com.elaraby.hadith.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.elaraby.hadith.R;

/** Shared wiring: forced theme, forced RTL, bottom navigation. */
public abstract class BaseActivity extends Activity {

    public static final int TAB_HOME = 0, TAB_ADHKAR = 1, TAB_FAV = 2, TAB_SEARCH = 3, TAB_SETTINGS = 4;

    /** The theme mode this instance was built with; a change means rebuild. */
    private String boundMode;

    @Override
    protected void attachBaseContext(Context base) {
        boundMode = ThemeManager.mode(base);
        super.attachBaseContext(ThemeManager.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            com.elaraby.hadith.daily.AdhkarAuto.opened(this);
        } catch (Throwable ignored) {
        }
        // The mode is baked into this activity's context at creation time, so a
        // screen that is only brought back to the front (home, favourites, …)
        // keeps the old palette until it is rebuilt. Rebuild it here.
        String now = ThemeManager.mode(this);
        if (boundMode != null && !boundMode.equals(now)) {
            boundMode = now;
            recreate();
        }
        // a downloaded update waiting for «تثبيت التطبيقات من مصادر غير معروفة»:
        // once that switch is on, the installer opens on whatever screen he comes back to
        com.elaraby.hadith.net.Updater.resumePending(this);
    }

    protected void forceRtl() {
        View content = findViewById(android.R.id.content);
        if (content != null) content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    }

    protected int tabIndex() {
        return -1;
    }

    /** Wraps content above the bottom navigation bar. */
    /** Screens whose page carries his dome band along the bottom edge. */
    protected boolean wantsDomeBand() { return false; }

    protected void setScreen(View content, boolean withNav) {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.color(this, R.color.bg));
        if (wantsDomeBand()) {
            // his dome band, pinned to the bottom of the screen behind everything else
            android.widget.ImageView band = new android.widget.ImageView(this);
            band.setImageResource(R.drawable.adhkar_dome_band);
            band.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            band.setAlpha(0.9f);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 74));
            bp.gravity = android.view.Gravity.BOTTOM;
            root.addView(band, bp);
        }
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        if (withNav) cp.bottomMargin = Ui.dp(this, 65);
        root.addView(content, cp);
        if (withNav) {
            View nav = BottomNav.build(this, tabIndex());
            FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 65));
            np.gravity = android.view.Gravity.BOTTOM;
            root.addView(nav, np);
        }
        setContentView(root);
        forceRtl();
    }

    protected void openTab(int tab) {
        Intent i;
        switch (tab) {
            case TAB_HOME: i = new Intent(this, com.elaraby.hadith.MainActivity.class); break;
            case TAB_ADHKAR: i = new Intent(this, com.elaraby.hadith.AdhkarActivity.class); break;
            case TAB_SEARCH: i = new Intent(this, com.elaraby.hadith.SearchActivity.class); break;
            case TAB_FAV: i = new Intent(this, com.elaraby.hadith.FavouritesActivity.class); break;
            default: i = new Intent(this, com.elaraby.hadith.SettingsActivity.class); break;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(i);
        overridePendingTransition(0, 0);
    }
}
