package com.tbd.forkfront.mapeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import com.google.android.material.color.MaterialColors;
import com.tbd.forkfront.window.map.Tileset;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The map being drawn. One finger uses the tool, two fingers move and zoom; with a gamepad, the
 * D-pad moves a cursor and A uses the tool on it.
 */
public class MapEditorView extends View {
  enum Tool {
    PENCIL,
    ROOM,
    ERASER,
    HAND
  }

  interface Listener {
    void onMapChanged();
  }

  private static final int MAX_UNDO = 50;
  private static final float MAX_CELL_DP = 72;

  private final TextPaint mTilePaint = new TextPaint();
  private final TextPaint mTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mBackPaint = new Paint();
  private final Paint mGridPaint = new Paint();
  private final Paint mMarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Rect mRect = new Rect();
  private final ScaleGestureDetector mScaleDetector;

  private final Deque<LevelMap.Snapshot> mUndo = new ArrayDeque<>();
  private LevelMap mMap = new LevelMap();
  private Tileset mTileset;
  private Catalog mCatalog;
  private Listener mListener;
  private Brush mBrush;
  private Tool mTool = Tool.PENCIL;

  // Where the map is on the screen
  private float mCellW;
  private float mLeft;
  private float mTop;
  private boolean mPlaced;

  // The gesture in progress
  private LevelMap.Snapshot mBefore;
  private boolean mMoving;
  private float mLastX;
  private float mLastY;
  private int mFirstCellX;
  private int mFirstCellY;
  private int mCellX;
  private int mCellY;

  // Gamepad cursor, and first corner of the room
  private boolean mShowCursor;
  private int mCursorX;
  private int mCursorY;
  private boolean mHasCorner;
  private int mCornerX;
  private int mCornerY;

