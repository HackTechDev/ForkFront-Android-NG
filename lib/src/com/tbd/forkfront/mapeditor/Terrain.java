package com.tbd.forkfront.mapeditor;

/** What a square of the map is made of. */
enum Terrain {
  STONE(' ', ' ', "stone", "stone"),
  FLOOR('.', '.', "floor of a room", "floor of a room"),
  WALL('-', '-', "main walls horizontal", "wall"),
  CORRIDOR('#', '#', "corridor", "corridor"),
  DOORWAY('d', '+', "no door", "doorway"),
  OPEN_DOOR('o', '+', "horizontal open door", "open door"),
  CLOSED_DOOR('+', '+', "horizontal closed door", "closed door"),
  LOCKED_DOOR('x', '+', "horizontal closed door", null),
  SECRET_DOOR('S', 'S', "horizontal closed door", null),
  STAIRS_UP('<', '.', "staircase up", "staircase up"),
  STAIRS_DOWN('>', '.', "staircase down", "staircase down"),
  ALTAR('_', '.', "unaligned altar", "altar"),
  FOUNTAIN('{', '{', "fountain", "fountain"),
  THRONE('\\', '\\', "throne", "opulent throne"),
  SINK('K', 'K', "sink", "sink"),
  GRAVE('|', '.', "grave", "grave"),
  POOL('P', 'P', "pool", "water"),
  LAVA('L', 'L', "molten lava", "molten lava"),
  ICE('I', 'I', "ice", "ice"),
  TREE('T', 'T', "tree", "tree"),
  BARS('F', 'F', "iron bars", "iron bars");

  /** Letter in the editor's files, also shown when the game has no tiles. */
  final char code;

  /** Letter in the engine's level files. */
  final char mapChar;

  final String tileName;

  /** The engine's name for it, or null if it has none. */
  final String symbol;

  Terrain(char code, char mapChar, String tileName, String symbol) {
    this.code = code;
    this.mapChar = mapChar;
    this.tileName = tileName;
    this.symbol = symbol;
  }

  static Terrain fromCode(char code) {
    for (Terrain t : values()) if (t.code == code) return t;
    return STONE;
  }

  boolean isDoor() {
    return this == DOORWAY
        || this == OPEN_DOOR
        || this == CLOSED_DOOR
        || this == LOCKED_DOOR
        || this == SECRET_DOOR;
  }

  /** Walls join with it. */
  boolean isWallLike() {
    return this == WALL || this == BARS || isDoor();
  }

  boolean canHoldTrap() {
    return this == FLOOR || this == CORRIDOR;
  }

  boolean canHoldThings() {
    return this != STONE
        && this != WALL
        && this != TREE
        && this != BARS
        && (!isDoor() || this == DOORWAY || this == OPEN_DOOR);
  }
}
