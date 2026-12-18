package com.tbd.forkfront.settings;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.SaveTransfer;
import com.tbd.forkfront.ui.Util;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The "Saved games" lines of the settings: export, import, and undo of the last import. */
class SaveTransferPreferences {
  private static final String MIME_TYPE = "application/zip";

  private interface Task {
    SaveTransfer.Info run() throws IOException;
  }

  private final PreferenceFragmentCompat mFragment;
  private final ActivityResultLauncher<String> mExportLauncher;
  private final ActivityResultLauncher<String[]> mImportLauncher;
  private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
  private final Handler mMainHandler = new Handler(Looper.getMainLooper());

  /** Call it from the fragment's onCreate(). */
  SaveTransferPreferences(PreferenceFragmentCompat fragment) {
    mFragment = fragment;
    mExportLauncher =
        fragment.registerForActivityResult(
            new ActivityResultContracts.CreateDocument(MIME_TYPE), this::exportTo);
    mImportLauncher =
        fragment.registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::importFrom);
  }

  void setup() {
    Context context = mFragment.requireContext().getApplicationContext();
    setOnClick(
        "export_saves",
        () -> {
          String app =
              context.getApplicationInfo().loadLabel(context.getPackageManager()).toString();
          String date = new SimpleDateFormat("yyyy-MM-dd-HH'h'mm", Locale.ROOT).format(new Date());
          mExportLauncher.launch(app + "-" + date + ".zip");
        });
    // Some file managers don't know the type of zip files
    setOnClick(
        "import_saves",
        () -> mImportLauncher.launch(new String[] {MIME_TYPE, "application/octet-stream"}));
    setOnClick(
        "undo_import",
        () -> check(() -> SaveTransfer.checkBackup(context), R.string.undo_import_confirm));
    Preference undo = mFragment.findPreference("undo_import");
    if (undo != null) undo.setVisible(SaveTransfer.hasBackup(context));
    setOnClick("restore_rescue", this::chooseRescueCopy);
    Preference rescue = mFragment.findPreference("restore_rescue");
    if (rescue != null) rescue.setVisible(SaveTransfer.hasRescueCopy(context));
  }

  /** Lists the rescue copies by date, then checks the chosen one like an import. */
  private void chooseRescueCopy() {
    Context context = mFragment.requireContext().getApplicationContext();
    mExecutor.execute(
        () -> {
          SaveTransfer.Info[] infos = SaveTransfer.listRescueCopies(context);
          mMainHandler.post(() -> showRescueCopies(infos));
        });
  }

  private void showRescueCopies(SaveTransfer.Info[] infos) {
    if (!mFragment.isAdded()) return;
    Activity activity = mFragment.requireActivity();
    Context app = activity.getApplicationContext();
    Locale locale = activity.getResources().getConfiguration().getLocales().get(0);
    DateFormat format = DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT, locale);
    java.util.List<String> labels = new java.util.ArrayList<>();
    java.util.List<Integer> numbers = new java.util.ArrayList<>();
    for (int i = 0; i < infos.length; i++) {
      if (infos[i] == null) continue;
      String characters =
          infos[i].characters.isEmpty()
              ? activity.getString(R.string.import_no_character)
              : TextUtils.join(", ", infos[i].characters);
      labels.add(format.format(infos[i].date) + "\n" + characters);
      numbers.add(i + 1);
    }
    if (labels.isEmpty()) {
      show(app, R.string.import_bad_file);
      return;
    }
    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.pref_restore_rescue)
        .setItems(
            labels.toArray(new String[0]),
            (d, which) -> {
              int n = numbers.get(which);
              check(() -> SaveTransfer.checkRescueCopy(app, n), R.string.rescue_confirm);
            })
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  void destroy() {
    mExecutor.shutdown();
  }

  private void setOnClick(String key, Runnable action) {
    Preference pref = mFragment.findPreference(key);
    if (pref == null) return;
    pref.setOnPreferenceClickListener(
        p -> {
          try {
            action.run();
          } catch (ActivityNotFoundException e) {
            show(p.getContext(), R.string.saves_no_file_manager);
          }
          return true;
        });
  }

  private void exportTo(Uri uri) {
    if (uri == null) return;
    Context context = mFragment.requireContext().getApplicationContext();
    mExecutor.execute(
        () -> {
          int message = R.string.export_done;
          // "wt": replace the whole content if the file exists
          try (OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new FileNotFoundException(uri.toString());
            SaveTransfer.exportTo(context, out);
          } catch (IOException | RuntimeException e) {
            Log.print("Export failed: " + e);
            message = R.string.export_failed;
          }
          int result = message;
          mMainHandler.post(() -> show(context, result));
        });
  }

  private void importFrom(Uri uri) {
    if (uri == null) return;
    Context context = mFragment.requireContext().getApplicationContext();
    check(
        () -> {
          try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new FileNotFoundException(uri.toString());
            return SaveTransfer.checkImport(context, in);
          }
        },
        R.string.import_confirm);
  }

  private void check(Task task, int confirmMessage) {
    Context context = mFragment.requireContext().getApplicationContext();
    mExecutor.execute(
        () -> {
          try {
            SaveTransfer.Info info = task.run();
            mMainHandler.post(() -> confirm(info, confirmMessage));
          } catch (IOException | RuntimeException e) {
            Log.print("Import refused: " + e);
            mMainHandler.post(() -> show(context, R.string.import_bad_file));
          }
        });
  }

  private void confirm(SaveTransfer.Info info, int message) {
    if (!mFragment.isAdded()) return;
    Activity activity = mFragment.requireActivity();
    Context app = activity.getApplicationContext();
    String characters =
        info.characters.isEmpty()
            ? activity.getString(R.string.import_no_character)
            : TextUtils.join(", ", info.characters);
    Locale locale = activity.getResources().getConfiguration().getLocales().get(0);
    String date =
        DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT, locale).format(info.date);
    new MaterialAlertDialogBuilder(activity)
        .setTitle(R.string.import_title)
        .setMessage(activity.getString(message, date, characters))
        .setNegativeButton(R.string.cancel, (d, which) -> SaveTransfer.cancelImport(app))
        .setOnCancelListener(d -> SaveTransfer.cancelImport(app))
        .setPositiveButton(
            R.string.import_replace,
            (d, which) -> {
              try {
                SaveTransfer.confirmImport(app);
                Util.restartApp(activity);
              } catch (IOException e) {
                Log.print("Import failed: " + e);
                show(app, R.string.import_bad_file);
              }
            })
        .show();
  }

  private void show(Context context, int message) {
    // Not the application context's text: the interface may use another language
    Context text = mFragment.isAdded() ? mFragment.requireContext() : GameLanguage.wrap(context);
    Toast.makeText(context, text.getString(message), Toast.LENGTH_LONG).show();
  }
}
