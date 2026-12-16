package com.quickpaste.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Small, dependency-free JSON store for the user's snippets.
 */
final class SnippetStore {
    static final int MAX_ITEMS = 50;
    static final int MAX_LENGTH = 500;

    private static final String PREFS_NAME = "quickpaste_data";
    private static final String KEY_ITEMS = "snippets";

    private SnippetStore() {
    }

    static synchronized List<String> load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_ITEMS, null);
        if (raw == null) {
            List<String> defaults = readDefaults(context);
            write(prefs, defaults);
            return defaults;
        }

        try {
            JSONArray array = new JSONArray(raw);
            List<String> items = new ArrayList<>(array.length());
            for (int i = 0; i < array.length() && items.size() < MAX_ITEMS; i++) {
                String value = array.optString(i, "").trim();
                if (!value.isEmpty()) {
                    items.add(value);
                }
            }
            return items;
        } catch (JSONException ignored) {
            List<String> defaults = readDefaults(context);
            write(prefs, defaults);
            return defaults;
        }
    }

    static synchronized void save(Context context, List<String> source) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        List<String> clean = new ArrayList<>();
        for (String value : source) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > MAX_LENGTH) {
                trimmed = trimmed.substring(0, MAX_LENGTH);
            }
            clean.add(trimmed);
            if (clean.size() >= MAX_ITEMS) {
                break;
            }
        }
        write(prefs, clean);
    }

    private static List<String> readDefaults(Context context) {
        List<String> defaults = new ArrayList<>();
        defaults.add(context.getString(R.string.default_kaomoji));
        defaults.add(context.getString(R.string.default_ciallo));
        return defaults;
    }

    private static void write(SharedPreferences prefs, List<String> items) {
        JSONArray array = new JSONArray();
        for (String item : items) {
            array.put(item);
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply();
    }
}
