package com.tbd.forkfront.ui;

import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Makes the window of a dialog look like the game's. */
public final class FullScreenPage {
  private FullScreenPage() {}

  /** Like the game: no system bars, and the background goes on around the camera. */
  public static void apply(Window window, View page) {
    WindowCompat.setDecorFitsSystemWindows(window, false);
    window.getAttributes().layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
    ViewCompat.setOnApplyWindowInsetsListener(
        page,
        (v, insets) -> {
          Insets margins =
              insets.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
          v.setPadding(margins.left, margins.top, margins.right, margins.bottom);
          return insets;
        });
    WindowInsetsControllerCompat controller =
        WindowCompat.getInsetsController(window, window.getDecorView());
    controller.hide(WindowInsetsCompat.Type.systemBars());
    controller.setSystemBarsBehavior(
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
  }
}
