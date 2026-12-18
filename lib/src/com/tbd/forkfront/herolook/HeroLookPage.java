package com.tbd.forkfront.herolook;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.FullScreenPage;
import com.tbd.forkfront.window.map.NHW_Map;
import com.tbd.forkfront.window.map.Tileset;
import java.util.List;
import java.util.Locale;

/**
 * Changes the colors of the hero's tile, in the active tileset: some colors replaced by others,
 * then hue, saturation and brightness. The tile is the one drawn where the hero stands.
 */
public class HeroLookPage {
  private static final int MAX_COLORS = 8;

  /** Choices for a new color: the neon of the theme, then plainer colors. */
  private static final int[] PALETTE = {
    0x00e5ff, 0xff2bd6, 0x8b5cf6, 0x39ff14, 0xffe600, 0xff8a00, 0xff1744, 0x2979ff,
    0x1de9b6, 0xff80ab, 0xffc400, 0x1a237e, 0xeeeeee, 0x9e9e9e, 0x303030, 0x8d6e63
  };

  private final AppCompatActivity mActivity;
  private final NH_State mState;
  private final Tileset mTileset;
  private final int mTile;
  private final int[] mPixels;
  private final List<Integer> mColors;
  private final Dialog mDialog;
  private TileRecolor mRecolor;
  private ImageView mAfter;
  private LinearLayout mColorRow;
  private Slider mHue, mSaturation, mBrightness;

  private HeroLookPage(AppCompatActivity activity, NH_State state, int tile, Bitmap original) {
    mActivity = activity;
    mState = state;
    mTileset = state.getTileset();
    mTile = tile;
    mPixels = new int[original.getWidth() * original.getHeight()];
    original.getPixels(
        mPixels, 0, original.getWidth(), 0, 0, original.getWidth(), original.getHeight());
    mColors = TileRecolor.colorsOf(mPixels, MAX_COLORS);
    mRecolor = mTileset.getLook(tile);
    mDialog = new Dialog(activity, R.style.Theme_ForkFront);
  }

  public static void open(AppCompatActivity activity, NH_State state) {
    Tileset tileset = state.getTileset();
    if (!tileset.hasTiles()) {
      Toast.makeText(activity, R.string.hero_look_no_tiles, Toast.LENGTH_LONG).show();
      return;
    }
    NHW_Map map = state.getMapWindow();
    Point pos = map != null ? map.getPlayerPos() : null;
    int tile = pos != null ? map.getTileGlyph(pos.x, pos.y) : -1;
    Bitmap original = tileset.getOriginalTile(tile);
    if (original == null) {
      Toast.makeText(activity, R.string.hero_look_no_hero, Toast.LENGTH_LONG).show();
      return;
    }
    new HeroLookPage(activity, state, tile, original).show(original);
  }

  private void show(Bitmap original) {
    mDialog.setContentView(R.layout.hero_look);
    MaterialToolbar toolbar = mDialog.findViewById(R.id.hero_look_toolbar);
    toolbar.setNavigationOnClickListener(v -> mDialog.dismiss());

    ImageView before = mDialog.findViewById(R.id.hero_look_before);
    before.setImageDrawable(pixelated(original));
    mAfter = mDialog.findViewById(R.id.hero_look_after);
    mColorRow = mDialog.findViewById(R.id.hero_look_colors);
    mHue = mDialog.findViewById(R.id.hero_look_hue);
    mSaturation = mDialog.findViewById(R.id.hero_look_saturation);
    mBrightness = mDialog.findViewById(R.id.hero_look_brightness);
    mHue.setLabelFormatter(v -> String.format(Locale.ROOT, "%+d°", (int) v));
    mSaturation.setLabelFormatter(v -> (int) v + " %");
    mBrightness.setLabelFormatter(v -> String.format(Locale.ROOT, "%+d %%", (int) v));

    Slider.OnChangeListener changed =
        (slider, value, fromUser) -> {
          if (!fromUser) return;
          mRecolor.hue = mHue.getValue();
          mRecolor.saturation = mSaturation.getValue() / 100f;
          mRecolor.brightness = mBrightness.getValue() / 100f;
          updatePreview();
        };
    mHue.addOnChangeListener(changed);
    mSaturation.addOnChangeListener(changed);
    mBrightness.addOnChangeListener(changed);

    mDialog
        .findViewById(R.id.hero_look_reset)
        .setOnClickListener(
            v -> {
              mRecolor = new TileRecolor();
              updateAll();
            });
    mDialog.findViewById(R.id.hero_look_save).setOnClickListener(v -> save());

    updateAll();
    FullScreenPage.apply(mDialog.getWindow(), mDialog.findViewById(R.id.hero_look_page));
    mDialog.show();
  }

