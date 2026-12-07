package com.projectblueprint.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.projectblueprint.R;
import com.projectblueprint.utils.FullscreenHelper;
import com.projectblueprint.utils.LocaleHelper;

/**
 * In-app Language switcher using AppCompatDelegate.setApplicationLocales (English / Indonesia).
 */
public class LanguageActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language);
        FullscreenHelper.enableImmersiveFullscreen(this);

        View root = findViewById(R.id.language_root);
        root.setBackgroundColor(getColor(
                LocaleHelper.isDarkRetroTheme(this) ? R.color.win98_dark_bg : R.color.win98_teal
        ));

        RadioGroup group = findViewById(R.id.radio_language_group);
        RadioButton radioEn = findViewById(R.id.radio_lang_en);
        RadioButton radioIn = findViewById(R.id.radio_lang_in);

        String current = LocaleHelper.getSavedLanguage(this);
        if (LocaleHelper.LANG_IN.equals(current)) {
            radioIn.setChecked(true);
        } else {
            radioEn.setChecked(true);
        }

        findViewById(R.id.btn_lang_close).setOnClickListener(v -> finish());
        findViewById(R.id.btn_lang_cancel).setOnClickListener(v -> finish());

        findViewById(R.id.btn_lang_apply).setOnClickListener(v -> {
            String selected = (group.getCheckedRadioButtonId() == R.id.radio_lang_in)
                    ? LocaleHelper.LANG_IN
                    : LocaleHelper.LANG_EN;
            LocaleHelper.setLanguage(this, selected);
            Toast.makeText(this, R.string.language_applied, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            FullscreenHelper.enableImmersiveFullscreen(this);
        }
    }
}
