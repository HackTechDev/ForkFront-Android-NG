package com.tbd.forkfront.engine;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class SaveMetadata {
  private final String role;
  private final String race;
  private final String gender;
  private final String alignment;
  private final boolean wizard;
  private final boolean hasMetadata;
  private String summary = "";

  public SaveMetadata(
      String role,
      String race,
      String gender,
      String alignment,
      boolean wizard,
      boolean hasMetadata) {
    this.role = role;
    this.race = race;
    this.gender = gender;
    this.alignment = alignment;
    this.wizard = wizard;
    this.hasMetadata = hasMetadata;
  }

  /** The name of a character in the names of its files, as regularize() in androidunix.c. */
  public static String fileName(String plname) {
    return plname.replaceAll("[./ :]", "_");
  }

  /** The file of this character with this ending ("" for the save itself), or null. */
  private static File findFile(File saveDir, String plname, String ending) {
    if (saveDir == null || !saveDir.isDirectory()) return null;
    String regularized = fileName(plname);
    String[] suffixes = {plname + ending, regularized + ending};
    File[] entries = saveDir.listFiles();
    if (entries == null) return null;
    for (File f : entries) {
      String name = f.getName();
      for (String suffix : suffixes) {
        // The save is the user id then the name: "1sam", beside "1sam.meta"
        if (name.endsWith(suffix)
            && name.length() > suffix.length()
            && Character.isDigit(name.charAt(0))
            && (!ending.isEmpty()
                || isDigits(name.substring(0, name.length() - suffix.length())))) {
          return f;
        }
      }
    }
    return null;
  }

  private static boolean isDigits(String s) {
    for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
    return !s.isEmpty();
  }

  /** When the game of this character was last saved, in milliseconds, or 0 if unknown. */
  public static long lastPlayed(File saveDir, String plname) {
    File save = findFile(saveDir, plname, "");
    if (save == null) save = findFile(saveDir, plname, ".meta");
    return save != null ? save.lastModified() : 0;
  }

  public static SaveMetadata load(File saveDir, String plname) {
    File metaFile = findFile(saveDir, plname, ".meta");

    if (metaFile == null) {
      android.util.Log.d("NH_SaveMetadata", "No meta file found for " + plname + " in " + saveDir);
      return new SaveMetadata("", "", "", "", false, false);
    }

    Map<String, String> values = new HashMap<>();
    try (BufferedReader reader = new BufferedReader(new FileReader(metaFile))) {
      String line;
      while ((line = reader.readLine()) != null) {
        int idx = line.indexOf('=');
        if (idx > 0) {
          values.put(line.substring(0, idx), line.substring(idx + 1));
        }
      }
    } catch (IOException e) {
      return new SaveMetadata("", "", "", "", false, false);
    }

    SaveMetadata meta =
        new SaveMetadata(
            values.get("role"),
            values.get("race"),
            values.get("gender"),
            values.get("alignment"),
            "1".equals(values.get("wizard")),
            true);
    String summary = values.get("summary");
    if (summary != null) meta.summary = summary;
    return meta;
  }

  /** Where the game stood at the last save, as on the status line: "Dlvl:2 HP:16(16) T:1". */
  public String getSummary() {
    return summary;
  }

  public String getRole() {
    return role != null ? role : "";
  }

  public String getRace() {
    return race != null ? race : "";
  }

  public String getGender() {
    return gender != null ? gender : "";
  }

  public String getAlignment() {
    return alignment != null ? alignment : "";
  }

  public boolean isWizard() {
    return wizard;
  }

  public boolean hasMetadata() {
    return hasMetadata;
  }
}
