package com.projectblueprint.utils;

import android.app.Activity;
import android.view.View;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Enforces true Landscape Fullscreen Immersive Mode (hiding Status Bar and Navigation Bar)
 * using WindowInsetsControllerCompat across Android 7.0 through Android 16+.
 */
public final class FullscreenHelper {

    private FullscreenHelper() {}

    public static void enableImmersiveFullscreen(Activity activity) {
        if (activity == null || activity.getWindow() == null) return;
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        View decorView = activity.getWindow().getDecorView();
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(activity.getWindow(), decorView);
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.systemBars());
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            );
        }
    }
}
