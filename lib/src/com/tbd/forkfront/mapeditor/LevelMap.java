package com.tbd.forkfront.mapeditor;

import java.util.Arrays;

/** The level being drawn. */
final class LevelMap {
  /** The largest map a level file can have (MAP_X_LIM and MAP_Y_LIM in sp_lev.h). */
  static final int WIDTH = 76;

  static final int HEIGHT = 21;

  static final class Snapshot {
    private final Cell[] cells;
    private final int startX;
    private final int startY;

    private Snapshot(LevelMap map) {
      cells = map.mCells.clone();
      startX = map.mStartX;
      startY = map.mStartY;
    }

    boolean isSameAs(LevelMap map) {
      return startX == map.mStartX && startY == map.mStartY && Arrays.equals(cells, map.mCells);
    }
  }

  private Cell[] mCells = new Cell[WIDTH * HEIGHT];
  private int mStartX = -1;
  private int mStartY = -1;
  private boolean mLit = true;

  LevelMap() {
    Arrays.fill(mCells, Cell.STONE);
  }

  static boolean contains(int x, int y) {
    return x >= 0 && y >= 0 && x < WIDTH && y < HEIGHT;
  }

  Cell get(int x, int y) {
    return contains(x, y) ? mCells[y * WIDTH + x] : Cell.STONE;
  }

  void set(int x, int y, Cell cell) {
    if (!contains(x, y)) return;
    mCells[y * WIDTH + x] = cell;
    if (isStart(x, y) && !(cell.terrain == Terrain.FLOOR && cell.isBare())) clearStart();
  }

  boolean isLit() {
    return mLit;
  }

  void setLit(boolean lit) {
    mLit = lit;
  }

  boolean hasStart() {
    return mStartX >= 0;
  }

  int getStartX() {
    return mStartX;
  }

  int getStartY() {
    return mStartY;
  }

  boolean isStart(int x, int y) {
    return hasStart() && x == mStartX && y == mStartY;
  }

  /** The engine only lets the hero arrive on a bare floor. */
  void setStart(int x, int y) {
    if (!contains(x, y)) return;
    clearStart();
    set(x, y, Cell.FLOOR);
    mStartX = x;
    mStartY = y;
  }

  private void clearStart() {
    mStartX = mStartY = -1;
  }

  void paint(int x, int y, Brush brush) {
    if (!contains(x, y)) return;
    if (brush.kind == Brush.Kind.START) {
      setStart(x, y);
      return;
    }
    Cell cell = get(x, y);
    if (brush.kind == Brush.Kind.TERRAIN) {
      set(x, y, cell.withTerrain(Terrain.valueOf(brush.id)));
      return;
    }
    // Things put in the rock dig their place
    if (cell.terrain == Terrain.STONE) cell = Cell.FLOOR;
    if (brush.kind == Brush.Kind.TRAP) {
      if (cell.terrain.canHoldTrap()) set(x, y, cell.withTrap(Trap.valueOf(brush.id)));
    } else if (cell.terrain.canHoldThings()) {
      set(
          x,
          y,
          brush.kind == Brush.Kind.MONSTER
              ? cell.withMonster(brush.id)
              : cell.withObject(brush.id, brush.objectClass));
    }
  }

  /** Takes away what lies on the square or, if it is bare, the square itself. */
  void erase(int x, int y) {
    Cell cell = get(x, y);
    if (isStart(x, y)) clearStart();
    else if (!cell.isBare()) set(x, y, new Cell(cell.terrain, null, null, null, 0));
    else set(x, y, Cell.STONE);
  }

  /** Draws a room between two opposite corners, walls included. */
  void drawRoom(int x1, int y1, int x2, int y2) {
    int left = Math.min(x1, x2);
    int right = Math.max(x1, x2);
    int top = Math.min(y1, y2);
    int bottom = Math.max(y1, y2);
    if (right - left < 2 || bottom - top < 2) return; // No space inside
    Cell wall = new Cell(Terrain.WALL, null, null, null, 0);
    for (int y = top; y <= bottom; y++) {
      for (int x = left; x <= right; x++) {
        boolean edge = x == left || x == right || y == top || y == bottom;
        set(x, y, edge ? wall : Cell.FLOOR);
      }
    }
  }

  private static final int LEFT = 1;
  private static final int RIGHT = 2;
  private static final int UP = 4;
  private static final int DOWN = 8;

  private int wallsAround(int x, int y) {
    return (get(x - 1, y).terrain.isWallLike() ? LEFT : 0)
        | (get(x + 1, y).terrain.isWallLike() ? RIGHT : 0)
        | (get(x, y - 1).terrain.isWallLike() ? UP : 0)
        | (get(x, y + 1).terrain.isWallLike() ? DOWN : 0);
  }

  /** Whether a wall or a door stands in a wall that goes up and down. */
  boolean isVertical(int x, int y) {
    int around = wallsAround(x, y);
    return (around & (LEFT | RIGHT)) == 0 && (around & (UP | DOWN)) != 0;
  }

  /** Name of the tile for the terrain of a square, which depends on the walls around it. */
  String getTileName(int x, int y) {
    Terrain t = get(x, y).terrain;
    if (t == Terrain.WALL) return "main walls " + wallShape(x, y);
    if (t.isDoor() && isVertical(x, y)) return t.tileName.replace("horizontal", "vertical");
    return t.tileName;
  }

  private String wallShape(int x, int y) {
    switch (wallsAround(x, y)) {
      case UP:
      case DOWN:
      case UP | DOWN:
        return "vertical";
      case RIGHT | DOWN:
        return "tlcorn";
      case LEFT | DOWN:
        return "trcorn";
      case RIGHT | UP:
        return "blcorn";
      case LEFT | UP:
        return "brcorn";
      case LEFT | RIGHT | UP:
        return "tuwall";
      case LEFT | RIGHT | DOWN:
        return "tdwall";
      case UP | DOWN | LEFT:
        return "tlwall";
      case UP | DOWN | RIGHT:
        return "trwall";
      case LEFT | RIGHT | UP | DOWN:
        return "cross wall";
      default:
        return "horizontal";
    }
  }

  /** Middle of what is drawn, or of the map if it is empty. */
  float[] findCenter() {
    int left = WIDTH;
    int right = -1;
    int top = HEIGHT;
    int bottom = -1;
    for (int y = 0; y < HEIGHT; y++) {
      for (int x = 0; x < WIDTH; x++) {
        if (get(x, y).terrain == Terrain.STONE) continue;
        left = Math.min(left, x);
        right = Math.max(right, x);
        top = Math.min(top, y);
        bottom = y;
      }
    }
    if (right < 0) return new float[] {WIDTH / 2f, HEIGHT / 2f};
    return new float[] {(left + right + 1) / 2f, (top + bottom + 1) / 2f};
  }

  Snapshot save() {
    return new Snapshot(this);
  }

  void restore(Snapshot snapshot) {
    mCells = snapshot.cells.clone();
    mStartX = snapshot.startX;
    mStartY = snapshot.startY;
  }
}
