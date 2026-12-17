package com.tbd.forkfront.widgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.ThemeUtils;

/** Thin horizontal bar showing how much is left of the hit points or of the power. */
class StatBarView extends View {
  private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final int mTrackColor;
  private final int mHeight;
  private int mColor;
  private float mFraction;

  StatBarView(Context context, int heightDp) {
    super(context);
    mHeight = Math.round(heightDp * getResources().getDisplayMetrics().density);
    mTrackColor =
        ThemeUtils.resolveColor(
            context, R.attr.colorSurfaceVariant, R.color.md_theme_surfaceVariant);
  }

  void setValue(int value, int max, int color) {
    float fraction = max > 0 ? Math.max(0f, Math.min(1f, (float) value / max)) : 0f;
    if (fraction == mFraction && color == mColor) return;
    mFraction = fraction;
    mColor = color;
    invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), mHeight);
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
      // Never narrower than a dot, so that a last point stays visible
      canvas.drawRoundRect(0, 0, Math.max(h, w * mFraction), h, radius, radius, mPaint);
    }
  }
}
