package com.tbd.forkfront.equipment;

import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.window.map.TileView;
import com.tbd.forkfront.window.map.Tileset;
import java.util.List;

/**
 * Full-screen page with what the hero wears and wields, laid out like a body. Touching a slot
 * changes what is there.
 */
public class EquipmentPage {
  private static final int COLUMNS = 3;

  /** Instead of an inventory letter: nothing. */
  private static final char NOTHING = '-';

  private final AppCompatActivity mActivity;
  private final NH_State mState;
  private final Equipment mEquipment;
  private final Dialog mDialog;

  private EquipmentPage(AppCompatActivity activity, NH_State state, Equipment equipment) {
    mActivity = activity;
    mState = state;
    mEquipment = equipment;
    mDialog = new Dialog(activity, R.style.Theme_ForkFront);
  }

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
                new EquipmentPage(activity, state, new Equipment(slots)).show();
              }
            });
  }

  private void show() {
    mDialog.setContentView(R.layout.equipment);
    MaterialToolbar toolbar = mDialog.findViewById(R.id.equipment_toolbar);
    toolbar.setNavigationOnClickListener(v -> mDialog.dismiss());

    LinearLayout rows = mDialog.findViewById(R.id.equipment_rows);
    LayoutInflater inflater = mDialog.getLayoutInflater();
    LinearLayout row = null;
    for (Equipment.Slot slot : Equipment.Slot.values()) {
      if (slot.ordinal() % COLUMNS == 0) {
        row = new LinearLayout(mDialog.getContext());
        rows.addView(row);
      }
      View cell = inflater.inflate(R.layout.equipment_slot, row, false);
      fill(cell, slot);
      row.addView(cell);
    }
    goFullScreen(mDialog.getWindow(), mDialog.findViewById(R.id.equipment_page));
    mDialog.show();
  }

  private void fill(View cell, Equipment.Slot slot) {
    Equipment.Item item = mEquipment.get(slot);
    TextView label = cell.findViewById(R.id.slot_label);
    TextView name = cell.findViewById(R.id.slot_name);
    label.setText(slot.label);
    if (item != null) {
      TileView tile = cell.findViewById(R.id.slot_tile);
      tile.show(mState.getTileset(), item.tile, item.letter);
      name.setText(item.getLabel());
    } else {
      cell.setAlpha(0.45f);
      name.setText(R.string.equipment_empty);
    }
    if (slot != Equipment.Slot.CHAINED) {
      cell.setOnClickListener(v -> showActions(slot));
    } else if (item == null) {
      // Only there for the punished
      cell.setVisibility(View.INVISIBLE);
    }
  }

  private void showActions(Equipment.Slot slot) {
    Equipment.Item item = mEquipment.get(slot);
    List<Equipment.Item> choices = mEquipment.getChoices(slot);
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(mActivity)
            .setTitle(slot.label)
            .setNegativeButton(R.string.cancel, null);

    if (slot == Equipment.Slot.SECOND_WEAPON) {
      if (item != null) builder.setMessage(item.getLabel());
      builder.setPositiveButton(R.string.equipment_swap, (d, w) -> equip(slot, NOTHING));
    } else {
      if (!choices.isEmpty()) {
        ListAdapter adapter = new ChoiceAdapter(mActivity, choices, mState.getTileset());
        builder.setAdapter(adapter, (d, which) -> equip(slot, choices.get(which).letter));
      } else if (item != null) {
        builder.setMessage(item.getLabel());
      } else {
        builder.setMessage(R.string.equipment_no_choice);
      }
      if (item != null) {
        builder.setPositiveButton(getEmptyLabel(slot), (d, w) -> equip(slot, NOTHING));
      }
    }
    builder.show();
  }

  @StringRes
  private static int getEmptyLabel(Equipment.Slot slot) {
    switch (slot) {
      case WEAPON:
        return R.string.equipment_hold_nothing;
      case QUIVER:
        return R.string.equipment_ready_nothing;
      default:
        return R.string.equipment_take_off;
    }
  }

  /** Runs the command and shows the game, which tells what happens. */
  private void equip(Equipment.Slot slot, char letter) {
    mState
        .getCommands()
        .equip(
            slot.ordinal(),
            letter,
            () ->
                Toast.makeText(
                        mActivity.getApplicationContext(),
                        R.string.equipment_busy,
                        Toast.LENGTH_SHORT)
                    .show());
    mDialog.dismiss();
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

  private static class ChoiceAdapter extends ArrayAdapter<Equipment.Item> {
    private final Tileset mTileset;

    ChoiceAdapter(Context context, List<Equipment.Item> items, Tileset tileset) {
      super(context, R.layout.equipment_choice, R.id.choice_name, items);
      mTileset = tileset;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
      View view = super.getView(position, convertView, parent);
      Equipment.Item item = getItem(position);
      TileView tile = view.findViewById(R.id.choice_tile);
      TextView name = view.findViewById(R.id.choice_name);
      tile.show(mTileset, item.tile, item.letter);
      name.setText(item.getLabel());
      return view;
    }
  }
}
