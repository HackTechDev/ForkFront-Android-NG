package com.tbd.forkfront.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.ThemeUtils;

/** Thin horizontal bar showing the hit points left. */
class HealthBarView extends View {
  private static final int HEIGHT_DP = 5;

  private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int mTrackColor;
  private int mColor;
  private float mFraction;

  HealthBarView(Context context) {
    super(context);
    mTrackColor =
        ThemeUtils.resolveColor(
            context, R.attr.colorSurfaceVariant, R.color.md_theme_surfaceVariant);
  }

  void setHealth(int hp, int hpMax, int color) {
    float fraction = hpMax > 0 ? Math.max(0f, Math.min(1f, (float) hp / hpMax)) : 0f;
    if (fraction == mFraction && color == mColor) return;
    mFraction = fraction;
    mColor = color;
    invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    int height = Math.round(HEIGHT_DP * getResources().getDisplayMetrics().density);
    setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    float w = getWidth();
    float h = getHeight();
    float radius = h / 2;
    mPaint.setColor(mTrackColor);
    canvas.drawRoundRect(0, 0, w, h, radius, radius, mPaint);
    if (mFraction > 0) {
      mPaint.setColor(mColor);
      // Never narrower than a dot, so that a last hit point stays visible
      canvas.drawRoundRect(0, 0, Math.max(h, w * mFraction), h, radius, radius, mPaint);
    }
  }
}
