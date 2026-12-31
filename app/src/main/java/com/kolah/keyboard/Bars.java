package com.kolah.keyboard;

import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

/** The bars of the phone above and below a window. */
final class Bars {
    private Bars() {}

    /** Gives them the colour of the window, and icons that can be seen on it. */
    @SuppressWarnings("deprecation") // Since Android 15 a bar shows what lies behind it. Before, it needs this.
    static void dress(Window window, int ground) {
        boolean light = Color.luminance(ground) > 0.5f;
        View decor = window.getDecorView();
        window.setStatusBarColor(ground);
        window.setNavigationBarColor(ground);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            int dark =
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            window.getInsetsController().setSystemBarsAppearance(light ? dark : 0, dark);
        }
        // Android 11 knows the new way, but its keyboards still follow the old one.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.R) {
            int dark = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            int now = decor.getSystemUiVisibility();
            decor.setSystemUiVisibility(light ? now | dark : now & ~dark);
        }
    }
}
