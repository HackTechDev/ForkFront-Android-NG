package com.tbd.forkfront.ui;

import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.format.DateUtils;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.NamedCopies;
import com.tbd.forkfront.engine.SaveTransfer;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executors;

/** The named copies of the games: make one, go back to one, delete one. */
public final class NamedCopiesDialog {
  private static final Handler sMain = new Handler(Looper.getMainLooper());

  private NamedCopiesDialog() {}

  public static void show(AppCompatActivity activity, NH_State state) {
    run(
        () -> {
          List<NamedCopies.Copy> copies = NamedCopies.list(activity);
          sMain.post(() -> open(activity, state, copies));
        });
  }

  private static void run(Runnable task) {
    Executors.newSingleThreadExecutor().execute(task);
  }

  private static void open(
      AppCompatActivity activity, NH_State state, List<NamedCopies.Copy> copies) {
    if (activity.isFinishing()) return;
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.named_copies_title)
            .setPositiveButton(R.string.named_copies_make, (d, w) -> askName(activity, state))
            .setNegativeButton(R.string.close, null);
    if (copies.isEmpty()) {
      builder.setMessage(R.string.named_copies_none);
    } else {
      String[] items = new String[copies.size()];
      long now = System.currentTimeMillis();
      for (int i = 0; i < items.length; i++) {
        NamedCopies.Copy copy = copies.get(i);
        items[i] =
            copy.name
                + "  \u00b7  "
                + (now - copy.date < DateUtils.MINUTE_IN_MILLIS
                    ? activity.getString(R.string.named_copies_just_now)
                    : DateUtils.getRelativeTimeSpanString(
                        copy.date, now, DateUtils.MINUTE_IN_MILLIS));
      }
      builder.setItems(items, (d, which) -> askRestore(activity, copies.get(which)));
      builder.setNeutralButton(
          R.string.named_copies_delete, (d, w) -> askDelete(activity, state, copies));
    }
    builder.show();
  }

  private static void askName(AppCompatActivity activity, NH_State state) {
    EditText input = new EditText(activity);
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    input.setSingleLine(true);
    input.setHint(R.string.named_copies_hint);
    FrameLayout frame = new FrameLayout(activity);
    int pad = (int) (24 * activity.getResources().getDisplayMetrics().density);
    frame.setPadding(pad, pad / 2, pad, 0);
    frame.addView(input);
    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.named_copies_name)
        .setView(frame)
        .setPositiveButton(
            R.string.named_copies_save,
            (d, w) -> {
              String name = input.getText().toString().trim();
              if (name.isEmpty()) return;
              run(
                  () -> {
                    boolean done;
                    try {
                      NamedCopies.make(activity.getApplicationContext(), state.getIO(), name);
                      done = true;
                    } catch (IOException e) {
                      Log.print("Named copy failed: " + e);
                      done = false;
                    }
                    boolean ok = done;
                    sMain.post(
                        () ->
                            Toast.makeText(
                                    activity,
                                    ok
                                        ? activity.getString(R.string.named_copies_saved, name)
                                        : activity.getString(R.string.named_copies_failed),
                                    Toast.LENGTH_SHORT)
                                .show());
                  });
            })
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  private static void askRestore(AppCompatActivity activity, NamedCopies.Copy copy) {
    run(
        () -> {
          try {
            NamedCopies.check(activity.getApplicationContext(), copy);
            sMain.post(() -> confirmRestore(activity, copy));
          } catch (IOException | RuntimeException e) {
            Log.print("Named copy refused: " + e);
            sMain.post(
                () ->
                    Toast.makeText(activity, R.string.import_bad_file, Toast.LENGTH_SHORT).show());
          }
        });
  }

  private static void confirmRestore(AppCompatActivity activity, NamedCopies.Copy copy) {
    if (activity.isFinishing()) return;
    android.content.Context app = activity.getApplicationContext();
    new MaterialAlertDialogBuilder(activity)
        .setTitle(copy.name)
        .setMessage(R.string.named_copies_restore_confirm)
        .setNegativeButton(R.string.cancel, (d, w) -> SaveTransfer.cancelImport(app))
        .setOnCancelListener(d -> SaveTransfer.cancelImport(app))
        .setPositiveButton(
            R.string.named_copies_restore,
            (d, w) -> {
              try {
                SaveTransfer.confirmImport(app);
                Util.restartApp(activity);
              } catch (IOException e) {
                Log.print("Named copy failed: " + e);
                Toast.makeText(activity, R.string.import_bad_file, Toast.LENGTH_SHORT).show();
              }
            })
        .show();
  }

  private static void askDelete(
      AppCompatActivity activity, NH_State state, List<NamedCopies.Copy> copies) {
    String[] names = new String[copies.size()];
    for (int i = 0; i < names.length; i++) names[i] = copies.get(i).name;
    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.named_copies_delete)
        .setItems(names, (d, which) -> run(() -> NamedCopies.delete(copies.get(which))))
        .setNegativeButton(R.string.cancel, null)
        .show();
  }
}
