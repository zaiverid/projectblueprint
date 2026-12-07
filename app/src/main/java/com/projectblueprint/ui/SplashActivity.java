package com.projectblueprint.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.projectblueprint.R;
import com.projectblueprint.storage.AppDatabase;
import com.projectblueprint.utils.FullscreenHelper;
import com.projectblueprint.utils.LocaleHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Splash screen verifying local Room workspace readiness and applying saved locale/theme.
 */
public class SplashActivity extends AppCompatActivity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LocaleHelper.applySavedLanguage(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        FullscreenHelper.enableImmersiveFullscreen(this);

        View root = findViewById(R.id.splash_root);
        root.setBackgroundColor(getColor(
                LocaleHelper.isDarkRetroTheme(this) ? R.color.win98_dark_bg : R.color.win98_teal
        ));

        ProgressBar progressBar = findViewById(R.id.splash_progress);
        TextView txtStatus = findViewById(R.id.txt_splash_status);

        executor.execute(() -> {
            // Warm up Room database and check saved projects count
            AppDatabase.getInstance(getApplicationContext()).projectDao().getAllProjects();
            mainHandler.post(() -> {
                progressBar.setProgress(100);
                txtStatus.setText(R.string.splash_ready);
            });
            mainHandler.postDelayed(() -> {
                if (!isFinishing()) {
                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                    finish();
                    overridePendingTransition(0, 0);
                }
            }, 550);
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            FullscreenHelper.enableImmersiveFullscreen(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
    }
}
