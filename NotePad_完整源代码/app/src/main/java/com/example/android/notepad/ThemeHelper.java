package com.example.android.notepad;

import android.content.Context;
import android.content.SharedPreferences;

/** Stores and applies the user-selected light/dark theme. */
public final class ThemeHelper {

    private static final String PREFS = "notepad_prefs";
    private static final String KEY_DARK = "dark_theme";

    private ThemeHelper() {
    }

    public static boolean isDark(Context context) {
        return prefs(context).getBoolean(KEY_DARK, false);
    }

    public static void setDark(Context context, boolean dark) {
        prefs(context).edit().putBoolean(KEY_DARK, dark).apply();
    }

    public static void toggle(Context context) {
        setDark(context, !isDark(context));
    }

    public static int themeRes(Context context) {
        return isDark(context) ? R.style.AppTheme_Dark : R.style.AppTheme_Light;
    }

    public static void applyTheme(Context context) {
        context.setTheme(themeRes(context));
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
