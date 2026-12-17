package com.tbd.forkfront.engine;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.system.ErrnoException;
import android.system.Os;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.ui.Util;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Starts the engine on a level made by the player, in a debug-mode game apart from the others.
 *
 * <p>The engine can only start once per process, so the app starts again. The game in progress was
 * saved when the editor covered it, as when the app is left.
 */
public final class TryLevel {
  /**
   * Name of the character of the tries (TRYLEVEL_NAME in androidmain.c). The engine deletes its
   * previous game at each try, so no other character may have it.
   */
  public static final String CHARACTER = "Maptest";

  private static final String PREF_KEY = "try_level";
  private static final String FILE_NAME = "maptest.lua";

  /**
   * The character is known beforehand, so that the try starts without questions. No pet: only what
   * is on the map.
   */
  private static final String OPTIONS =
      "role:valkyrie,race:human,gender:female,align:neutral,pettype:none,!legacy,!tutorial";

  private TryLevel() {}

  /** Folder of the engine's files. */
  public static File getDataDir(Context context) {
    String dir = PreferenceManager.getDefaultSharedPreferences(context).getString("datadir", "");
    if (!dir.isEmpty()) return new File(dir);
    File external = context.getExternalFilesDir(null);
    return external != null ? external : context.getFilesDir();
  }

  /** Ends the process and starts the app again on the level. */
  public static void start(Activity activity, String script) throws IOException {
    File file = new File(getDataDir(activity), FILE_NAME);
    Files.write(file.toPath(), script.getBytes(StandardCharsets.UTF_8));
    // commit(): the process ends right after
    if (!PreferenceManager.getDefaultSharedPreferences(activity)
        .edit()
        .putBoolean(PREF_KEY, true)
        .commit()) throw new IOException("cannot write the preferences");
    Util.restartApp(activity);
  }

  /** Passes the level to the engine, once. Call it before starting the engine. */
  public static void applyToEngine(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    if (!prefs.getBoolean(PREF_KEY, false)) return;
    prefs.edit().remove(PREF_KEY).commit();
    try {
      String options = Os.getenv("NETHACKOPTIONS");
      Os.setenv("NETHACKOPTIONS", options == null ? OPTIONS : options + "," + OPTIONS, true);
      Os.setenv("NETHACK_TRYLEVEL", FILE_NAME, true);
    } catch (ErrnoException e) {
      Log.print("Cannot try the level: " + e);
    }
  }
}
