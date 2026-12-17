package com.tbd.forkfront.mapeditor;

/** Something the player can put on the map. */
final class Brush {
  enum Kind {
    TERRAIN,
    TRAP,
    MONSTER,
    OBJECT,
    /** Where the hero arrives. */
    START
  }

  final Kind kind;

  /** Name of the enum value for terrain and traps, the engine's name for the rest. */
  final String id;

  final char objectClass;
  final int tile;

  /** Shown instead of the tile if the game has no tiles. */
  final char letter;

  final String label;
  final String detail;

  Brush(
      Kind kind, String id, char objectClass, int tile, char letter, String label, String detail) {
    this.kind = kind;
    this.id = id;
    this.objectClass = objectClass;
    this.tile = tile;
    this.letter = letter;
    this.label = label;
    this.detail = detail;
  }
}
