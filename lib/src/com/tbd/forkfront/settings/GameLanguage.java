package com.tbd.forkfront.settings;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.system.ErrnoException;
import android.system.Os;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.R;
import java.util.Locale;

/**
 * Language chosen in the settings, for the engine and for the interface.
 *
 * <p>Languages are values of the engine's "language" option, such as "fr" or "fr@cyber". The choice
 * is read once per process, so that the interface and the engine change together, the next time the
 * game starts.
 */
public final class GameLanguage {
  public static final String PREF_KEY = "game_language";

  private static String sChoice;

  private GameLanguage() {}

  private static synchronized String getChoice(Context context) {
    if (sChoice == null) {
      sChoice = PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_KEY, "");
    }
    return sChoice;
  }

  /**
   * The language of the engine, as far as known here, or "" for English. Without a choice, the
   * engine follows defaults.nh, which is expected to keep the app's own language.
   */
  public static String getEngineLanguage(Context context) {
    String language = getChoice(context);
    if (language.isEmpty()) language = context.getString(R.string.default_language);
    return language.equals("en") ? "" : language;
  }

  /** Returns a context whose resources are in the chosen language. */
  public static Context wrap(Context context) {
    String language = getChoice(context);
    if (language.isEmpty()) {
      // Without a choice, follow the phone, in the app's own variant of its language if any
      language = context.getString(R.string.default_language);
      String phoneLanguage = Resources.getSystem().getConfiguration().locale.getLanguage();
      if (language.isEmpty() || !toLocale(language).getLanguage().equals(phoneLanguage)) {
        return context;
      }
    }
    Configuration config = new Configuration();
    config.fontScale = 0; // Not set: only override the locale
    config.setLocale(toLocale(language));
    return context.createConfigurationContext(config);
  }

  /**
   * Passes the choice to the engine, which reads it after defaults.nh. Call it before starting the
   * engine.
   */
  public static void applyToEngine(Context context) {
    String language = getChoice(context);
    if (language.isEmpty()) return;
    try {
      Os.setenv("NETHACKOPTIONS", "language:" + language, true);
    } catch (ErrnoException e) {
      Log.print("Cannot set the game language: " + e);
    }
  }

  /**
   * A theme such as "fr@cyber" becomes the locale fr-XC, whose resources are in values-fr-rXC. XC
   * is a region code reserved for private use: Gradle fails on locale variants (values-b+fr+cyber).
   */
  private static Locale toLocale(String language) {
    int at = language.indexOf('@');
    return Locale.forLanguageTag(
        at < 0 ? language.replace('_', '-') : language.substring(0, at) + "-XC");
  }
}
