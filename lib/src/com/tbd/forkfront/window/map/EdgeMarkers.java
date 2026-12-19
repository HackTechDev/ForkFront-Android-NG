package com.tbd.forkfront.window.map;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Small arrows at the edge of the map, pointing at the stairs and the monsters out of the view when
 * the map is zoomed in.
 */
final class EdgeMarkers {
  private static final int STAIRS_COLOR = 0xff00e5ff;
  private static final int MONSTER_COLOR = 0xffff4060;

  /** The tiles of stairs and ladders, read from the map editor catalog once. */
  private static Set<Integer> sStairs;

  private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mOutline = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path mPath = new Path();
  private final float mSize;

  EdgeMarkers(float density) {
    mSize = 9 * density;
    mOutline.setStyle(Paint.Style.STROKE);
    mOutline.setStrokeWidth(1.5f * density);
    mOutline.setColor(0xc0000000);
  }

  static synchronized boolean isStairs(Context context, int glyph) {
    if (sStairs == null) {
      sStairs = new HashSet<>();
      try (BufferedReader reader =
          new BufferedReader(
              new InputStreamReader(
                  context.getAssets().open("mapeditor/catalog.tsv"), StandardCharsets.UTF_8))) {
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
          String[] fields = line.split("\t");
          if (fields.length > 2
              && fields[0].equals("t")
              && (fields[2].contains("staircase") || fields[2].contains("ladder"))) {
            sStairs.add(Integer.parseInt(fields[1]));
          }
        }
      } catch (IOException | NumberFormatException e) {
        // Without the catalog, only the monsters are shown
      }
    }
    return sStairs.contains(glyph);
  }

  /**
   * Draws a marker for each stairs or monster whose square is outside the frame.
   *
   * @param ofsX screen position of the left of the map
   * @param ofsY screen position of the top of the map
   */
  void draw(
      Canvas canvas, NHW_Map map, RectF frame, float ofsX, float ofsY, float tileW, float tileH) {
    if (map.mContext == null || frame.width() <= 4 * mSize || frame.height() <= 4 * mSize) return;
    float inset = mSize * 1.5f;
    float left = frame.left + inset;
    float right = frame.right - inset;
    float top = frame.top + inset;
    float bottom = frame.bottom - inset;
    for (int y = 0; y < NHW_Map.TileRows; y++) {
      for (int x = 0; x < NHW_Map.TileCols; x++) {
        NHW_Map.Tile tile = map.mTiles[y][x];
        int glyph = tile.glyph;
        if (glyph < 0 || (x == map.mPlayerPos.x && y == map.mPlayerPos.y)) continue;
        int color;
        if (glyph < Tileset.MONSTER_TILES) {
          if ((tile.overlay & map.mTileset.OVERLAY_PET) != 0) continue;
          color = MONSTER_COLOR;
        } else if (isStairs(map.mContext, glyph)) {
          color = STAIRS_COLOR;
        } else {
          continue;
        }
        float cx = ofsX + (x + .5f) * tileW;
        float cy = ofsY + (y + .5f) * tileH;
        if (cx >= frame.left && cx <= frame.right && cy >= frame.top && cy <= frame.bottom) {
          continue;
        }
        float mx = Math.max(left, Math.min(right, cx));
        float my = Math.max(top, Math.min(bottom, cy));
        float[][] widgets = map.mWidgetRects;
        if (widgets != null && widgets.length > 0) {
          float[] moved = avoid(mx, my, mSize, inset, left, top, right, bottom, widgets);
          mx = moved[0];
          my = moved[1];
        }
        arrow(canvas, mx, my, (float) Math.atan2(cy - my, cx - mx), color);
      }
    }
  }

  /**
   * Where to draw a marker so that no widget hides it: beside the widget that covers it, on the
   * side of the map. Its place is kept when there is no free place inside the frame.
   *
   * @param widgets left, top, right and bottom of each widget, in the coordinates of the map
   */
  static float[] avoid(
      float x,
      float y,
      float size,
      float inset,
      float left,
      float top,
      float right,
      float bottom,
      float[][] widgets) {
    float mx = x;
    float my = y;
    for (int tries = 0; tries < 4; tries++) {
      float[] hit = null;
      for (float[] w : widgets) {
        if (mx + size > w[0] && mx - size < w[2] && my + size > w[1] && my - size < w[3]) {
          hit = w;
          break;
        }
      }
      if (hit == null) return new float[] {mx, my};
      if (x >= right) mx = hit[0] - inset;
      else if (x <= left) mx = hit[2] + inset;
      else if (y <= top) my = hit[3] + inset;
      else my = hit[1] - inset;
      if (mx < left || mx > right || my < top || my > bottom) break;
    }
    return new float[] {x, y};
  }

  private void arrow(Canvas canvas, float x, float y, float angle, int color) {
    float cos = (float) Math.cos(angle);
    float sin = (float) Math.sin(angle);
    float back = mSize * .6f;
    float half = mSize * .7f;
    mPath.reset();
    mPath.moveTo(x + cos * mSize, y + sin * mSize);
    mPath.lineTo(x - cos * back - sin * half, y - sin * back + cos * half);
    mPath.lineTo(x - cos * back + sin * half, y - sin * back - cos * half);
    mPath.close();
    mFill.setColor(color);
    canvas.drawPath(mPath, mFill);
    canvas.drawPath(mPath, mOutline);
  }
}
