package com.quickpaste.app;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persisted width/height percentages for the floating quick panel.
 */
final class PanelSize {
    static final int MIN_WIDTH = 65;
    static final int MAX_WIDTH = 100;
    static final int DEFAULT_WIDTH = 100;

    static final int MIN_HEIGHT = 40;
    static final int MAX_HEIGHT = 80;
    static final int DEFAULT_HEIGHT = 55;

    private static final String PREFS = "quickpaste_ui";
    private static final String KEY_WIDTH = "panel_width_percent";
    private static final String KEY_HEIGHT = "panel_height_percent";

    private PanelSize() {
    }

    static int getWidthPercent(Context context) {
        int value = prefs(context).getInt(KEY_WIDTH, DEFAULT_WIDTH);
        return Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, value));
    }

    static int getHeightPercent(Context context) {
        int value = prefs(context).getInt(KEY_HEIGHT, DEFAULT_HEIGHT);
        return Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, value));
    }

    static void save(Context context, int widthPercent, int heightPercent) {
        int width = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, widthPercent));
        int height = Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, heightPercent));
        prefs(context).edit()
                .putInt(KEY_WIDTH, width)
                .putInt(KEY_HEIGHT, height)
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
