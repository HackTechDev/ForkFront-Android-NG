package com.tbd.forkfront.window.map;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;

/** The name of a monster or object, shown in a bubble above its square for a moment. */
final class MapTooltip {
  static final long DURATION_MS = 2500;

  private final Paint mBack = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF mRect = new RectF();
  private final float mDensity;

  private int mX = -1;
  private int mY = -1;
  private String mName;
  private long mUntil;

  MapTooltip(float density) {
    mDensity = density;
    mBack.setColor(0xe60a0e1a);
    mBorder.setStyle(Paint.Style.STROKE);
    mBorder.setStrokeWidth(1.5f * density);
    mBorder.setColor(0xff00e5ff);
    mText.setColor(0xffffffff);
    mText.setTextSize(14 * density);
  }

  void show(int x, int y, String name) {
    mX = x;
    mY = y;
    mName = name;
    mUntil = SystemClock.uptimeMillis() + DURATION_MS;
  }

  void clear() {
    mName = null;
  }

  boolean isShownAt(int x, int y) {
    return isShown() && mX == x && mY == y;
  }

  boolean isShown() {
    return mName != null && SystemClock.uptimeMillis() < mUntil;
  }

  void draw(Canvas canvas, MapRenderer renderer) {
    if (!isShown()) return;
    float tileW = renderer.getScaledTileWidth();
    float tileH = renderer.getScaledTileHeight();
    float cx = renderer.tileToScreenX(mX) + tileW / 2;
    float top = renderer.tileToScreenY(mY);
    float pad = 6 * mDensity;
    float width = mText.measureText(mName) + 2 * pad;
    float height = mText.getTextSize() + 2 * pad;
    float left = Math.max(pad, Math.min(cx - width / 2, canvas.getWidth() - width - pad));
    float bottom = top - 2 * mDensity;
    // Below the square when there is no room above it
    if (bottom - height < 0) bottom = top + tileH + height + 2 * mDensity;
    mRect.set(left, bottom - height, left + width, bottom);
    float radius = 8 * mDensity;
    canvas.drawRoundRect(mRect, radius, radius, mBack);
    canvas.drawRoundRect(mRect, radius, radius, mBorder);
    canvas.drawText(mName, left + pad, bottom - pad - mText.descent(), mText);
  }
}
