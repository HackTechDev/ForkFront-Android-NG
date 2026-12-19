package com.tbd.forkfront.window.map;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import com.tbd.forkfront.window.message.NHW_Status;

/**
 * Hunger and load in small coloured labels under the hero, where the eye already is: yellow for a
 * first warning, orange, then red when it becomes dangerous.
 */
final class HeroAlerts implements NHW_Status.StatusUpdateListener {
  private static final int INFO = 0xff00e5ff;
  private static final int WARNING = 0xffffd23f;
  private static final int SERIOUS = 0xffff8a3d;
  private static final int DANGER = 0xffff4060;

  private final NHW_Map mMap;
  private final Paint mBack = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF mRect = new RectF();
  private final float mDensity;

  private String mHunger = "";
  private int mHungerLevel = 1;
  private String mLoad = "";
  private int mLoadLevel;

  HeroAlerts(NHW_Map map, float density) {
    mMap = map;
    mDensity = density;
    mText.setTextSize(11 * density);
    mText.setFakeBoldText(true);
    mText.setColor(0xff05070d);
  }

  /** The colour of the hunger label, or 0 when the hero is not hungry. */
  static int hungerColor(int level) {
    if (level == 0) return INFO;
    if (level == 2) return WARNING;
    if (level >= 3) return DANGER;
    return 0;
  }

  /** The colour of the load label, or 0 when the hero is not burdened. */
  static int loadColor(int level) {
    if (level == 1) return WARNING;
    if (level == 2) return SERIOUS;
    if (level >= 3) return DANGER;
    return 0;
  }

  @Override
  public void onFieldUpdated(int fieldIdx, NHW_Status.StatusField field) {
    if (fieldIdx == NHW_Status.BL_HUNGER) {
      mHunger = field.enabled ? field.value.trim() : "";
      mHungerLevel = field.level;
    } else if (fieldIdx == NHW_Status.BL_CAP) {
      mLoad = field.enabled ? field.value.trim() : "";
      mLoadLevel = field.level;
    }
  }

  @Override
  public void onConditionsUpdated(long mask, long[] colorMasks) {}

  @Override
  public void onFlush() {
    if (mMap.mUI != null) mMap.mUI.requestRedraw();
  }

  @Override
  public void onReset() {}

  void draw(Canvas canvas, MapRenderer renderer) {
    int hungerColor = mHunger.isEmpty() ? 0 : hungerColor(mHungerLevel);
    int loadColor = mLoad.isEmpty() ? 0 : loadColor(mLoadLevel);
    if (hungerColor == 0 && loadColor == 0) return;
    float tileW = renderer.getScaledTileWidth();
    float tileH = renderer.getScaledTileHeight();
    float pad = 4 * mDensity;
    float gap = 3 * mDensity;
    float height = mText.getTextSize() + 2 * pad;
    float hungerW = hungerColor == 0 ? 0 : mText.measureText(mHunger) + 2 * pad;
    float loadW = loadColor == 0 ? 0 : mText.measureText(mLoad) + 2 * pad;
    float total = hungerW + loadW + (hungerW > 0 && loadW > 0 ? gap : 0);
    float left = renderer.tileToScreenX(mMap.mPlayerPos.x) + tileW / 2 - total / 2;
    float top = renderer.tileToScreenY(mMap.mPlayerPos.y) + tileH + gap;
    if (hungerW > 0) {
      label(canvas, mHunger, hungerColor, left, top, hungerW, height, pad);
      left += hungerW + gap;
    }
    if (loadW > 0) label(canvas, mLoad, loadColor, left, top, loadW, height, pad);
  }

  private void label(
      Canvas canvas, String text, int color, float left, float top, float w, float h, float pad) {
    mRect.set(left, top, left + w, top + h);
    mBack.setColor(color);
    canvas.drawRoundRect(mRect, h / 2, h / 2, mBack);
    canvas.drawText(text, left + pad, top + h - pad - mText.descent(), mText);
  }
}
