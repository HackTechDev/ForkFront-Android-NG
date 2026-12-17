package com.tbd.forkfront.mapeditor;

import java.util.Locale;

/** Writes a map as one of the engine's level files, in Lua (see lspo_* in sp_lev.c). */
final class LevelScript {
  private LevelScript() {}

  /** Returns null if there is no floor for the hero to stand on. */
  static String write(LevelMap map) {
    int[] start = findStart(map);
    if (start == null) return null;

    StringBuilder things = new StringBuilder();
    StringBuilder sb = new StringBuilder();
    sb.append("des.level_init({ style = \"solidfill\", fg = \" \" })\n");
    sb.append("des.level_flags(\"mazelevel\", \"noflip\")\n");
    // Column 0 does not exist in the engine
    sb.append("des.map({ x = 2, y = 0, map = [[\n");
    for (int y = 0; y < LevelMap.HEIGHT; y++) {
      for (int x = 0; x < LevelMap.WIDTH; x++) {
        Cell cell = map.get(x, y);
        char c = cell.terrain.mapChar;
        if (cell.terrain == Terrain.WALL && map.isVertical(x, y)) c = '|';
        sb.append(c);
        addTerrain(things, cell.terrain, x, y);
        addThings(things, cell, x, y);
      }
      sb.append('\n');
    }
    sb.append("]] })\n");
    if (map.isLit()) {
      add(
          sb,
          "des.region(selection.area(0,0,%d,%d), \"lit\")",
          LevelMap.WIDTH - 1,
          LevelMap.HEIGHT - 1);
    }
    add(sb, "des.teleport_region({ region = {%1$d,%2$d,%1$d,%2$d} })", start[0], start[1]);
    return sb.append(things).toString();
  }

  private static void addTerrain(StringBuilder sb, Terrain terrain, int x, int y) {
    switch (terrain) {
      case DOORWAY:
        add(sb, "des.door(\"nodoor\", %d,%d)", x, y);
        break;
      case OPEN_DOOR:
        add(sb, "des.door(\"open\", %d,%d)", x, y);
        break;
      case CLOSED_DOOR:
      case SECRET_DOOR: // Already hidden by its letter on the map
        add(sb, "des.door(\"closed\", %d,%d)", x, y);
        break;
      case LOCKED_DOOR:
        add(sb, "des.door(\"locked\", %d,%d)", x, y);
        break;
      case STAIRS_UP:
        add(sb, "des.stair(\"up\", %d,%d)", x, y);
        break;
      case STAIRS_DOWN:
        add(sb, "des.stair(\"down\", %d,%d)", x, y);
        break;
      case ALTAR:
        add(sb, "des.altar({ x = %d, y = %d, align = \"noalign\" })", x, y);
        break;
      case GRAVE:
        add(sb, "des.grave({ x = %d, y = %d })", x, y);
        break;
      default:
        break;
    }
  }

  private static void addThings(StringBuilder sb, Cell cell, int x, int y) {
    if (cell.trap != null) add(sb, "des.trap(%s, %d,%d)", quote(cell.trap.id), x, y);
    if (cell.object != null) {
      add(
          sb,
          "des.object({ id = %s, class = %s, x = %d, y = %d })",
          quote(cell.object),
          quote(String.valueOf(cell.objectClass)),
          x,
          y);
    }
    if (cell.monster != null) {
      add(sb, "des.monster({ id = %s, x = %d, y = %d })", quote(cell.monster), x, y);
    }
  }

  /** The chosen square or, without one, the bare floor nearest to the stairs up. */
  private static int[] findStart(LevelMap map) {
    if (map.hasStart()) return new int[] {map.getStartX(), map.getStartY()};
    int stairsX = 0;
    int stairsY = 0;
    for (int y = 0; y < LevelMap.HEIGHT; y++) {
      for (int x = 0; x < LevelMap.WIDTH; x++) {
        if (map.get(x, y).terrain == Terrain.STAIRS_UP) {
          stairsX = x;
          stairsY = y;
        }
      }
    }
    int[] best = null;
    int bestDistance = Integer.MAX_VALUE;
    for (int y = 0; y < LevelMap.HEIGHT; y++) {
      for (int x = 0; x < LevelMap.WIDTH; x++) {
        Cell cell = map.get(x, y);
        int distance = Math.max(Math.abs(x - stairsX), Math.abs(y - stairsY));
        if (cell.terrain == Terrain.FLOOR && cell.isBare() && distance < bestDistance) {
          best = new int[] {x, y};
          bestDistance = distance;
        }
      }
    }
    return best;
  }

  private static void add(StringBuilder sb, String format, Object... args) {
    // Locale.ROOT: some languages have their own digits
    sb.append(String.format(Locale.ROOT, format, args)).append('\n');
  }

  private static String quote(String s) {
    return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
  }
}
