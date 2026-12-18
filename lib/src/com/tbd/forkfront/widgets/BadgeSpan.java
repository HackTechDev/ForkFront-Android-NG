package com.tbd.forkfront.widgets;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.style.ReplacementSpan;

/** A word drawn as a small rounded badge: a tinted background, a border and coloured text. */
public class BadgeSpan extends ReplacementSpan {
  private final int mColor;
  private final float mDensity;

  public BadgeSpan(int color, float density) {
    mColor = color;
    mDensity = density;
  }

  private float padding() {
    return 6 * mDensity;
  }

  private float gap() {
    return 4 * mDensity;
  }

  @Override
  public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
    if (fm != null) {
      Paint.FontMetricsInt pfm = paint.getFontMetricsInt();
      int extra = Math.round(3 * mDensity);
      fm.ascent = pfm.ascent - extra;
      fm.top = pfm.top - extra;
      fm.descent = pfm.descent + extra;
      fm.bottom = pfm.bottom + extra;
    }
    return Math.round(paint.measureText(text, start, end) + 2 * padding() + gap());
  }

  @Override
  public void draw(
      Canvas canvas,
      CharSequence text,
      int start,
      int end,
      float x,
      int top,
      int y,
      int bottom,
      Paint paint) {
    float width = paint.measureText(text, start, end) + 2 * padding();
    Paint.FontMetrics fm = paint.getFontMetrics();
    float inset = 1.5f * mDensity;
    RectF box = new RectF(x, y + fm.ascent - inset, x + width, y + fm.descent + inset);
    float radius = box.height() / 2;

    int oldColor = paint.getColor();
    Paint.Style oldStyle = paint.getStyle();
    float oldStroke = paint.getStrokeWidth();

    paint.setStyle(Paint.Style.FILL);
    paint.setColor((mColor & 0x00FFFFFF) | 0x33000000);
    canvas.drawRoundRect(box, radius, radius, paint);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(mDensity);
    paint.setColor(mColor);
    canvas.drawRoundRect(box, radius, radius, paint);

    paint.setStyle(Paint.Style.FILL);
    canvas.drawText(text, start, end, x + padding(), y, paint);

    paint.setColor(oldColor);
    paint.setStyle(oldStyle);
    paint.setStrokeWidth(oldStroke);
  }
}