  public MapEditorView(Context context, AttributeSet attrs) {
    super(context, attrs);
    setFocusable(true);
    setFocusableInTouchMode(true);
    setDefaultFocusHighlightEnabled(false);
    mBackPaint.setColor(color(com.google.android.material.R.attr.colorSurfaceContainerLowest));
    mGridPaint.setColor(color(com.google.android.material.R.attr.colorOutlineVariant));
    mGridPaint.setAlpha(90);
    mTextPaint.setColor(color(com.google.android.material.R.attr.colorOnSurface));
    mTextPaint.setTypeface(Typeface.MONOSPACE);
    mTextPaint.setTextAlign(Paint.Align.CENTER);
    mMarkPaint.setColor(color(com.google.android.material.R.attr.colorPrimary));
    mMarkPaint.setStyle(Paint.Style.STROKE);
    mScaleDetector =
        new ScaleGestureDetector(
            context,
            new ScaleGestureDetector.SimpleOnScaleGestureListener() {
              @Override
              public boolean onScale(ScaleGestureDetector detector) {
                zoom(detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                return true;
              }
            });
    mScaleDetector.setQuickScaleEnabled(false);
  }

  private int color(int attr) {
    return MaterialColors.getColor(this, attr);
  }

  void setup(Tileset tileset, Catalog catalog, Listener listener) {
    mTileset = tileset;
    mCatalog = catalog;
    mListener = listener;
  }

  LevelMap getMap() {
    return mMap;
  }

  void setMap(LevelMap map) {
    mMap = map;
    mUndo.clear();
    mHasCorner = false;
    mBefore = null;
    mPlaced = false;
    invalidate();
  }

  void setBrush(Brush brush) {
    mBrush = brush;
  }

  void setTool(Tool tool) {
    mTool = tool;
    mHasCorner = false;
    invalidate();
  }

  boolean canUndo() {
    return !mUndo.isEmpty();
  }

  void undo() {
    if (mUndo.isEmpty()) return;
    mMap.restore(mUndo.pop());
    mListener.onMapChanged();
    invalidate();
  }

  // ____________________________________________________________________________________
  // Place on the screen

  private float cellH() {
    if (!mTileset.hasTiles()) return mCellW * 1.6f;
    return mCellW * mTileset.getTileHeight() / mTileset.getTileWidth();
  }

  /** Width of a square when the whole map is visible. */
  private float fitCellW() {
    float ratio = cellH() / mCellW;
    return Math.min((float) getWidth() / LevelMap.WIDTH, getHeight() / (LevelMap.HEIGHT * ratio));
  }

  private void placeMap() {
    mPlaced = true;
    mCellW = 1; // For the proportions
    // Large enough to draw with a finger, on what is already drawn
    mCellW = Math.max(fitCellW(), 22 * getResources().getDisplayMetrics().density);
    float[] center = mMap.findCenter();
    mLeft = getWidth() / 2f - center[0] * mCellW;
    mTop = getHeight() / 2f - center[1] * cellH();
    keepOnScreen();
  }

  private void zoom(float factor, float focusX, float focusY) {
    float old = mCellW;
    float max = MAX_CELL_DP * getResources().getDisplayMetrics().density;
    mCellW = Math.max(fitCellW(), Math.min(max, mCellW * factor));
    float scale = mCellW / old;
    mLeft = focusX - (focusX - mLeft) * scale;
    mTop = focusY - (focusY - mTop) * scale;
    keepOnScreen();
  }

  private void keepOnScreen() {
    mLeft = clamp(mLeft, getWidth(), LevelMap.WIDTH * mCellW);
    mTop = clamp(mTop, getHeight(), LevelMap.HEIGHT * cellH());
    invalidate();
  }

  private static float clamp(float start, float screen, float size) {
    if (size <= screen) return (screen - size) / 2;
    return Math.max(screen - size, Math.min(0, start));
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    super.onSizeChanged(w, h, oldW, oldH);
    if (!mPlaced || oldW == 0) return;
    // Keep the same square in the middle
    mLeft += (w - oldW) / 2f;
    mTop += (h - oldH) / 2f;
    mCellW = Math.max(mCellW, fitCellW());
    keepOnScreen();
  }

  // ____________________________________________________________________________________
  // Drawing

  @Override
  protected void onDraw(Canvas canvas) {
    if (getWidth() == 0 || getHeight() == 0) return;
    if (!mPlaced) placeMap();
    float cellH = cellH();
    int x1 = Math.max(0, (int) Math.floor(-mLeft / mCellW));
    int y1 = Math.max(0, (int) Math.floor(-mTop / cellH));
    int x2 = Math.min(LevelMap.WIDTH - 1, (int) ((getWidth() - mLeft) / mCellW));
    int y2 = Math.min(LevelMap.HEIGHT - 1, (int) ((getHeight() - mTop) / cellH));
    mTextPaint.setTextSize(cellH * 0.75f);
    canvas.drawRect(
        mLeft, mTop, mLeft + LevelMap.WIDTH * mCellW, mTop + LevelMap.HEIGHT * cellH, mBackPaint);
    for (int y = y1; y <= y2; y++) {
      for (int x = x1; x <= x2; x++) drawCell(canvas, x, y);
    }
    for (int x = x1; x <= x2 + 1; x++) {
      float px = mLeft + x * mCellW;
      canvas.drawLine(px, mTop + y1 * cellH, px, mTop + (y2 + 1) * cellH, mGridPaint);
    }
    for (int y = y1; y <= y2 + 1; y++) {
      float py = mTop + y * cellH;
      canvas.drawLine(mLeft + x1 * mCellW, py, mLeft + (x2 + 1) * mCellW, py, mGridPaint);
    }
    if (mMap.hasStart()) drawStart(canvas, mMap.getStartX(), mMap.getStartY());
    if (mBefore != null && mTool == Tool.ROOM && !mMoving) {
      drawFrame(canvas, mFirstCellX, mFirstCellY, mCellX, mCellY);
    } else if (mShowCursor) {
      drawFrame(
          canvas,
          mHasCorner ? mCornerX : mCursorX,
          mHasCorner ? mCornerY : mCursorY,
          mCursorX,
          mCursorY);
    }
  }

  private void cellRect(int x, int y) {
    float cellH = cellH();
    // Rounded the same way on both sides, so that the tiles join
    mRect.set(
        Math.round(mLeft + x * mCellW),
        Math.round(mTop + y * cellH),
        Math.round(mLeft + (x + 1) * mCellW),
        Math.round(mTop + (y + 1) * cellH));
  }

  private void drawCell(Canvas canvas, int x, int y) {
    Cell cell = mMap.get(x, y);
    if (cell.terrain == Terrain.STONE) return;
    int tile;
    char letter;
    // As in the game, only what is on top shows
    if (cell.monster != null) {
      tile = mCatalog.getMonsterTile(cell.monster);
      letter = 'm';
    } else if (cell.object != null) {
      tile = mCatalog.getObjectTile(cell.objectClass, cell.object);
      letter = cell.objectClass;
    } else if (cell.trap != null) {
      tile = mCatalog.getTerrainTile(cell.trap.symbol);
      letter = '^';
    } else {
      tile = mCatalog.getTerrainTile(mMap.getTileName(x, y));
      letter = cell.terrain.code;
    }
    cellRect(x, y);
    if (tile >= 0 && mTileset.hasTiles()) {
      mTileset.drawTile(canvas, tile, mRect, mTilePaint);
      // Same tile as a closed door: tell them apart
      if (cell.terrain == Terrain.SECRET_DOOR) drawLetter(canvas, '?');
      else if (cell.terrain == Terrain.LOCKED_DOOR) drawLetter(canvas, 'x');
    } else {
      drawLetter(canvas, letter);
    }
  }

  private void drawLetter(Canvas canvas, char letter) {
    float y = mRect.exactCenterY() - (mTextPaint.ascent() + mTextPaint.descent()) / 2;
    canvas.drawText(String.valueOf(letter), mRect.exactCenterX(), y, mTextPaint);
  }

  private void drawStart(Canvas canvas, int x, int y) {
    cellRect(x, y);
    mMarkPaint.setStrokeWidth(Math.max(2, mRect.width() / 10f));
    canvas.drawCircle(mRect.exactCenterX(), mRect.exactCenterY(), mRect.width() * 0.4f, mMarkPaint);
    drawLetter(canvas, '@');
  }

  private void drawFrame(Canvas canvas, int x1, int y1, int x2, int y2) {
    float cellH = cellH();
    mMarkPaint.setStrokeWidth(2 * getResources().getDisplayMetrics().density);
    canvas.drawRect(
        mLeft + Math.min(x1, x2) * mCellW,
        mTop + Math.min(y1, y2) * cellH,
        mLeft + (Math.max(x1, x2) + 1) * mCellW,
        mTop + (Math.max(y1, y2) + 1) * cellH,
        mMarkPaint);
  }

  // ____________________________________________________________________________________
  // Touch

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    if (!mPlaced) return false;
    mScaleDetector.onTouchEvent(event);
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        requestFocus();
        mShowCursor = false;
        mHasCorner = false;
        mMoving = mTool == Tool.HAND;
        if (!mMoving) startStroke(cellX(event.getX()), cellY(event.getY()));
        break;
      case MotionEvent.ACTION_POINTER_DOWN:
        // It was not a stroke, but the first finger of two
        cancelStroke();
        mMoving = true;
        break;
      case MotionEvent.ACTION_MOVE:
        if (mMoving) {
          mLeft += centerX(event) - mLastX;
          mTop += centerY(event) - mLastY;
          keepOnScreen();
        } else if (mBefore != null) {
          for (int i = 0; i < event.getHistorySize(); i++) {
            strokeTo(cellX(event.getHistoricalX(i)), cellY(event.getHistoricalY(i)));
          }
          strokeTo(cellX(event.getX()), cellY(event.getY()));
        }
        break;
      case MotionEvent.ACTION_UP:
        endStroke();
        break;
      case MotionEvent.ACTION_CANCEL:
        cancelStroke();
        break;
      default:
        break;
    }
    mLastX = centerX(event);
    mLastY = centerY(event);
    return true;
  }

  /** Middle of the fingers that are still on the screen. */
  private static float centerX(MotionEvent event) {
    return center(event, true);
  }

  private static float centerY(MotionEvent event) {
    return center(event, false);
  }

  private static float center(MotionEvent event, boolean x) {
    int leaving =
        event.getActionMasked() == MotionEvent.ACTION_POINTER_UP ? event.getActionIndex() : -1;
    float sum = 0;
    int count = 0;
    for (int i = 0; i < event.getPointerCount(); i++) {
      if (i == leaving) continue;
      sum += x ? event.getX(i) : event.getY(i);
      count++;
    }
    return sum / count;
  }

  private int cellX(float x) {
    return (int) Math.floor((x - mLeft) / mCellW);
  }

  private int cellY(float y) {
    return (int) Math.floor((y - mTop) / cellH());
  }

  private void startStroke(int x, int y) {
    mBefore = mMap.save();
    mFirstCellX = mCellX = x;
    mFirstCellY = mCellY = y;
    if (mTool != Tool.ROOM) useTool(x, y);
    invalidate();
  }

  /** Goes through every square since the last one, however fast the finger is. */
  private void strokeTo(int x, int y) {
    if (x == mCellX && y == mCellY) return;
    if (mTool == Tool.ROOM) {
      mCellX = Math.max(0, Math.min(LevelMap.WIDTH - 1, x));
      mCellY = Math.max(0, Math.min(LevelMap.HEIGHT - 1, y));
    } else {
      int steps = Math.max(Math.abs(x - mCellX), Math.abs(y - mCellY));
      int fromX = mCellX;
      int fromY = mCellY;
      for (int i = 1; i <= steps; i++) {
        useTool(
            fromX + Math.round((float) (x - fromX) * i / steps),
            fromY + Math.round((float) (y - fromY) * i / steps));
      }
      mCellX = x;
      mCellY = y;
    }
    invalidate();
  }

  private void useTool(int x, int y) {
    if (mTool == Tool.ERASER) mMap.erase(x, y);
    else if (mTool == Tool.PENCIL && mBrush != null) mMap.paint(x, y, mBrush);
  }

  private void endStroke() {
    if (mBefore == null) return;
    if (mTool == Tool.ROOM && LevelMap.contains(mFirstCellX, mFirstCellY)) {
      mMap.drawRoom(mFirstCellX, mFirstCellY, mCellX, mCellY);
    }
    if (!mBefore.isSameAs(mMap)) {
      mUndo.push(mBefore);
      if (mUndo.size() > MAX_UNDO) mUndo.removeLast();
      mListener.onMapChanged();
      performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
    mBefore = null;
    invalidate();
  }

  private void cancelStroke() {
    if (mBefore == null) return;
    mMap.restore(mBefore);
    mBefore = null;
    invalidate();
  }

  // ____________________________________________________________________________________
  // Gamepad

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    switch (keyCode) {
      case KeyEvent.KEYCODE_DPAD_LEFT:
        moveCursor(-1, 0);
        return true;
      case KeyEvent.KEYCODE_DPAD_RIGHT:
        moveCursor(1, 0);
        return true;
      case KeyEvent.KEYCODE_DPAD_UP:
        moveCursor(0, -1);
        return true;
      case KeyEvent.KEYCODE_DPAD_DOWN:
        moveCursor(0, 1);
        return true;
      case KeyEvent.KEYCODE_DPAD_CENTER:
      case KeyEvent.KEYCODE_BUTTON_A:
        if (event.getRepeatCount() == 0) useToolOnCursor();
        return true;
      default:
        return super.onKeyDown(keyCode, event);
    }
  }

  private void moveCursor(int dx, int dy) {
    if (!mPlaced) return;
    if (mShowCursor) {
      mCursorX = Math.max(0, Math.min(LevelMap.WIDTH - 1, mCursorX + dx));
      mCursorY = Math.max(0, Math.min(LevelMap.HEIGHT - 1, mCursorY + dy));
    } else {
      // Where the player is looking
      mCursorX = cellX(getWidth() / 2f);
      mCursorY = cellY(getHeight() / 2f);
    }
    mShowCursor = true;
    // Scroll to it
    float cellH = cellH();
    float x = mLeft + mCursorX * mCellW;
    float y = mTop + mCursorY * cellH;
    if (x < 0) mLeft -= x;
    else if (x + mCellW > getWidth()) mLeft -= x + mCellW - getWidth();
    if (y < 0) mTop -= y;
    else if (y + cellH > getHeight()) mTop -= y + cellH - getHeight();
    keepOnScreen();
  }

  private void useToolOnCursor() {
    if (!mShowCursor) {
      moveCursor(0, 0);
      return;
    }
    if (mTool == Tool.HAND) return;
    if (mTool == Tool.ROOM && !mHasCorner) {
      mHasCorner = true;
      mCornerX = mCursorX;
      mCornerY = mCursorY;
      return;
    }
    startStroke(mCursorX, mCursorY);
    if (mTool == Tool.ROOM) {
      mFirstCellX = mCornerX;
      mFirstCellY = mCornerY;
      mHasCorner = false;
    }
    endStroke();
  }
}
