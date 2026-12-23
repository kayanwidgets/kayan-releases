package com.elaraby.hadith.ui;

import android.content.Context;

/** Chrome height estimate for the tasbih page, used to size the ring to the screen. */
public final class TasbihChrome {
    private TasbihChrome() { }

    public static float fontScale(Context c) {
        return ThemeManager.fontScale(c);
    }
}
