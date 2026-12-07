package com.projectblueprint.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * Manages persisted user preferences including multi-language (EN/ID),
 * desktop background theme, grid snapping, and gesture scroll mode.
 */
public final class LocaleHelper {
    private static final String PREFS_NAME = "project_blueprint_prefs";
    private static final String KEY_LANGUAGE = "app_language";
    private static final String KEY_THEME_DARK = "theme_dark_retro";
    private static final String KEY_SNAP_TO_GRID = "snap_to_grid";
    private static final String KEY_SCROLL_ZOOM = "scroll_mode_zoom";

    public static final String LANG_EN = "en";
    public static final String LANG_IN = "in";

    private LocaleHelper() {}

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void applySavedLanguage(Context context) {
        String lang = getSavedLanguage(context);
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(lang);
        AppCompatDelegate.setApplicationLocales(locales);
    }

    public static void setLanguage(Context context, String langCode) {
        String normalized = LANG_IN.equals(langCode) ? LANG_IN : LANG_EN;
        getPrefs(context).edit().putString(KEY_LANGUAGE, normalized).apply();
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(normalized);
        AppCompatDelegate.setApplicationLocales(locales);
    }

    public static String getSavedLanguage(Context context) {
        String saved = getPrefs(context).getString(KEY_LANGUAGE, "");
        if (!saved.isEmpty()) {
            return saved;
        }
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (!current.isEmpty() && current.get(0) != null) {
            String tag = current.get(0).getLanguage();
            if ("id".equals(tag) || "in".equals(tag)) {
                return LANG_IN;
            }
        }
        return LANG_EN;
    }

    public static boolean isDarkRetroTheme(Context context) {
        return getPrefs(context).getBoolean(KEY_THEME_DARK, false);
    }

    public static void setDarkRetroTheme(Context context, boolean darkRetro) {
        getPrefs(context).edit().putBoolean(KEY_THEME_DARK, darkRetro).apply();
    }

    public static boolean isSnapToGrid(Context context) {
        return getPrefs(context).getBoolean(KEY_SNAP_TO_GRID, true);
    }

    public static void setSnapToGrid(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_SNAP_TO_GRID, enabled).apply();
    }

    public static boolean isScrollModeZoom(Context context) {
        return getPrefs(context).getBoolean(KEY_SCROLL_ZOOM, false);
    }

    public static void setScrollModeZoom(Context context, boolean zoomMode) {
        getPrefs(context).edit().putBoolean(KEY_SCROLL_ZOOM, zoomMode).apply();
    }
}
