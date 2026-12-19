package com.tbd.forkfront.window.map;

import android.graphics.Canvas;
import android.graphics.Paint;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.ThemeUtils;

/**
 * While the game asks for a direction: the eight lines from the hero, and a reticle on the first
 * monster of each, the one a thrown object or a wand would meet first.
 */
class AimLines {
  /** How far the lines go: about the range of a throw. */
  static final int RANGE = 8;

  private static final int[][] DIRS = {
    {-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}
  };

  /** Whether a square holds a monster to aim at. */
  interface Squares {
    boolean isTarget(int x, int y);

    boolean isKnown(int x, int y);
  }

  private final Paint mDot = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mReticle = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float mDensity;

  AimLines(float density) {
    mDensity = density;
    mLine.setStyle(Paint.Style.STROKE);
    mLine.setStrokeWidth(2 * density);
    mReticle.setStyle(Paint.Style.STROKE);
    mReticle.setStrokeWidth(2.5f * density);
    mReticle.setColor(0xffff4060);
  }

  /**
   * The number of steps from {@code (x, y)} to the first target in the direction {@code (dx, dy)},
   * 0 if there is none within the range, the map or the squares seen.
   */
  static int firstTarget(int x, int y, int dx, int dy, int cols, int rows, Squares squares) {
    for (int step = 1; step <= RANGE; step++) {
      int sx = x + dx * step;
      int sy = y + dy * step;
      if (sx < 0 || sy < 0 || sx >= cols || sy >= rows || !squares.isKnown(sx, sy)) return 0;
      if (squares.isTarget(sx, sy)) return step;
    }
    return 0;
  }

  void draw(Canvas canvas, MapRenderer renderer, NHW_Map map) {
    int color = ThemeUtils.accent(map.mContext, R.color.nh_button_stroke, R.attr.nhPrimary);
    float tileW = renderer.getScaledTileWidth();
    float tileH = renderer.getScaledTileHeight();
    int hx = map.mPlayerPos.x;
    int hy = map.mPlayerPos.y;
    Squares squares =
        new Squares() {
          @Override
          public boolean isTarget(int x, int y) {
            NHW_Map.Tile tile = map.mTiles[y][x];
            return tile.glyph >= 0
                && tile.glyph < Tileset.MONSTER_TILES
                && (tile.overlay & map.mTileset.OVERLAY_PET) == 0;
          }

          @Override
          public boolean isKnown(int x, int y) {
            return map.mTiles[y][x].glyph >= 0;
          }
        };
    float cx0 = renderer.tileToScreenX(hx) + tileW / 2;
    float cy0 = renderer.tileToScreenY(hy) + tileH / 2;
    float radius = Math.max(2.5f * mDensity, Math.min(tileW, tileH) / 10);
    for (int[] d : DIRS) {
      int target = firstTarget(hx, hy, d[0], d[1], NHW_Map.TileCols, NHW_Map.TileRows, squares);
      for (int step = 1; step <= RANGE; step++) {
        int sx = hx + d[0] * step;
        int sy = hy + d[1] * step;
        if (sx < 0 || sy < 0 || sx >= NHW_Map.TileCols || sy >= NHW_Map.TileRows) break;
        if (!squares.isKnown(sx, sy)) break;
        if (target > 0 && step >= target) break;
        int alpha = 200 - (140 * (step - 1)) / (RANGE - 1);
        mDot.setColor((alpha << 24) | (color & 0xffffff));
        canvas.drawCircle(
            renderer.tileToScreenX(sx) + tileW / 2,
            renderer.tileToScreenY(sy) + tileH / 2,
            radius,
            mDot);
      }
      if (target == 0) continue;
      float tx = renderer.tileToScreenX(hx + d[0] * target) + tileW / 2;
      float ty = renderer.tileToScreenY(hy + d[1] * target) + tileH / 2;
      mLine.setColor(0x99000000 | (0xff4060));
      canvas.drawLine(cx0, cy0, tx, ty, mLine);
      float r = Math.min(tileW, tileH) * 0.48f;
      canvas.drawCircle(tx, ty, r, mReticle);
      float tick = r * 0.45f;
      canvas.drawLine(tx - r - tick / 2, ty, tx - r + tick, ty, mReticle);
      canvas.drawLine(tx + r - tick, ty, tx + r + tick / 2, ty, mReticle);
      canvas.drawLine(tx, ty - r - tick / 2, tx, ty - r + tick, mReticle);
      canvas.drawLine(tx, ty + r - tick, tx, ty + r + tick / 2, mReticle);
    }
  }
}
