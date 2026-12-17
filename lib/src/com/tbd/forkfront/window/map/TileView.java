package com.tbd.forkfront.window.map;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.View;
import com.google.android.material.color.MaterialColors;

/** Shows a tile, or a letter if there is none. */
public class TileView extends View {
  private final TextPaint mPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final TextPaint mTilePaint = new TextPaint();
  private final Rect mRect = new Rect();
  private Tileset mTileset;
  private int mTile = -1;
  private char mLetter;

  public TileView(Context context, AttributeSet attrs) {
    super(context, attrs);
    mPaint.setTextAlign(Paint.Align.CENTER);
    mPaint.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary));
  }

  public void show(Tileset tileset, int tile, char letter) {
    mTileset = tileset;
    mTile = tile;
    mLetter = letter;
    invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    if (mTileset == null) return;
    if (mTile >= 0 && mTileset.hasTiles()) {
      // Keep the proportions of the tile
      int height = getHeight();
      int width = Math.min(getWidth(), height * mTileset.getTileWidth() / mTileset.getTileHeight());
      int left = (getWidth() - width) / 2;
      mRect.set(left, 0, left + width, height);
      mTileset.drawTile(canvas, mTile, mRect, mTilePaint);
    } else {
      mPaint.setTextSize(getHeight() * 0.8f);
      float y = (getHeight() - mPaint.ascent() - mPaint.descent()) / 2;
      canvas.drawText(String.valueOf(mLetter), getWidth() / 2f, y, mPaint);
    }
  }
}
