package com.tbd.forkfront.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.R;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;

/**
 * Shows what the engine added to its paniclog since the last time: errors it could not recover
 * from, impossible situations, or a map of the editor that did not load.
 */
public final class CrashReport {
  private static final String PREF_SEEN = "paniclogSeen";
  private static final int MAX_BYTES = 8 * 1024;

  private CrashReport() {}

  public static void showIfNew(AppCompatActivity activity, String dataDir) {
    File log = new File(dataDir, "paniclog");
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
    long length = log.isFile() ? log.length() : 0;
    long seen = prefs.getLong(PREF_SEEN, -1);
    prefs.edit().putLong(PREF_SEEN, length).apply();
    // The first time, what is already there is old; a shorter file was replaced
    if (seen < 0 || length <= seen) return;

    String text;
    try {
      text = readFrom(log, Math.max(seen, length - MAX_BYTES)).trim();
    } catch (IOException e) {
      return;
    }
    if (text.isEmpty()) return;
    show(activity, text);
  }

  private static String readFrom(File file, long start) throws IOException {
    try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
      byte[] bytes = new byte[(int) (in.length() - start)];
      in.seek(start);
      in.readFully(bytes);
      return new String(bytes, StandardCharsets.UTF_8);
    }
  }

  private static void show(AppCompatActivity activity, String text) {
    float density = activity.getResources().getDisplayMetrics().density;
    int pad = Math.round(20 * density);
    TextView view = new TextView(activity);
    view.setText(text);
    view.setTypeface(Typeface.MONOSPACE);
    view.setTextSize(12);
    view.setTextIsSelectable(true);
    view.setPadding(pad, pad / 2, pad, 0);
    ScrollView scroll = new ScrollView(activity);
    scroll.addView(view);

    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.crash_report_title)
        .setView(scroll)
        .setNeutralButton(
            R.string.crash_report_copy,
            (d, which) -> {
              ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
              if (clipboard == null) return;
              clipboard.setPrimaryClip(ClipData.newPlainText("paniclog", text));
              Toast.makeText(activity, R.string.crash_report_copied, Toast.LENGTH_SHORT).show();
            })
        .setPositiveButton(android.R.string.ok, null)
        .show();
  }
}
