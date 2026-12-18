package com.tbd.forkfront.widgets;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.ThemeUtils;

/**
 * Cathode ray screen effect over the game, off by default: thin dark scan lines, a glow of the
 * theme colour at the centre and darker corners. It lets every touch through.
 */
public class CrtEffectView extends View {
  public static final String PREF_KEY = "crtEffect";

  private static final float LINE_PERIOD_DP = 3;
  private static final int LINE_ALPHA = 46;
  private static final int GLOW_ALPHA = 20;
  private static final int CORNER_ALPHA = 110;

  private final Paint mLines = new Paint();
  private final Paint mGlow = new Paint();
  private final Paint mVignette = new Paint();

  public CrtEffectView(Context context, @Nullable AttributeSet attrs) {
    super(context, attrs);
    float density = getResources().getDisplayMetrics().density;
    int period = Math.max(2, Math.round(LINE_PERIOD_DP * density));
    int line = Math.max(1, period / 3);
    Bitmap stripe = Bitmap.createBitmap(1, period, Bitmap.Config.ARGB_8888);
    for (int y = 0; y < period; y++) {
      stripe.setPixel(0, y, y < line ? Color.argb(LINE_ALPHA, 0, 0, 0) : Color.TRANSPARENT);
    }
    mLines.setShader(new BitmapShader(stripe, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    updateVisibility();
  }

  public void updateVisibility() {
    boolean on =
        PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PREF_KEY, false);
    setVisibility(on ? VISIBLE : GONE);
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    // The setting may have changed
    if (hasFocus) updateVisibility();
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    if (w == 0 || h == 0) return;
    float cx = w / 2f;
    float cy = h / 2f;
    float radius = (float) Math.hypot(cx, cy);
    int primary =
        ThemeUtils.resolveColor(getContext(), R.attr.colorPrimary, R.color.md_theme_primary);
    int glow =
        Color.argb(GLOW_ALPHA, Color.red(primary), Color.green(primary), Color.blue(primary));
    mGlow.setShader(
        new RadialGradient(cx, cy, radius * 0.6f, glow, Color.TRANSPARENT, Shader.TileMode.CLAMP));
    mVignette.setShader(
        new RadialGradient(
            cx,
            cy,
            radius,
            new int[] {Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(CORNER_ALPHA, 0, 0, 0)},
            new float[] {0f, 0.65f, 1f},
            Shader.TileMode.CLAMP));
  }

  @Override
  protected void onDraw(Canvas canvas) {
    canvas.drawRect(0, 0, getWidth(), getHeight(), mGlow);
    canvas.drawRect(0, 0, getWidth(), getHeight(), mLines);
    canvas.drawRect(0, 0, getWidth(), getHeight(), mVignette);
  }
}
