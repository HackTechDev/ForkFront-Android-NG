package com.tbd.forkfront.ui;

import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.NetHackIO;

/** Where the game stands: turns, depth, experience, gold and the creatures vanquished. */
public final class GameStatsDialog {
  /** Lines of the engine before the creatures vanquished. */
  static final int SUMMARY_LINES = 5;

  private GameStatsDialog() {}

  public static void show(AppCompatActivity activity, NH_State state) {
    state
        .getCommands()
        .query(
            NetHackIO.QUERY_GAME_STATS,
            0,
            0,
            lines -> {
              if (activity.isFinishing()) return;
              if (lines == null) {
                Toast.makeText(activity, R.string.game_stats_unavailable, Toast.LENGTH_SHORT)
                    .show();
                return;
              }
              new MaterialAlertDialogBuilder(activity)
                  .setTitle(R.string.game_stats_title)
                  .setMessage(format(lines, activity.getString(R.string.game_stats_most)))
                  .setPositiveButton(R.string.close, null)
                  .show();
            });
  }

  /** The summary, then the creatures vanquished under their heading, if any. */
  static String format(String[] lines, String heading) {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < lines.length; i++) {
      if (i == SUMMARY_LINES) text.append("\n\n").append(heading);
      if (text.length() > 0) text.append('\n');
      text.append(lines[i]);
    }
    return text.toString();
  }
}
