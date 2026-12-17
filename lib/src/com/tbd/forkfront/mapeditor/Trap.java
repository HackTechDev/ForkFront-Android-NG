package com.tbd.forkfront.mapeditor;

/** Traps, with their name in the engine's level files and the one shown to the player. */
enum Trap {
  ARROW("arrow", "arrow trap"),
  DART("dart", "dart trap"),
  ROCK("falling rock", "falling rock trap"),
  BOARD("board", "squeaky board"),
  BEAR("bear", "bear trap"),
  MINE("land mine", "land mine"),
  BOULDER("rolling boulder", "rolling boulder trap"),
  SLEEP("sleep gas", "sleeping gas trap"),
  RUST("rust", "rust trap"),
  FIRE("fire", "fire trap"),
  PIT("pit", "pit"),
  SPIKES("spiked pit", "spiked pit"),
  HOLE("hole", "hole"),
  TRAPDOOR("trap door", "trap door"),
  TELEPORT("teleport", "teleportation trap"),
  LEVEL_TELEPORT("level teleport", "level teleporter"),
  WEB("web", "web"),
  STATUE("statue", "statue trap"),
  MAGIC("magic", "magic trap"),
  ANTI_MAGIC("anti magic", "anti-magic field"),
  POLYMORPH("polymorph", "polymorph trap");

  final String id;

  /** Name of the tile, and of the symbol in the engine's messages. */
  final String symbol;

  Trap(String id, String symbol) {
    this.id = id;
    this.symbol = symbol;
  }

  static Trap fromId(String id) {
    for (Trap t : values()) if (t.id.equals(id)) return t;
    return null;
  }
}
