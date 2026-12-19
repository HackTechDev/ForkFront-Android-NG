package com.tbd.forkfront.ui;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.NetHackIO;
import java.util.ArrayList;
import java.util.List;

/**
 * What the hero remembers of the level: stairs, ladders, altars, fountains... A tap travels there;
 * "The whole dungeon" shows the overview of the game.
 */
public final class LevelFeaturesDialog {
  private LevelFeaturesDialog() {}

  /** One remembered place: its square, its distance from the hero and its name. */
  static final class Place {
    final int x;
    final int y;
    final int distance;
    final String name;

    Place(int x, int y, int distance, String name) {
      this.x = x;
      this.y = y;
      this.distance = distance;
      this.name = name;
    }
  }

  /** Reads the lines of the engine: x, y, distance and name, separated by tabs. */
  static List<Place> parse(String[] lines) {
    List<Place> places = new ArrayList<>();
    if (lines == null) return places;
    for (String line : lines) {
      String[] f = line.split("\t", 4);
      if (f.length < 4) continue;
      try {
        places.add(
            new Place(
                Integer.parseInt(f[0]), Integer.parseInt(f[1]), Integer.parseInt(f[2]), f[3]));
      } catch (NumberFormatException e) {
        // skipped
      }
    }
    return places;
  }

  public static void show(AppCompatActivity activity, NH_State state) {
    state
        .getCommands()
        .query(
            NetHackIO.QUERY_LEVEL_FEATURES,
            0,
            0,
            lines -> {
              if (activity.isFinishing()) return;
              if (lines == null) {
                // Not waiting for a command: the overview of the game, as before
                state.getCommands().sendStringCmd("#overview\n");
                return;
              }
              open(activity, state, parse(lines));
            });
  }

  private static void open(AppCompatActivity activity, NH_State state, List<Place> places) {
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.level_features_title)
            .setPositiveButton(
                R.string.level_features_all,
                (d, w) -> state.getCommands().sendStringCmd("#overview\n"))
            .setNegativeButton(R.string.close, null);
    if (places.isEmpty()) {
      builder.setMessage(R.string.level_features_none);
    } else {
      String[] items = new String[places.size()];
      for (int i = 0; i < items.length; i++) {
        Place p = places.get(i);
        String name = Character.toUpperCase(p.name.charAt(0)) + p.name.substring(1);
        items[i] =
            p.distance == 0
                ? activity.getString(R.string.level_features_here, name)
                : activity.getString(R.string.level_features_distance, name, p.distance);
      }
      builder.setItems(
          items,
          (d, which) -> {
            Place p = places.get(which);
            if (p.distance > 0) state.getCommands().sendPosCmd(p.x, p.y);
          });
    }
    builder.show();
  }
}
