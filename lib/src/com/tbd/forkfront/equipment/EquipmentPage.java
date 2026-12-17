package com.tbd.forkfront.equipment;

import android.app.Dialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.appbar.MaterialToolbar;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.window.map.TileView;
import com.tbd.forkfront.window.map.Tileset;

/** Full-screen page with what the hero wears and wields, laid out like a body. */
public class EquipmentPage {
  private static final int COLUMNS = 3;

  private EquipmentPage() {}

  public static void open(AppCompatActivity activity, NH_State state) {
    state
        .getCommands()
        .requestEquipment(
            slots -> {
              // The engine may answer later, if it was busy
              if (activity.isFinishing() || activity.isDestroyed()) return;
              if (slots == null) {
                Toast.makeText(activity, R.string.equipment_none, Toast.LENGTH_SHORT).show();
              } else {
                show(activity, new Equipment(slots), state.getTileset());
              }
            });
  }

  private static void show(AppCompatActivity activity, Equipment equipment, Tileset tileset) {
    Dialog dialog = new Dialog(activity, R.style.Theme_ForkFront);
    dialog.setContentView(R.layout.equipment);
    MaterialToolbar toolbar = dialog.findViewById(R.id.equipment_toolbar);
    toolbar.setNavigationOnClickListener(v -> dialog.dismiss());

    LinearLayout rows = dialog.findViewById(R.id.equipment_rows);
    LayoutInflater inflater = dialog.getLayoutInflater();
    LinearLayout row = null;
    for (Equipment.Slot slot : Equipment.Slot.values()) {
      if (slot.ordinal() % COLUMNS == 0) {
        row = new LinearLayout(dialog.getContext());
        rows.addView(row);
      }
      View cell = inflater.inflate(R.layout.equipment_slot, row, false);
      fill(cell, slot, equipment.get(slot), tileset);
      row.addView(cell);
    }
    goFullScreen(dialog.getWindow(), dialog.findViewById(R.id.equipment_page));
    dialog.show();
  }

  /** Like the game: no system bars, and the background goes on around the camera. */
  private static void goFullScreen(Window window, View page) {
    WindowCompat.setDecorFitsSystemWindows(window, false);
    window.getAttributes().layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
    ViewCompat.setOnApplyWindowInsetsListener(
        page,
        (v, insets) -> {
          Insets margins =
              insets.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
          v.setPadding(margins.left, margins.top, margins.right, margins.bottom);
          return insets;
        });
    WindowInsetsControllerCompat controller =
        WindowCompat.getInsetsController(window, window.getDecorView());
    controller.hide(WindowInsetsCompat.Type.systemBars());
    controller.setSystemBarsBehavior(
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
  }

  private static void fill(View cell, Equipment.Slot slot, Equipment.Item item, Tileset tileset) {
    TextView label = cell.findViewById(R.id.slot_label);
    TextView name = cell.findViewById(R.id.slot_name);
    label.setText(slot.label);
    if (item != null) {
      TileView tile = cell.findViewById(R.id.slot_tile);
      tile.show(tileset, item.tile, item.letter);
      name.setText(item.letter == ' ' ? item.name : item.letter + " - " + item.name);
      return;
    }
    cell.setAlpha(0.45f);
    name.setText(R.string.equipment_empty);
    // Only there for the punished
    if (slot == Equipment.Slot.CHAINED) cell.setVisibility(View.INVISIBLE);
  }
}
