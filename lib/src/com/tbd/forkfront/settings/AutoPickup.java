package com.tbd.forkfront.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.system.ErrnoException;
import android.system.Os;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.Log;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Automatic pickup chosen in the settings. The engine applies it once the game is restored, since a
 * saved game keeps its own choice: options given through NETHACKOPTIONS would only reach new games.
 */
public final class AutoPickup {
  public static final String PREF_MODE = "autopickup_mode";
  public static final String PREF_TYPES = "autopickup_types";

  /** Object classes that can be chosen, in the order of the settings. */
  private static final String CLASSES = "$?!=\"/+*(%[)";

  /** Used until the player chooses: the line left commented out in defaults.nh. */
  public static final Set<String> DEFAULT_TYPES =
      new HashSet<>(Arrays.asList("$", "\"", "=", "/", "!", "?", "+"));

  private AutoPickup() {}

  /** Passes the choice to the engine. Call it before starting the engine. */
  public static void applyToEngine(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    String mode = prefs.getString(PREF_MODE, "");
    String value = null;
    if (mode.equals("off")) {
      value = "-";
    } else if (mode.equals("on")) {
      Set<String> types = prefs.getStringSet(PREF_TYPES, DEFAULT_TYPES);
      StringBuilder classes = new StringBuilder();
      for (char c : CLASSES.toCharArray()) {
        if (types.contains(String.valueOf(c))) classes.append(c);
      }
      // No class chosen: the engine would pick up everything
      value = classes.length() == 0 ? "-" : classes.toString();
    }
    try {
      if (value == null) Os.unsetenv("NETHACK_PICKUP");
      else Os.setenv("NETHACK_PICKUP", value, true);
    } catch (ErrnoException e) {
      Log.print("Cannot set the automatic pickup: " + e);
    }
  }
}
