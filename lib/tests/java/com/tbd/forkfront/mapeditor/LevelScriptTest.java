package com.tbd.forkfront.mapeditor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelScriptTest {
  private static Brush brush(Brush.Kind kind, String id, char objectClass) {
    return new Brush(kind, id, objectClass, 0, ' ', id, null);
  }

  private static Brush terrain(Terrain terrain) {
    return brush(Brush.Kind.TERRAIN, terrain.name(), '\0');
  }

  private static LevelMap room() {
    LevelMap map = new LevelMap();
    map.drawRoom(5, 5, 1, 2); // Corners in any order
    return map;
  }

  private static String[] mapRows(String script) {
    int start = script.indexOf("[[\n") + 3;
    return script.substring(start, script.indexOf("]]", start)).split("\n");
  }

  @Test
  public void emptyMapCannotBeTried() {
    assertNull(LevelScript.write(new LevelMap()));
  }

  @Test
  public void roomIsWrittenAtItsPlace() {
    String[] rows = mapRows(LevelScript.write(room()));
    assertEquals(LevelMap.HEIGHT, rows.length);
    for (String row : rows) assertEquals(LevelMap.WIDTH, row.length());
    assertEquals(" ----- ", rows[2].substring(0, 7));
    assertEquals(" |...| ", rows[3].substring(0, 7));
    assertEquals(" |...| ", rows[4].substring(0, 7));
    assertEquals(" ----- ", rows[5].substring(0, 7));
  }

  @Test
  public void doorsFollowTheirWall() {
    LevelMap map = room();
    map.paint(5, 3, terrain(Terrain.LOCKED_DOOR));
    map.paint(3, 2, terrain(Terrain.OPEN_DOOR));
    assertEquals("vertical closed door", map.getTileName(5, 3));
    assertEquals("horizontal open door", map.getTileName(3, 2));
    assertEquals("main walls vertical", map.getTileName(5, 4));
    assertEquals("main walls tlcorn", map.getTileName(1, 2));
    String script = LevelScript.write(map);
    assertTrue(script.contains("des.door(\"locked\", 5,3)"));
    assertTrue(script.contains("des.door(\"open\", 3,2)"));
  }

  @Test
  public void heroStartsNearTheStairsByDefault() {
    LevelMap map = new LevelMap();
    map.drawRoom(10, 2, 30, 8);
    map.paint(20, 5, terrain(Terrain.STAIRS_UP));
    assertTrue(LevelScript.write(map).contains("region = {19,4,19,4}"));
    map.paint(28, 7, brush(Brush.Kind.START, "", '\0'));
    assertTrue(LevelScript.write(map).contains("region = {28,7,28,7}"));
  }

  @Test
  public void startGoesAwayWhenCovered() {
    LevelMap map = room();
    map.setStart(3, 3);
    map.paint(3, 3, terrain(Terrain.POOL));
    assertFalse(map.hasStart());
  }

  @Test
  public void namesAreQuoted() {
    LevelMap map = room();
    map.paint(2, 3, brush(Brush.Kind.OBJECT, "amulet of ESP", '"'));
    assertTrue(
        LevelScript.write(map)
            .contains("des.object({ id = \"amulet of ESP\", class = \"\\\"\", x = 2, y = 3 })"));
  }

  @Test
  public void eraserTakesThingsFirst() {
    LevelMap map = room();
    map.paint(2, 3, brush(Brush.Kind.MONSTER, "newt", '\0'));
    map.erase(2, 3);
    assertEquals(Terrain.FLOOR, map.get(2, 3).terrain);
    assertNull(map.get(2, 3).monster);
    map.erase(2, 3);
    assertEquals(Terrain.STONE, map.get(2, 3).terrain);
  }

  @Test
  public void wallsHoldNothing() {
    LevelMap map = room();
    map.paint(1, 3, brush(Brush.Kind.MONSTER, "newt", '\0'));
    assertTrue(map.get(1, 3).isBare());
    // In the rock, it digs its place
    map.paint(40, 10, brush(Brush.Kind.MONSTER, "newt", '\0'));
    assertEquals(Terrain.FLOOR, map.get(40, 10).terrain);
  }
}
