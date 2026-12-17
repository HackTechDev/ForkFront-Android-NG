package com.tbd.forkfront.mapeditor;

/** One square of the map. It never changes: the map replaces it. */
final class Cell {
  static final Cell STONE = new Cell(Terrain.STONE, null, null, null, 0);
  static final Cell FLOOR = new Cell(Terrain.FLOOR, null, null, null, 0);

  final Terrain terrain;
  final Trap trap;
  final String monster;
  final String object;

  /** The engine's symbol for the class of the object. */
  final char objectClass;

  Cell(Terrain terrain, Trap trap, String monster, String object, int objectClass) {
    this.terrain = terrain;
    this.trap = trap;
    this.monster = monster;
    this.object = object;
    this.objectClass = (char) objectClass;
  }

  boolean isBare() {
    return trap == null && monster == null && object == null;
  }

  Cell withTerrain(Terrain t) {
    boolean keep = t.canHoldThings();
    return new Cell(
        t,
        t.canHoldTrap() ? trap : null,
        keep ? monster : null,
        keep ? object : null,
        keep ? objectClass : 0);
  }

  Cell withTrap(Trap t) {
    return new Cell(terrain, t, monster, object, objectClass);
  }

  Cell withMonster(String id) {
    return new Cell(terrain, trap, id, object, objectClass);
  }

  Cell withObject(String id, char cls) {
    return new Cell(terrain, trap, monster, id, cls);
  }
}
