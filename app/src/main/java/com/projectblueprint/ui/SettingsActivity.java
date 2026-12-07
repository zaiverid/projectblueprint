package com.projectblueprint.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.projectblueprint.R;
import com.projectblueprint.utils.FullscreenHelper;
import com.projectblueprint.utils.LocaleHelper;

/**
 * Settings screen controlling Language (EN/ID), Theme (Light Teal / Dark Retro),
 * Auto-snap to grid, and Single-finger scroll mode (Pan vs Zoom).
 */
public class SettingsActivity extends AppCompatActivity {

    private View rootView;
    private TextView txtCurrentLang;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        FullscreenHelper.enableImmersiveFullscreen(this);

        rootView = findViewById(R.id.settings_root);
        txtCurrentLang = findViewById(R.id.txt_current_language);

        RadioGroup themeGroup = findViewById(R.id.radio_theme_group);
        RadioButton radioLight = findViewById(R.id.radio_theme_light);
        RadioButton radioDark = findViewById(R.id.radio_theme_dark);
        CheckBox checkSnap = findViewById(R.id.check_snap_grid);
        RadioGroup scrollGroup = findViewById(R.id.radio_scroll_group);
        RadioButton radioPan = findViewById(R.id.radio_scroll_pan);
        RadioButton radioZoom = findViewById(R.id.radio_scroll_zoom);

        boolean isDark = LocaleHelper.isDarkRetroTheme(this);
        radioDark.setChecked(isDark);
        radioLight.setChecked(!isDark);
        applyRootTheme(isDark);

        checkSnap.setChecked(LocaleHelper.isSnapToGrid(this));

        boolean isScrollZoom = LocaleHelper.isScrollModeZoom(this);
        radioZoom.setChecked(isScrollZoom);
        radioPan.setChecked(!isScrollZoom);

        themeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            boolean dark = checkedId == R.id.radio_theme_dark;
            LocaleHelper.setDarkRetroTheme(this, dark);
            applyRootTheme(dark);
        });

        checkSnap.setOnCheckedChangeListener((buttonView, isChecked) ->
                LocaleHelper.setSnapToGrid(this, isChecked)
        );

        scrollGroup.setOnCheckedChangeListener((group, checkedId) ->
                LocaleHelper.setScrollModeZoom(this, checkedId == R.id.radio_scroll_zoom)
        );

        findViewById(R.id.btn_open_language).setOnClickListener(v ->
                startActivity(new Intent(SettingsActivity.this, LanguageActivity.class))
        );

        findViewById(R.id.btn_settings_close).setOnClickListener(v -> finish());
        findViewById(R.id.btn_settings_done).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        FullscreenHelper.enableImmersiveFullscreen(this);
        String lang = LocaleHelper.getSavedLanguage(this);
        txtCurrentLang.setText(LocaleHelper.LANG_IN.equals(lang)
                ? getString(R.string.language_indonesian)
                : getString(R.string.language_english));
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            FullscreenHelper.enableImmersiveFullscreen(this);
        }
    }

    private void applyRootTheme(boolean darkRetro) {
        rootView.setBackgroundColor(getColor(darkRetro ? R.color.win98_dark_bg : R.color.win98_teal));
    }
}
