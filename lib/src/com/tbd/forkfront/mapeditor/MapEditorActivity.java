package com.tbd.forkfront.mapeditor;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.InputFilter;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.preference.PreferenceManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.TryLevel;
import com.tbd.forkfront.settings.GameLanguage;
import com.tbd.forkfront.ui.ThemeUtils;
import com.tbd.forkfront.window.map.TileView;
import com.tbd.forkfront.window.map.Tileset;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Draws levels, and starts the game on them to try them. */
public class MapEditorActivity extends AppCompatActivity {
  private static final String MIME_TYPE = "application/json";

  /** Buttons of the tools, in the order of MapEditorView.Tool. */
  private static final int[] TOOL_BUTTONS = {
    R.id.map_tool_pencil, R.id.map_tool_room, R.id.map_tool_eraser, R.id.map_tool_hand
  };

  private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
  private final ActivityResultLauncher<String> mExportLauncher =
      registerForActivityResult(
          new ActivityResultContracts.CreateDocument(MIME_TYPE), this::exportTo);
  private final ActivityResultLauncher<String[]> mImportLauncher =
      registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importFrom);

  private Catalog mCatalog;
  private MapStore mStore;
  private MapStore.Draft mDraft;
  private Tileset mTileset;
  private BrushPicker mPicker;
  private MapEditorView mView;
  private MaterialToolbar mToolbar;
  private MaterialButtonToggleGroup mTools;
  private TileView mBrushTile;
  private TextView mBrushLabel;

  /** Whether this game has what the editor needs. */
  public static boolean isAvailable(Context context) {
    return Catalog.isAvailable(context);
  }

  @Override
  protected void attachBaseContext(Context newBase) {
    // Before super, which builds the theme into the context (see ForkFront)
    ThemeUtils.applyThemeMode(newBase);
    super.attachBaseContext(GameLanguage.wrap(newBase));
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.map_editor);

    mTileset = new Tileset(this);
    mTileset.updateTileset(PreferenceManager.getDefaultSharedPreferences(this), getResources());
    mCatalog = new Catalog(this);
    mPicker = new BrushPicker(mCatalog, mTileset, this::setBrush);

    mToolbar = findViewById(R.id.map_toolbar);
    mToolbar.setNavigationOnClickListener(v -> finish());
    mToolbar.setOnMenuItemClickListener(this::onMenuItem);

    mBrushTile = findViewById(R.id.map_current_tile);
    mBrushLabel = findViewById(R.id.map_current_label);
    findViewById(R.id.map_brush_button).setOnClickListener(v -> mPicker.show(this));

    mView = findViewById(R.id.map_view);
    mView.setup(mTileset, mCatalog, this::onMapChanged);
    mTools = findViewById(R.id.map_tools);
    mTools.addOnButtonCheckedListener(
        (group, id, checked) -> {
          if (checked) mView.setTool(getTool(id));
        });

    mStore = new MapStore(this);
    setBrush(mCatalog.getBrushes(0).get(0));
    showDraft(mStore.loadDraft());
    mView.requestFocus();
  }

  @Override
  protected void onPause() {
    mStore.saveDraft(mDraft);
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    mExecutor.shutdown();
    super.onDestroy();
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (!hasFocus) return;
    // Full screen like the game; dialogs bring the bars back
    WindowInsetsControllerCompat controller =
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
    controller.hide(WindowInsetsCompat.Type.systemBars());
    controller.setSystemBarsBehavior(
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    switch (keyCode) {
      case KeyEvent.KEYCODE_BUTTON_X:
        mPicker.show(this);
        return true;
      case KeyEvent.KEYCODE_BUTTON_Y:
        mView.undo();
        return true;
      case KeyEvent.KEYCODE_BUTTON_L1:
        changeTool(-1);
        return true;
      case KeyEvent.KEYCODE_BUTTON_R1:
        changeTool(1);
        return true;
      case KeyEvent.KEYCODE_BUTTON_START:
        mToolbar.showOverflowMenu();
        return true;
      default:
        return super.onKeyDown(keyCode, event);
    }
  }

  private static MapEditorView.Tool getTool(int buttonId) {
    for (int i = 0; i < TOOL_BUTTONS.length; i++) {
      if (TOOL_BUTTONS[i] == buttonId) return MapEditorView.Tool.values()[i];
    }
    return MapEditorView.Tool.PENCIL;
  }

  private void changeTool(int step) {
    int index = getTool(mTools.getCheckedButtonId()).ordinal();
    mTools.check(TOOL_BUTTONS[(index + step + TOOL_BUTTONS.length) % TOOL_BUTTONS.length]);
  }

  private void setBrush(Brush brush) {
    mView.setBrush(brush);
    mBrushTile.show(mTileset, brush.tile, brush.letter);
    mBrushLabel.setText(brush.label);
    mTools.check(R.id.map_tool_pencil);
  }

  private void onMapChanged() {
    mDraft.changed = true;
    updateToolbar();
  }

  private void showDraft(MapStore.Draft draft) {
    mDraft = draft;
    mView.setMap(draft.map);
    updateToolbar();
  }

  private void updateToolbar() {
    String name = mDraft.name == null ? getString(R.string.map_unnamed) : mDraft.name;
    mToolbar.setTitle(mDraft.changed ? name + " *" : name);
    MenuItem undo = mToolbar.getMenu().findItem(R.id.map_undo);
    undo.setEnabled(mView.canUndo());
    if (undo.getIcon() != null) undo.getIcon().mutate().setAlpha(mView.canUndo() ? 255 : 80);
    mToolbar.getMenu().findItem(R.id.map_lit).setChecked(mDraft.map.isLit());
    mToolbar.getMenu().findItem(R.id.map_delete).setVisible(mDraft.name != null);
  }

  private boolean onMenuItem(MenuItem item) {
    int id = item.getItemId();
    if (id == R.id.map_undo) {
      mView.undo();
    } else if (id == R.id.map_try) {
      tryMap();
    } else if (id == R.id.map_new) {
      ifChangesCanGo(() -> showDraft(new MapStore.Draft()));
    } else if (id == R.id.map_open) {
      open();
    } else if (id == R.id.map_save) {
      if (mDraft.name == null) askName();
      else save(mDraft.name);
    } else if (id == R.id.map_save_as) {
      askName();
    } else if (id == R.id.map_export) {
      String name = mDraft.name == null ? getString(R.string.map_unnamed) : mDraft.name;
      launch(() -> mExportLauncher.launch(name + MapStore.SUFFIX));
    } else if (id == R.id.map_import) {
      // Some file managers don't know the type of these files
      ifChangesCanGo(
          () ->
              launch(
                  () ->
                      mImportLauncher.launch(
                          new String[] {MIME_TYPE, "text/plain", "application/octet-stream"})));
    } else if (id == R.id.map_lit) {
      mDraft.map.setLit(!mDraft.map.isLit());
      onMapChanged();
    } else if (id == R.id.map_delete) {
      delete();
    } else {
      return false;
    }
    return true;
  }

  private void ifChangesCanGo(Runnable action) {
    if (!mDraft.changed) {
      action.run();
      return;
    }
    confirm(
        R.string.map_lose_changes,
        R.string.map_lose_changes_confirm,
        R.string.map_dont_save,
        action);
  }

  private void confirm(int title, int message, int button, Runnable action) {
    new MaterialAlertDialogBuilder(this)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(button, (d, which) -> action.run())
        .show();
  }

  private void open() {
    List<String> names = mStore.list();
    if (names.isEmpty()) {
      toast(R.string.map_none_saved);
      return;
    }
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.map_open)
        .setItems(
            names.toArray(new String[0]),
            (d, which) -> ifChangesCanGo(() -> load(names.get(which))))
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  private void load(String name) {
    try {
      MapStore.Draft draft = new MapStore.Draft();
      draft.map = mStore.load(name);
      draft.name = name;
      showDraft(draft);
    } catch (IOException e) {
      Log.print("Cannot open the map: " + e);
      toast(R.string.map_open_failed);
    }
  }

  private void launch(Runnable filePicker) {
    try {
      filePicker.run();
    } catch (ActivityNotFoundException e) {
      toast(R.string.saves_no_file_manager);
    }
  }

  private void exportTo(Uri uri) {
    if (uri == null) return;
    LevelMap map = mDraft.map;
    mExecutor.execute(
        () -> {
          int message = R.string.map_exported;
          // "wt": replace the whole content if the file exists
          try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new FileNotFoundException(uri.toString());
            MapStore.write(out, map);
          } catch (IOException | RuntimeException e) {
            Log.print("Cannot export the map: " + e);
            message = R.string.map_export_failed;
          }
          int result = message;
          runOnUiThread(() -> toast(result));
        });
  }

  private void importFrom(Uri uri) {
    if (uri == null) return;
    mExecutor.execute(
        () -> {
          try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new FileNotFoundException(uri.toString());
            LevelMap map = MapStore.read(in);
            if (!mCatalog.knows(map)) throw new IOException("unknown monster or object");
            String name = getFileName(uri);
            runOnUiThread(() -> keepImported(map, name));
          } catch (IOException | RuntimeException e) {
            Log.print("Cannot import the map: " + e);
            runOnUiThread(() -> toast(R.string.map_import_failed));
          }
        });
  }

  /** The map joins the others, under the name of its file. */
  private void keepImported(LevelMap map, String fileName) {
    if (isDestroyed()) return;
    MapStore.Draft draft = new MapStore.Draft();
    draft.map = map;
    showDraft(draft);
    save(mStore.findFreeName(fileName));
  }

  private String getFileName(Uri uri) {
    String name = null;
    String[] columns = {OpenableColumns.DISPLAY_NAME};
    try (Cursor cursor = getContentResolver().query(uri, columns, null, null, null)) {
      if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0);
    }
    if (name != null && name.endsWith(MapStore.SUFFIX)) {
      name = name.substring(0, name.length() - MapStore.SUFFIX.length());
    }
    return name == null || name.trim().isEmpty() ? getString(R.string.map_unnamed) : name;
  }

  private void askName() {
    View view = LayoutInflater.from(this).inflate(R.layout.map_name, null);
    EditText input = view.findViewById(R.id.map_name);
    input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(MapStore.MAX_NAME_LENGTH)});
    input.setText(mDraft.name);
    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.map_name)
        .setView(view)
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(
            R.string.map_save,
            (d, which) -> {
              String name = input.getText().toString().trim();
              if (name.isEmpty()) return;
              if (mStore.exists(name) && !name.equals(mDraft.name)) {
                confirm(
                    R.string.map_replace,
                    R.string.map_replace_confirm,
                    R.string.import_replace,
                    () -> save(name));
              } else {
                save(name);
              }
            })
        .show();
    input.requestFocus();
  }

  private void save(String name) {
    try {
      mStore.save(name, mDraft.map);
      mDraft.name = name;
      mDraft.changed = false;
      updateToolbar();
      toast(R.string.map_saved);
    } catch (IOException e) {
      Log.print("Cannot save the map: " + e);
      toast(R.string.map_save_failed);
    }
  }

  private void delete() {
    confirm(
        R.string.map_delete,
        R.string.map_delete_confirm,
        R.string.map_delete,
        () -> {
          try {
            mStore.delete(mDraft.name);
            showDraft(new MapStore.Draft());
          } catch (IOException e) {
            Log.print("Cannot delete the map: " + e);
            toast(R.string.map_save_failed);
          }
        });
  }

  private void tryMap() {
    String script = LevelScript.write(mDraft.map);
    if (script == null) {
      toast(R.string.map_no_floor);
      return;
    }
    confirm(
        R.string.map_try,
        R.string.map_try_confirm,
        R.string.map_try,
        () -> {
          mStore.saveDraft(mDraft); // The process ends without onPause()
          try {
            TryLevel.start(this, script);
          } catch (IOException e) {
            Log.print("Cannot try the map: " + e);
            toast(R.string.map_try_failed);
          }
        });
  }

  private void toast(int message) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
  }
}
