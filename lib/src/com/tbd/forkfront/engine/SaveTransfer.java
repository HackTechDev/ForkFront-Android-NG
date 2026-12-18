package com.tbd.forkfront.engine;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.window.map.Tileset;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Scanner;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Copies the player's games to a zip file and back.
 *
 * <p>The engine keeps its files open while it runs, so an import is only prepared here. It is
 * applied by {@link #applyPendingImport} the next time the app starts, before the engine.
 */
public final class SaveTransfer {
  private static final String INFO_ENTRY = "forkfront-saves.properties";
  private static final String FORMAT = "1";
  private static final long MAX_SIZE = 64L * 1024 * 1024;

  /** Saved games, level files of running games, bones, scores and logs. Nothing else is copied. */
  private static final Pattern GAME_FILE =
      Pattern.compile(
          "save/[^/\\\\]+|\\d+[^/\\\\]+\\.\\d+|bon[^/\\\\]+|record|logfile|xlogfile|nhuuid"
              + "|[^/\\\\]+\\.dumplog\\.txt");

  /** The tiles whose colors the player changed, by tileset and maybe by character. */
  private static final String LOOKS = "looks/";

  private static final Pattern LOOK_FILE =
      Pattern.compile("looks/[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)?/\\d+\\.json");

  private static final Pattern SAVED_GAME = Pattern.compile("save/\\d+([^./]+)(\\.gz)?");
  private static final Pattern RUNNING_GAME = Pattern.compile("\\d+([^./]+)\\.0");

  // In the app's private storage
  private static final String CHECKED = "import-checked.zip"; // Waiting for the player's answer
  private static final String PENDING = "import-pending.zip"; // To apply, after a backup
  private static final String APPLYING = "import-applying.zip"; // The backup is complete
  private static final String BACKUP = "before-import.zip";

  /** Rescue copies made at start, rescue-1.zip being the newest. */
  private static final String RESCUE = "rescue-%d.zip";

  public static final int RESCUE_COUNT = 2;

  /** What the games were at the last rescue copy, to make a new one only when they change. */
  private static final String RESCUE_STATE = "rescueState";

  private SaveTransfer() {}

  /** What a file contains, to show to the player. */
  public static final class Info {
    public final Date date;
    public final List<String> characters;

    private Info(Date date, List<String> characters) {
      this.date = date;
      this.characters = characters;
    }
  }

  /** Thrown when a file is not an export of this game, is damaged, or is too old or too recent. */
  public static final class BadFileException extends IOException {
    private BadFileException(String message) {
      super(message);
    }
  }

  /** Directory of the engine's files, or null if the game was never started. */
  private static File getDataDir(Context context) {
    String path = PreferenceManager.getDefaultSharedPreferences(context).getString("datadir", "");
    File dir = new File(path);
    return !path.isEmpty() && dir.isDirectory() ? dir : null;
  }

  public static void exportTo(Context context, OutputStream out) throws IOException {
    File dataDir = getDataDir(context);
    if (dataDir == null) throw new IOException("No data directory");
    export(context, dataDir, out);
  }

  private static void export(Context context, File dataDir, OutputStream out) throws IOException {
    Properties info = new Properties();
    info.setProperty("format", FORMAT);
    info.setProperty("version", String.valueOf(getDataVersion(context)));
    info.setProperty("date", String.valueOf(System.currentTimeMillis()));

    ZipOutputStream zip = new ZipOutputStream(out);
    zip.putNextEntry(new ZipEntry(INFO_ENTRY));
    info.store(zip, null);
    zip.closeEntry();
    for (String name : listGameFiles(dataDir)) {
      zip.putNextEntry(new ZipEntry(name));
      try (InputStream in = new FileInputStream(new File(dataDir, name))) {
        copy(in, zip, Long.MAX_VALUE);
      }
      zip.closeEntry();
    }
    File looksDir = getLooksDir(context);
    for (String name : listLooks(looksDir)) {
      zip.putNextEntry(new ZipEntry(LOOKS + name));
      try (InputStream in = new FileInputStream(new File(looksDir, name))) {
        copy(in, zip, Long.MAX_VALUE);
      }
      zip.closeEntry();
    }
    zip.finish();
    zip.flush();
  }

  private static List<String> listGameFiles(File dataDir) {
    List<String> names = new ArrayList<>();
    addGameFiles(dataDir, "", names);
    addGameFiles(new File(dataDir, "save"), "save/", names);
    Collections.sort(names);
    return names;
  }

  private static File getLooksDir(Context context) {
    return new File(context.getFilesDir(), Tileset.LOOKS_DIR);
  }

  /** The files of the looks, relative to their folder. */
  private static List<String> listLooks(File looksDir) {
    List<String> names = new ArrayList<>();
    addLooks(looksDir, "", names);
    Collections.sort(names);
    return names;
  }

  private static void addLooks(File dir, String prefix, List<String> names) {
    File[] files = dir.listFiles();
    if (files == null) return;
    for (File file : files) {
      String name = prefix + file.getName();
      if (file.isDirectory()) addLooks(file, name + "/", names);
      else if (LOOK_FILE.matcher(LOOKS + name).matches()) names.add(name);
    }
  }

  private static void deleteTree(File file) {
    File[] files = file.listFiles();
    if (files != null) for (File f : files) deleteTree(f);
    file.delete();
  }

  private static void addGameFiles(File dir, String prefix, List<String> names) {
    File[] files = dir.listFiles();
    if (files == null) return;
    for (File file : files) {
      String name = prefix + file.getName();
      if (file.isFile() && GAME_FILE.matcher(name).matches()) names.add(name);
    }
  }

  /** Copies and checks a file to import. Nothing changes until {@link #confirmImport}. */
  public static Info checkImport(Context context, InputStream in) throws IOException {
    File checked = new File(context.getFilesDir(), CHECKED);
    try (OutputStream out = new FileOutputStream(checked)) {
      copy(in, out, MAX_SIZE);
    }
    try {
      return readInfo(context, checked);
    } catch (IOException e) {
      checked.delete();
      throw e;
    }
  }

  public static boolean hasBackup(Context context) {
    return new File(context.getFilesDir(), BACKUP).isFile();
  }

  /** Like {@link #checkImport}, for the games replaced by the last import. */
  public static Info checkBackup(Context context) throws IOException {
    try (InputStream in = new FileInputStream(new File(context.getFilesDir(), BACKUP))) {
      return checkImport(context, in);
    }
  }

  /** Makes the checked file replace the games the next time the app starts. */
  public static void confirmImport(Context context) throws IOException {
    rename(new File(context.getFilesDir(), CHECKED), new File(context.getFilesDir(), PENDING));
  }

  public static void cancelImport(Context context) {
    new File(context.getFilesDir(), CHECKED).delete();
  }

  /**
   * Applies a confirmed import, if any. Call it before starting the engine. If the app is killed in
   * the middle, the next call finishes the work.
   */
  public static void applyPendingImport(Context context, File dataDir) {
    File pending = new File(context.getFilesDir(), PENDING);
    File applying = new File(context.getFilesDir(), APPLYING);
    try {
      if (pending.isFile()) {
        File backup = new File(context.getFilesDir(), BACKUP);
        File newBackup = new File(context.getFilesDir(), BACKUP + ".new");
        try (FileOutputStream out = new FileOutputStream(newBackup)) {
          export(context, dataDir, out);
          out.getFD().sync();
        }
        rename(newBackup, backup);
        rename(pending, applying);
      }
      if (applying.isFile()) {
        replaceGameFiles(applying, dataDir, getLooksDir(context));
        applying.delete();
        Log.print("Games imported");
      }
    } catch (IOException e) {
      // Kept for the next start if the games are being replaced
      Log.print("Import failed: " + e);
      pending.delete();
    }
  }

  private static File rescueFile(Context context, int n) {
    return new File(context.getFilesDir(), String.format(Locale.ROOT, RESCUE, n));
  }

  /**
   * Keeps a copy of the games as they are before the engine starts, if they changed since the last
   * copy. The older copy is kept too: if a game was damaged while saving, the copy before is still
   * good.
   */
  public static void makeRescueCopy(Context context, File dataDir) {
    try {
      List<String> names = listGameFiles(dataDir);
      boolean hasGame = false;
      StringBuilder state = new StringBuilder();
      for (String name : names) {
        File file = new File(dataDir, name);
        if (name.startsWith("save/") || RUNNING_GAME.matcher(name).matches()) hasGame = true;
        state.append(name).append(':').append(file.length()).append(':');
        state.append(file.lastModified()).append('\n');
      }
      SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
      String hash = Integer.toHexString(state.toString().hashCode()) + "-" + state.length();
      if (!hasGame || hash.equals(prefs.getString(RESCUE_STATE, ""))) return;

      File newCopy = new File(context.getFilesDir(), "rescue.new");
      try (FileOutputStream out = new FileOutputStream(newCopy)) {
        export(context, dataDir, out);
        out.getFD().sync();
      }
      for (int n = RESCUE_COUNT; n > 1; n--) {
        File older = rescueFile(context, n - 1);
        if (older.isFile()) rename(older, rescueFile(context, n));
      }
      rename(newCopy, rescueFile(context, 1));
      prefs.edit().putString(RESCUE_STATE, hash).apply();
    } catch (IOException e) {
      Log.print("Rescue copy failed: " + e);
    }
  }

  /** The rescue copies, newest first; null where there is none or it cannot be read. */
  public static Info[] listRescueCopies(Context context) {
    Info[] infos = new Info[RESCUE_COUNT];
    for (int n = 1; n <= RESCUE_COUNT; n++) {
      File file = rescueFile(context, n);
      if (!file.isFile()) continue;
      try {
        infos[n - 1] = readInfo(context, file);
      } catch (IOException e) {
        infos[n - 1] = null;
      }
    }
    return infos;
  }

  public static boolean hasRescueCopy(Context context) {
    return rescueFile(context, 1).isFile();
  }

  /** Like {@link #checkImport}, for a rescue copy: 1 for the newest. */
  public static Info checkRescueCopy(Context context, int n) throws IOException {
    try (InputStream in = new FileInputStream(rescueFile(context, n))) {
      return checkImport(context, in);
    }
  }

  private static void replaceGameFiles(File source, File dataDir, File looksDir)
      throws IOException {
    File tmpDir = new File(dataDir, "import.tmp");
    File tmpSaveDir = new File(tmpDir, "save");
    tmpSaveDir.mkdirs();
    File tmpLooks = new File(looksDir.getPath() + ".tmp");
    deleteTree(tmpLooks);
    boolean hasLooks = false;
    List<String> names = new ArrayList<>();
    try (ZipFile zip = new ZipFile(source)) {
      for (ZipEntry entry : Collections.list(zip.entries())) {
        String name = entry.getName();
        if (LOOK_FILE.matcher(name).matches()) {
          File file = new File(tmpLooks, name.substring(LOOKS.length()));
          makeDirs(file.getParentFile());
          try (InputStream in = zip.getInputStream(entry);
              OutputStream out = new FileOutputStream(file)) {
            copy(in, out, MAX_SIZE);
          }
          hasLooks = true;
          continue;
        }
        if (!GAME_FILE.matcher(name).matches()) continue;
        try (InputStream in = zip.getInputStream(entry);
            OutputStream out = new FileOutputStream(new File(tmpDir, name))) {
          copy(in, out, MAX_SIZE);
        }
        names.add(name);
      }
    }

    // Everything is extracted: there is enough space
    for (String name : listGameFiles(dataDir)) {
      new File(dataDir, name).delete();
    }
    new File(dataDir, "save").mkdirs();
    for (String name : names) {
      rename(new File(tmpDir, name), new File(dataDir, name));
    }
    tmpSaveDir.delete();
    tmpDir.delete();

    // An export made before the looks were exported keeps the current ones
    if (hasLooks) {
      deleteTree(looksDir);
      rename(tmpLooks, looksDir);
    }
  }

  /** Folders that can be entered, whatever the engine's umask. */
  private static void makeDirs(File dir) {
    if (dir == null || dir.isDirectory()) return;
    makeDirs(dir.getParentFile());
    dir.mkdir();
    dir.setExecutable(true, true);
  }

  /** Reads the whole file, which also checks that it is not damaged. */
  private static Info readInfo(Context context, File file) throws IOException {
    Properties info = new Properties();
    TreeSet<String> characters = new TreeSet<>();
    try (ZipFile zip = new ZipFile(file)) {
      ZipEntry infoEntry = zip.getEntry(INFO_ENTRY);
      if (infoEntry == null) throw new BadFileException("Not an export");
      try (InputStream in = zip.getInputStream(infoEntry)) {
        info.load(in);
      }

      long left = MAX_SIZE;
      for (ZipEntry entry : Collections.list(zip.entries())) {
        String name = entry.getName();
        if (name.equals(INFO_ENTRY)) continue;
        boolean look = LOOK_FILE.matcher(name).matches();
        if (!look && !GAME_FILE.matcher(name).matches()) {
          throw new BadFileException("Unexpected " + name);
        }
        try (InputStream in = zip.getInputStream(entry)) {
          left -= copy(in, null, left);
        }
        Matcher m = SAVED_GAME.matcher(name);
        if (!m.matches()) m = RUNNING_GAME.matcher(name);
        if (m.matches()) characters.add(m.group(1));
      }
    } catch (IllegalArgumentException e) {
      throw new BadFileException("Damaged file");
    }

    if (!FORMAT.equals(info.getProperty("format"))) throw new BadFileException("Unknown format");
    try {
      // A new hundreds digit means incompatible saves, as in UpdateAssets
      if (Long.parseLong(info.getProperty("version", "")) / 100 != getDataVersion(context) / 100) {
        throw new BadFileException("Incompatible saves");
      }
      return new Info(
          new Date(Long.parseLong(info.getProperty("date", ""))), new ArrayList<>(characters));
    } catch (NumberFormatException e) {
      throw new BadFileException("Damaged file");
    }
  }

  private static long getDataVersion(Context context) throws IOException {
    try (Scanner s = new Scanner(context.getAssets().open("ver"))) {
      return s.nextLong();
    }
  }

  private static void rename(File from, File to) throws IOException {
    if (!from.renameTo(to)) throw new IOException("Cannot rename " + from + " to " + to);
  }

  /** Copies in to out, or only reads it if out is null. Returns the size. */
  private static long copy(InputStream in, OutputStream out, long maxSize) throws IOException {
    byte[] buf = new byte[16384];
    long size = 0;
    int n;
    while ((n = in.read(buf)) > 0) {
      size += n;
      if (size > maxSize) throw new BadFileException("Too large");
      if (out != null) out.write(buf, 0, n);
    }
    return size;
  }
}
