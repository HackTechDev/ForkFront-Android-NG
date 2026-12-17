package com.tbd.forkfront.mapeditor;

import android.content.Context;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.TryLevel;
import com.tbd.forkfront.settings.GameLanguage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Everything that can be put on a map, with its tile and its name in the game's language. */
final class Catalog {
  private static final String ASSET = "mapeditor/catalog.tsv";

  /** The engine's name for each class of objects (the explain field in defsym.h). */
  private static final String[][] CLASSES = {
    {")", "weapon"},
    {"[", "suit or piece of armor"},
    {"=", "ring"},
    {"\"", "amulet"},
    {"(", "useful item (pick-axe, key, lamp...)"},
    {"%", "piece of food"},
    {"!", "potion"},
    {"?", "scroll"},
    {"+", "spellbook"},
    {"/", "wand"},
    {"$", "pile of coins"},
    {"*", "gem or rock"},
    {"`", "boulder or statue"},
    {"0", "iron ball"},
    {"_", "iron chain"},
  };

  private final Map<String, Integer> mTerrainTiles = new HashMap<>();
  private final Map<String, Brush> mMonsters = new HashMap<>();
  private final Map<String, Brush> mObjects = new HashMap<>();
  private final List<List<Brush>> mBrushes = new ArrayList<>();

  /** Whether this game comes with the catalog, without which there is no editor. */
  static boolean isAvailable(Context context) {
    try (InputStream in = context.getAssets().open(ASSET)) {
      return true;
    } catch (IOException e) {
      return false;
    }
  }

  Catalog(Context context) {
    String language = GameLanguage.getEngineLanguage(context);
    GameText text =
        new GameText(
            language.isEmpty() ? null : new File(TryLevel.getDataDir(context), language + ".mo"));
    Map<String, String> classes = new HashMap<>();
    for (String[] c : CLASSES) classes.put(c[0], text.get("symbol", c[1]));

    List<Brush> monsters = new ArrayList<>();
    List<Brush> objects = new ArrayList<>();
    try (BufferedReader reader =
        new BufferedReader(
            new InputStreamReader(context.getAssets().open(ASSET), StandardCharsets.UTF_8))) {
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        String[] fields = line.split("\t");
        int tile = Integer.parseInt(fields[1]);
        String name = fields[2];
        String shown = fields.length > 4 ? fields[4] : name;
        switch (fields[0]) {
          case "t":
            mTerrainTiles.put(name, tile);
            break;
          case "m":
            Brush monster =
                new Brush(
                    Brush.Kind.MONSTER, name, '\0', tile, 'm', text.get("monster", shown), null);
            mMonsters.put(name, monster);
            monsters.add(monster);
            break;
          case "o":
            char cls = fields[3].charAt(0);
            Brush object =
                new Brush(
                    Brush.Kind.OBJECT,
                    name,
                    cls,
                    tile,
                    cls,
                    text.get("object", shown),
                    classes.get(fields[3]));
            mObjects.put(cls + name, object);
            objects.add(object);
            break;
          default:
            break;
        }
      }
    } catch (IOException | RuntimeException e) {
      Log.print("Cannot read the map catalog: " + e);
    }

    List<Brush> terrains = new ArrayList<>();
    for (Terrain t : Terrain.values()) {
      if (t == Terrain.STONE) continue; // It is what the eraser leaves
      String label;
      if (t == Terrain.LOCKED_DOOR) label = context.getString(R.string.map_locked_door);
      else if (t == Terrain.SECRET_DOOR) label = context.getString(R.string.map_secret_door);
      else label = text.get("symbol", t.symbol);
      terrains.add(
          new Brush(
              Brush.Kind.TERRAIN, t.name(), '\0', getTerrainTile(t.tileName), t.code, label, null));
    }
    terrains.add(
        new Brush(
            Brush.Kind.START, "", '\0', -1, '@', context.getString(R.string.map_start), null));
    List<Brush> traps = new ArrayList<>();
    for (Trap t : Trap.values()) {
      traps.add(
          new Brush(
              Brush.Kind.TRAP,
              t.name(),
              '\0',
              getTerrainTile(t.symbol),
              '^',
              text.get("symbol", t.symbol),
              null));
    }
    Collections.addAll(mBrushes, terrains, traps, monsters, objects);
  }

  /** The brushes of a tab of the picker: terrain, traps, monsters, objects. */
  List<Brush> getBrushes(int tab) {
    return mBrushes.get(tab);
  }

  /** Returns -1 if there is no such tile. */
  int getTerrainTile(String name) {
    Integer tile = mTerrainTiles.get(name);
    return tile == null ? -1 : tile;
  }

  /** Whether the engine knows everything on the map, which may come from anywhere. */
  boolean knows(LevelMap map) {
    for (int y = 0; y < LevelMap.HEIGHT; y++) {
      for (int x = 0; x < LevelMap.WIDTH; x++) {
        Cell cell = map.get(x, y);
        if (cell.monster != null && getMonsterTile(cell.monster) < 0) return false;
        if (cell.object != null && getObjectTile(cell.objectClass, cell.object) < 0) return false;
      }
    }
    return true;
  }

  int getMonsterTile(String name) {
    Brush brush = mMonsters.get(name);
    return brush == null ? -1 : brush.tile;
  }

  int getObjectTile(char objectClass, String name) {
    Brush brush = mObjects.get(objectClass + name);
    return brush == null ? -1 : brush.tile;
  }
}