  private void updateAll() {
    mHue.setValue(snap(mRecolor.hue, -180, 180));
    mSaturation.setValue(snap(mRecolor.saturation * 100f, 0, 200));
    mBrightness.setValue(snap(mRecolor.brightness * 100f, -100, 100));
    updateColors();
    updatePreview();
  }

  /** A value the slider accepts: within its range, on one of its steps. */
  private static float snap(float value, float from, float to) {
    return Math.max(from, Math.min(to, Math.round(value / 5f) * 5f));
  }

  private void updatePreview() {
    Bitmap tile = mTileset.render(mTile, mRecolor);
    if (tile != null) mAfter.setImageDrawable(pixelated(tile));
  }

  private void updateColors() {
    mColorRow.removeAllViews();
    int size = dp(40);
    for (int color : mColors) {
      Integer replaced = mRecolor.replacements.get(color);
      View swatch = swatch(replaced != null ? replaced : color, replaced != null);
      LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
      params.setMarginEnd(dp(10));
      swatch.setContentDescription(
          mActivity.getString(
              R.string.hero_look_color, String.format(Locale.ROOT, "#%06X", color)));
      swatch.setOnClickListener(v -> chooseColor(color));
      mColorRow.addView(swatch, params);
    }
  }

  /** A round color; a thicker ring when it replaces the tile's own. */
  private View swatch(int rgb, boolean changed) {
    View view = new View(mActivity);
    GradientDrawable circle = new GradientDrawable();
    circle.setShape(GradientDrawable.OVAL);
    circle.setColor(0xff000000 | rgb);
    int ring =
        MaterialColors.getColor(
            mColorRow,
            changed
                ? androidx.appcompat.R.attr.colorPrimary
                : com.google.android.material.R.attr.colorOutline);
    circle.setStroke(dp(changed ? 3 : 1), ring);
    view.setBackground(circle);
    view.setFocusable(true);
    view.setClickable(true);
    return view;
  }

  private void chooseColor(int original) {
    GridLayout grid = new GridLayout(mActivity);
    grid.setColumnCount(4);
    grid.setPadding(dp(20), dp(12), dp(20), 0);
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(mActivity)
            .setTitle(R.string.hero_look_new_color)
            .setView(grid)
            .setNegativeButton(R.string.cancel, null);
    if (mRecolor.replacements.containsKey(original)) {
      builder.setNeutralButton(
          R.string.hero_look_original,
          (d, w) -> {
            mRecolor.replacements.remove(original);
            updateColors();
            updatePreview();
          });
    }
    AlertDialog dialog = builder.create();
    int size = dp(48);
    for (int rgb : PALETTE) {
      View swatch = swatch(rgb, false);
      GridLayout.LayoutParams params = new GridLayout.LayoutParams();
      params.width = size;
      params.height = size;
      params.setMargins(dp(6), dp(6), dp(6), dp(6));
      swatch.setContentDescription(String.format(Locale.ROOT, "#%06X", rgb));
      swatch.setOnClickListener(
          v -> {
            mRecolor.replacements.put(original, rgb);
            updateColors();
            updatePreview();
            dialog.dismiss();
          });
      grid.addView(swatch, params);
    }
    dialog.show();
  }

  private void save() {
    if (!mTileset.setLook(mTile, mRecolor)) {
      Toast.makeText(mActivity, R.string.hero_look_failed, Toast.LENGTH_LONG).show();
      return;
    }
    NHW_Map map = mState.getMapWindow();
    if (map != null) map.redraw();
    mDialog.dismiss();
  }

  /** Big pixels instead of a blur. */
  private BitmapDrawable pixelated(Bitmap bitmap) {
    BitmapDrawable drawable = new BitmapDrawable(mActivity.getResources(), bitmap);
    drawable.setFilterBitmap(false);
    drawable.setAntiAlias(false);
    return drawable;
  }

  private int dp(int value) {
    return Math.round(value * mActivity.getResources().getDisplayMetrics().density);
  }
}
