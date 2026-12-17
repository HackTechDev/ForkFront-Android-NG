package com.tbd.forkfront.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.VibratorManager;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.ThemeUtils;

/** Red edge over the game when few hit points are left, with a vibration at each loss. */
public class LowHealthView extends View {
  private static final int EDGE_DP = 28;
  private static final float STEADY_ALPHA = 0.6f;
  private static final long FLASH_MS = 600;

  private final Paint mPaint = new Paint();
  private final LowHealth mHealth = new LowHealth();
  private final int mColor;
  private final float mEdge;
  // Left, top, right, bottom
  private final Shader[] mShaders = new Shader[4];

  public LowHealthView(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    mColor = ThemeUtils.resolveColor(context, R.attr.colorError, R.color.md_theme_error);
    mEdge = EDGE_DP * getResources().getDisplayMetrics().density;
    setVisibility(GONE);
  }

  public void setHealth(int hp, int hpMax) {
    boolean warn = mHealth.update(hp, hpMax) && isEnabledInSettings();
    updateVisibility();
    if (!warn) return;
    vibrate();
    animate().cancel();
    setAlpha(1);
    animate().alpha(STEADY_ALPHA).setDuration(FLASH_MS);
  }

  /** No game, or its hit points are not known. */
  public void reset() {
    mHealth.reset();
    updateVisibility();
  }

  private void updateVisibility() {
    boolean show = mHealth.isLow() && isEnabledInSettings();
    if (show == (getVisibility() == VISIBLE)) return;
    animate().cancel();
    setAlpha(STEADY_ALPHA);
    setVisibility(show ? VISIBLE : GONE);
  }

  private boolean isEnabledInSettings() {
    return PreferenceManager.getDefaultSharedPreferences(getContext())
        .getBoolean("lowHealthAlert", true);
  }

  private void vibrate() {
    VibratorManager manager = getContext().getSystemService(VibratorManager.class);
    if (manager == null) return;
    // Two short pulses; "media" is the usage meant for games
    manager
        .getDefaultVibrator()
        .vibrate(
            VibrationEffect.createWaveform(new long[] {0, 60, 80, 120}, -1),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA));
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    // The setting may have changed
    if (hasFocus) updateVisibility();
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    mShaders[0] = fade(0, 0, mEdge, 0);
    mShaders[1] = fade(0, 0, 0, mEdge);
    mShaders[2] = fade(w, 0, w - mEdge, 0);
    mShaders[3] = fade(0, h, 0, h - mEdge);
  }

  private Shader fade(float x0, float y0, float x1, float y1) {
    int clear = Color.argb(0, Color.red(mColor), Color.green(mColor), Color.blue(mColor));
    return new LinearGradient(x0, y0, x1, y1, mColor, clear, Shader.TileMode.CLAMP);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    for (Shader shader : mShaders) {
      mPaint.setShader(shader);
      canvas.drawRect(0, 0, getWidth(), getHeight(), mPaint);
    }
  }
}
