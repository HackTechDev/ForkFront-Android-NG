package com.tbd.forkfront.mapeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.View;
import com.google.android.material.color.MaterialColors;
import com.tbd.forkfront.window.map.Tileset;

/** Shows the tile of a brush, or its letter if it has none. */
public class TileView extends View {
  private final TextPaint mPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final TextPaint mTilePaint = new TextPaint();
  private final Rect mRect = new Rect();
  private Tileset mTileset;
  private Brush mBrush;

  public TileView(Context context, AttributeSet attrs) {
    super(context, attrs);
    mPaint.setTextAlign(Paint.Align.CENTER);
    mPaint.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary));
  }

  void show(Tileset tileset, Brush brush) {
    mTileset = tileset;
    mBrush = brush;
    invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (mBrush == null) return;
    if (mBrush.tile >= 0 && mTileset.hasTiles()) {
      // Keep the proportions of the tile
      int height = getHeight();
      int width = Math.min(getWidth(), height * mTileset.getTileWidth() / mTileset.getTileHeight());
      int left = (getWidth() - width) / 2;
      mRect.set(left, 0, left + width, height);
      mTileset.drawTile(canvas, mBrush.tile, mRect, mTilePaint);
    } else {
      mPaint.setTextSize(getHeight() * 0.8f);
      float y = (getHeight() - mPaint.ascent() - mPaint.descent()) / 2;
      canvas.drawText(String.valueOf(mBrush.letter), getWidth() / 2f, y, mPaint);
    }
  }
}
