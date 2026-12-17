package com.tbd.forkfront.mapeditor;

import android.content.Context;
import android.net.Uri;
import com.tbd.forkfront.Log;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The player's maps, in the app's private folder. The one being drawn is also kept there, so that
 * nothing is lost when the editor closes.
 */
final class MapStore {
  static final String SUFFIX = ".json";
  static final int MAX_NAME_LENGTH = 40;

  /** Far more than a full map needs. */
  private static final int MAX_FILE_SIZE = 1 << 20;

  static final class Draft {
    LevelMap map = new LevelMap();

    /** Null if it was never saved. */
    String name;

    /** Changed since it was saved. */
    boolean changed;
  }

  private final File mDir;
  private final File mDraft;

  MapStore(Context context) {
    mDir = new File(context.getFilesDir(), "maps");
    mDraft = new File(context.getFilesDir(), "map_draft" + SUFFIX);
  }

  List<String> list() {
    List<String> names = new ArrayList<>();
    String[] files = mDir.list();
    if (files != null) {
      for (String file : files) {
        if (file.endsWith(SUFFIX)) {
          names.add(Uri.decode(file.substring(0, file.length() - SUFFIX.length())));
        }
      }
    }
    names.sort(String.CASE_INSENSITIVE_ORDER);
    return Collections.unmodifiableList(names);
  }

  boolean exists(String name) {
    return getFile(name).exists();
  }

  LevelMap load(String name) throws IOException {
    try {
      return fromJson(read(getFile(name)));
    } catch (JSONException | IllegalArgumentException e) {
      throw new IOException(e);
    }
  }

  void save(String name, LevelMap map) throws IOException {
    Files.createDirectories(mDir.toPath());
    // The engine's umask, which applies to the whole process, makes folders that can't be entered
    if (!mDir.setExecutable(true, true)) throw new IOException("cannot open " + mDir);
    try {
      write(getFile(name), toJson(map));
    } catch (JSONException e) {
      throw new IOException(e);
    }
  }

  static void write(OutputStream out, LevelMap map) throws IOException {
    try {
      out.write(toJson(map).toString().getBytes(StandardCharsets.UTF_8));
    } catch (JSONException e) {
      throw new IOException(e);
    }
  }

  /** Reads a map from a file that may be anything. */
  static LevelMap read(InputStream in) throws IOException {
    byte[] data = in.readNBytes(MAX_FILE_SIZE + 1);
    if (data.length > MAX_FILE_SIZE) throw new IOException("too large for a map");
    try {
      return fromJson(new JSONObject(new String(data, StandardCharsets.UTF_8)));
    } catch (JSONException | RuntimeException e) {
      throw new IOException(e);
    }
  }

  /** Returns the name itself or, if a map already has it, the name with a number. */
  String findFreeName(String name) {
    String base = name.trim();
    if (base.length() > MAX_NAME_LENGTH) base = base.substring(0, MAX_NAME_LENGTH).trim();
    String free = base;
    for (int i = 2; exists(free); i++) {
      String end = " (" + i + ")";
      int length = Math.min(base.length(), MAX_NAME_LENGTH - end.length());
      free = base.substring(0, length) + end;
    }
    return free;
  }

  void delete(String name) throws IOException {
    Files.deleteIfExists(getFile(name).toPath());
  }

  Draft loadDraft() {
    Draft draft = new Draft();
    if (!mDraft.exists()) return draft;
    try {
      JSONObject json = read(mDraft);
      draft.map = fromJson(json);
      draft.name = json.has("name") ? json.getString("name") : null;
      draft.changed = json.optBoolean("changed");
    } catch (IOException | JSONException | IllegalArgumentException e) {
      Log.print("Cannot read the map draft: " + e);
    }
    return draft;
  }

  void saveDraft(Draft draft) {
    try {
      JSONObject json = toJson(draft.map);
      json.putOpt("name", draft.name);
      json.put("changed", draft.changed);
      write(mDraft, json);
    } catch (IOException | JSONException e) {
      Log.print("Cannot write the map draft: " + e);
    }
  }

  private File getFile(String name) {
    return new File(mDir, Uri.encode(name) + SUFFIX);
  }

  private static JSONObject read(File file) throws IOException, JSONException {
    return new JSONObject(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
  }

  private static void write(File file, JSONObject json) throws IOException {
    // Through another file, so that a failure can't damage the map
    File tmp = new File(file.getPath() + ".tmp");
    Files.write(tmp.toPath(), json.toString().getBytes(StandardCharsets.UTF_8));
    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
  }

  private static JSONObject toJson(LevelMap map) throws JSONException {
    JSONArray rows = new JSONArray();
    JSONArray things = new JSONArray();
    for (int y = 0; y < LevelMap.HEIGHT; y++) {
      StringBuilder row = new StringBuilder();
      for (int x = 0; x < LevelMap.WIDTH; x++) {
        Cell cell = map.get(x, y);
        row.append(cell.terrain.code);
        if (cell.isBare()) continue;
        JSONObject thing = new JSONObject().put("x", x).put("y", y);
        if (cell.trap != null) thing.put("trap", cell.trap.id);
        if (cell.monster != null) thing.put("monster", cell.monster);
        if (cell.object != null) {
          thing.put("object", cell.object).put("class", String.valueOf(cell.objectClass));
        }
        things.put(thing);
      }
      rows.put(row.toString());
    }
    JSONObject json = new JSONObject();
    json.put("version", 1).put("lit", map.isLit()).put("rows", rows).put("things", things);
    if (map.hasStart()) {
      json.put("start", new JSONArray().put(map.getStartX()).put(map.getStartY()));
    }
    return json;
  }

  private static LevelMap fromJson(JSONObject json) throws JSONException {
    LevelMap map = new LevelMap();
    map.setLit(json.optBoolean("lit", true));
    JSONArray rows = json.getJSONArray("rows");
    for (int y = 0; y < rows.length(); y++) {
      String row = rows.getString(y);
      for (int x = 0; x < row.length(); x++) {
        map.set(x, y, Cell.STONE.withTerrain(Terrain.fromCode(row.charAt(x))));
      }
    }
    JSONArray things = json.getJSONArray("things");
    for (int i = 0; i < things.length(); i++) {
      JSONObject thing = things.getJSONObject(i);
      int x = thing.getInt("x");
      int y = thing.getInt("y");
      String object = thing.has("object") ? thing.getString("object") : null;
      map.set(
          x,
          y,
          new Cell(
              map.get(x, y).terrain,
              Trap.fromId(thing.optString("trap")),
              thing.has("monster") ? thing.getString("monster") : null,
              object,
              object == null ? 0 : thing.getString("class").charAt(0)));
    }
    JSONArray start = json.optJSONArray("start");
    if (start != null) map.setStart(start.getInt(0), start.getInt(1));
    return map;
  }
}
