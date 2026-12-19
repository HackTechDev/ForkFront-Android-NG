package com.tbd.forkfront.engine;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Copies of the games kept under a name before a risky moment ("before Sokoban"), to go back to. A
 * form of cheating, off unless the setting is on. Restoring one replaces all the games, as an
 * import does, the next time the app starts.
 */
public final class NamedCopies {
  public static final String SETTING = "namedCopies";
  private static final String DIR = "named_copies";
  private static final String ENDING = ".zip";

  private NamedCopies() {}

  /** One copy: its name and when it was made. */
  public static final class Copy {
    public final String name;
    public final long date;
    final File file;

    Copy(String name, long date, File file) {
      this.name = name;
      this.date = date;
      this.file = file;
    }
  }

  public static boolean isEnabled(Context context) {
    return androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        .getBoolean(SETTING, false);
  }

  private static File dir(Context context) {
    File dir = new File(context.getFilesDir(), DIR);
    if (!dir.isDirectory()) {
      dir.mkdirs();
      // The engine's umask applies to the whole process
      dir.setExecutable(true, true);
      dir.setReadable(true, true);
      dir.setWritable(true, true);
    }
    return dir;
  }

  /** The name a file stands for, or null if it is not a copy. */
  static String nameOf(String fileName) {
    if (!fileName.endsWith(ENDING) || fileName.length() == ENDING.length()) return null;
    return Uri.decode(fileName.substring(0, fileName.length() - ENDING.length()));
  }

  /** The copies, the newest first. */
  public static List<Copy> list(Context context) {
    List<Copy> copies = new ArrayList<>();
    File[] files = dir(context).listFiles();
    if (files == null) return copies;
    for (File file : files) {
      String name = nameOf(file.getName());
      if (name != null && file.isFile()) copies.add(new Copy(name, file.lastModified(), file));
    }
    Collections.sort(copies, (a, b) -> Long.compare(b.date, a.date));
    return copies;
  }

  /**
   * Keeps the games as they are now under this name. The engine first writes the state of the game
   * in progress. Runs for a while: not on the UI thread.
   */
  public static void make(Context context, NetHackIO io, String name) throws IOException {
    io.saveState();
    File file = new File(dir(context), Uri.encode(name) + ENDING);
    File tmp = new File(file.getPath() + ".tmp");
    try (FileOutputStream out = new FileOutputStream(tmp)) {
      SaveTransfer.exportTo(context, out);
      out.getFD().sync();
    }
    if (!tmp.renameTo(file)) {
      tmp.delete();
      throw new IOException("Cannot rename " + tmp);
    }
  }

  /** Checks a copy like a file to import; {@link SaveTransfer#confirmImport} then applies it. */
  public static SaveTransfer.Info check(Context context, Copy copy) throws IOException {
    try (InputStream in = new FileInputStream(copy.file)) {
      return SaveTransfer.checkImport(context, in);
    }
  }

  public static void delete(Copy copy) {
    copy.file.delete();
  }
}
