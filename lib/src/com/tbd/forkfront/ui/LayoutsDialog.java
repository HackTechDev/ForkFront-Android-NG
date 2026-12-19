package com.tbd.forkfront.ui;

import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.R;
import com.tbd.forkfront.settings.WidgetLayout;
import java.util.List;

/** Layouts of the buttons kept under a name ("Exploration", "Combat"), for this orientation. */
public final class LayoutsDialog {
  private LayoutsDialog() {}

  public static void show(AppCompatActivity activity, WidgetLayout layout) {
    List<String> names = layout.getSavedLayoutNames();
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.layouts_title)
            .setPositiveButton(R.string.layouts_save, (d, w) -> askName(activity, layout))
            .setNegativeButton(R.string.close, null);
    if (names.isEmpty()) {
      builder.setMessage(R.string.layouts_none);
    } else {
      builder.setItems(
          names.toArray(new String[0]),
          (d, which) -> {
            layout.applyNamedLayout(names.get(which));
            Toast.makeText(
                    activity,
                    activity.getString(R.string.layouts_applied, names.get(which)),
                    Toast.LENGTH_SHORT)
                .show();
          });
      builder.setNeutralButton(R.string.layouts_delete, (d, w) -> askDelete(activity, layout));
    }
    builder.show();
  }

  private static void askName(AppCompatActivity activity, WidgetLayout layout) {
    EditText input = new EditText(activity);
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    input.setSingleLine(true);
    FrameLayout frame = new FrameLayout(activity);
    int pad = (int) (24 * activity.getResources().getDisplayMetrics().density);
    frame.setPadding(pad, pad / 2, pad, 0);
    frame.addView(input);
    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.layouts_name)
        .setView(frame)
        .setPositiveButton(
            R.string.layouts_save_short,
            (d, w) -> {
              String name = input.getText().toString().trim();
              if (name.isEmpty()) return;
              layout.saveNamedLayout(name);
              Toast.makeText(
                      activity,
                      activity.getString(R.string.layouts_saved, name),
                      Toast.LENGTH_SHORT)
                  .show();
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private static void askDelete(AppCompatActivity activity, WidgetLayout layout) {
    List<String> names = layout.getSavedLayoutNames();
    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.layouts_delete)
        .setItems(
            names.toArray(new String[0]), (d, which) -> layout.deleteNamedLayout(names.get(which)))
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }
}
