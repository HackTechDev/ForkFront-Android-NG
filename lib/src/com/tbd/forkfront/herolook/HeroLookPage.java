package com.tbd.forkfront.herolook;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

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

  /** Ready-made palettes: their name, then the colors given in turn to the tile's colors. */
  private static final int[] PRESET_NAMES = {
    R.string.hero_look_preset_neon,
    R.string.hero_look_preset_chrome,
    R.string.hero_look_preset_stealth,
    R.string.hero_look_preset_toxic
  };

  private static final int[][] PRESETS = {
    {0xff2bd6, 0x00e5ff, 0x8b5cf6, 0x39ff14},
    {0xb0bec5, 0x78909c, 0xeceff1, 0x546e7a},
    {0x37474f, 0x263238, 0x455a64, 0x2e3b2f},
    {0x76ff03, 0xc6ff00, 0x00e676, 0xffea00}
  };

  private static final int[] ACCESSORY_NAMES = {
    R.string.hero_look_visor,
    R.string.hero_look_implant,
    R.string.hero_look_crest,
    R.string.hero_look_cape,
    R.string.hero_look_halo
  };

  private final AppCompatActivity mActivity;
  private final NH_State mState;
  private final Tileset mTileset;
  private final int mTile;
  private final int[] mPixels;
  private final int mWidth, mHeight;
  private final List<Integer> mColors;
  private final Dialog mDialog;
  // Earlier looks, for Undo, and the looks Undo left, for Redo
  private final Deque<TileRecolor> mUndo = new ArrayDeque<>();
  private final Deque<TileRecolor> mRedo = new ArrayDeque<>();
  private MaterialToolbar mToolbar;
  private TileRecolor mRecolor;
  private LinearLayout mAccessoryRow;
  private LinearLayout mGallery;
  // The tile the gallery shows its looks on: this one, or the one of the other sex
  private int mGalleryTile;
  private LookGallery.Style mStartStyle;
  private LinearLayout mBlinkRow;
  // The picture shown, for a blinking look
  private int mFrame;
  private final Runnable mBlinkTick =
      new Runnable() {
        @Override
        public void run() {
          if (!mDialog.isShowing()) return;
          mFrame = mRecolor.blinks() ? 1 - mFrame : 0;
          updatePreview();
          mAfter.postDelayed(this, Tileset.BLINK_MS);
        }
      };
  private com.google.android.material.button.MaterialButtonToggleGroup mTools;
  private View mBrush;
  private int mBrushColor = PALETTE[0];
  private ImageView mAfter;
  private ImageView mOnFloor;
  private com.google.android.material.materialswitch.MaterialSwitch mOnlyPlayer;
  private com.google.android.material.materialswitch.MaterialSwitch mFollowsHero;
  private Bitmap mFloor;
  private LinearLayout mColorRow;
  private Slider mHue, mSaturation, mBrightness;

  private HeroLookPage(AppCompatActivity activity, NH_State state, int tile, Bitmap original) {
    mActivity = activity;
    mState = state;
    mTileset = state.getTileset();
    mTile = tile;
    mWidth = original.getWidth();
    mHeight = original.getHeight();
    mPixels = new int[mWidth * mHeight];
    original.getPixels(
        mPixels, 0, original.getWidth(), 0, 0, original.getWidth(), original.getHeight());
    mColors = new ArrayList<>(TileRecolor.colorsOf(mPixels, MAX_COLORS));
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
    open(activity, state, tile);
  }

  private static void open(AppCompatActivity activity, NH_State state, int tile) {
    open(activity, state, tile, null);
  }

  /** Opens the page on a tile, with a look of the gallery already put on if style is not null. */
  private static void open(
      AppCompatActivity activity, NH_State state, int tile, LookGallery.Style style) {
    Tileset tileset = state.getTileset();
    NHW_Map map = state.getMapWindow();
    Point pos = map != null ? map.getPlayerPos() : null;
    Bitmap original = tileset.getOriginalTile(tile);
    if (original == null || pos == null) {
      Toast.makeText(activity, R.string.hero_look_no_hero, Toast.LENGTH_LONG).show();
      return;
    }
    HeroLookPage page = new HeroLookPage(activity, state, tile, original);
    page.mStartStyle = style;
    page.mFloor = tileset.getOriginalTile(floorAround(map, pos, map.getTileGlyph(pos.x, pos.y)));
    page.show(original);
  }

  private static final int MONSTER_TILES = Tileset.MONSTER_TILES;

  /** The tiles that can be changed: the hero, of either sex, then the monsters on the map. */
  private void chooseTile() {
    NHW_Map map = mState.getMapWindow();
    if (map == null) return;
    Point pos = map.getPlayerPos();
    int hero = map.getTileGlyph(pos.x, pos.y);
    java.util.LinkedHashMap<Integer, String> tiles = new java.util.LinkedHashMap<>();
    tiles.put(hero, mActivity.getString(R.string.hero_look_tile_hero));
    if (hero >= 0 && hero < MONSTER_TILES) {
      tiles.put(hero ^ 1, mActivity.getString(R.string.hero_look_tile_other_sex));
    }
    for (int pass = 0; pass < 2; pass++) {
      for (int y = 0; y < NHW_Map.TileRows; y++) {
        for (int x = 0; x < NHW_Map.TileCols; x++) {
          int tile = map.getTileGlyph(x, y);
          boolean pet = (map.getTileOverlay(x, y) & mTileset.OVERLAY_PET) != 0;
          if (tile < 0 || tile >= MONSTER_TILES || tiles.containsKey(tile)) continue;
          // The pets first
          if (pass == 0 && pet) tiles.put(tile, mActivity.getString(R.string.hero_look_tile_pet));
          else if (pass == 1) tiles.put(tile, "");
        }
      }
    }

    GridLayout grid = new GridLayout(mActivity);
    grid.setColumnCount(4);
    grid.setPadding(dp(16), dp(12), dp(16), 0);
    android.widget.ScrollView scroll = new android.widget.ScrollView(mActivity);
    scroll.addView(grid);
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(mActivity)
            .setTitle(R.string.hero_look_choose_tile)
            .setView(scroll)
            .setNegativeButton(R.string.cancel, null)
            .create();
    for (java.util.Map.Entry<Integer, String> e : tiles.entrySet()) {
      Bitmap bitmap = mTileset.render(e.getKey(), mTileset.getLook(e.getKey()));
      if (bitmap == null) continue;
      LinearLayout cell = new LinearLayout(mActivity);
      cell.setOrientation(LinearLayout.VERTICAL);
      cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
      cell.setPadding(dp(4), dp(4), dp(4), dp(4));
      ImageView image = new ImageView(mActivity);
      image.setImageDrawable(pixelated(bitmap));
      cell.addView(image, new LinearLayout.LayoutParams(dp(56), dp(56)));
      android.widget.TextView label = new android.widget.TextView(mActivity);
      label.setText(e.getValue());
      label.setTextSize(11);
      label.setGravity(android.view.Gravity.CENTER);
      cell.addView(
          label, new LinearLayout.LayoutParams(dp(72), LinearLayout.LayoutParams.WRAP_CONTENT));
      cell.setContentDescription(e.getValue().isEmpty() ? "#" + e.getKey() : e.getValue());
      cell.setClickable(true);
      cell.setFocusable(true);
      cell.setBackgroundResource(android.R.drawable.list_selector_background);
      int tile = e.getKey();
      cell.setOnClickListener(
          v -> {
            dialog.dismiss();
            if (tile == mTile) return;
            mDialog.dismiss();
            open(mActivity, mState, tile);
          });
      grid.addView(cell);
    }
    dialog.show();
  }

  /** The tile seen most often around the hero: most likely the floor. */
  private static int floorAround(NHW_Map map, Point pos, int hero) {
    java.util.Map<Integer, Integer> counts = new java.util.HashMap<>();
    int best = -1;
    for (int dy = -1; dy <= 1; dy++) {
      for (int dx = -1; dx <= 1; dx++) {
        int tile = map.getTileGlyph(pos.x + dx, pos.y + dy);
        if (tile < 0 || tile == hero) continue;
        int n = counts.merge(tile, 1, Integer::sum);
        if (best < 0 || n > counts.get(best)) best = tile;
      }
    }
    return best;
  }

  private void show(Bitmap original) {
    mDialog.setContentView(R.layout.hero_look);
    mToolbar = mDialog.findViewById(R.id.hero_look_toolbar);
    mToolbar.setNavigationOnClickListener(v -> mDialog.dismiss());
    mToolbar.inflateMenu(R.menu.hero_look);
    mToolbar.setOnMenuItemClickListener(
        item -> {
          int id = item.getItemId();
          if (id == R.id.hero_look_undo) step(mUndo, mRedo);
          else if (id == R.id.hero_look_redo) step(mRedo, mUndo);
          else if (id == R.id.hero_look_tile) chooseTile();
          else if (id == R.id.hero_look_copy) copyCode();
          else if (id == R.id.hero_look_paste) pasteCode();
          else return false;
          return true;
        });

    ImageView before = mDialog.findViewById(R.id.hero_look_before);
    before.setImageDrawable(pixelated(original));
    mAfter = mDialog.findViewById(R.id.hero_look_after);
    mAfter.setOnTouchListener(this::onTileTouched);
    mOnlyPlayer = mDialog.findViewById(R.id.hero_look_only_player);
    String player = mTileset.getPlayer();
    if (player.isEmpty()) {
      mOnlyPlayer.setVisibility(View.GONE);
    } else {
      mOnlyPlayer.setText(mActivity.getString(R.string.hero_look_only_player, player));
      mOnlyPlayer.setChecked(mTileset.hasPlayerLook(mTile));
    }
    // Only the hero's own tile can follow the hero
    mFollowsHero = mDialog.findViewById(R.id.hero_look_follows_hero);
    NHW_Map map = mState.getMapWindow();
    Point pos = map != null ? map.getPlayerPos() : null;
    boolean isHero = pos != null && map.getTileGlyph(pos.x, pos.y) == mTile;
    mFollowsHero.setVisibility(isHero || mRecolor.followsHero ? View.VISIBLE : View.GONE);
    mFollowsHero.setChecked(mRecolor.followsHero);
    mOnFloor = mDialog.findViewById(R.id.hero_look_floor);
    mOnFloor.setVisibility(mFloor != null ? View.VISIBLE : View.GONE);
    mTools = mDialog.findViewById(R.id.hero_look_tools);
    mBrush = mDialog.findViewById(R.id.hero_look_brush);
    mBrush.setOnClickListener(
        v ->
            pickColor(
                mBrushColor,
                null,
                rgb -> {
                  mBrushColor = rgb;
                  updateBrush();
                  mTools.check(R.id.hero_look_tool_pencil);
                }));
    updateBrush();
    mColorRow = mDialog.findViewById(R.id.hero_look_colors);
    mAccessoryRow = mDialog.findViewById(R.id.hero_look_accessories);
    mBlinkRow = mDialog.findViewById(R.id.hero_look_blink);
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
    Slider.OnSliderTouchListener touched =
        new Slider.OnSliderTouchListener() {
          @Override
          public void onStartTrackingTouch(Slider slider) {
            remember();
          }

          @Override
          public void onStopTrackingTouch(Slider slider) {}
        };
    for (Slider slider : new Slider[] {mHue, mSaturation, mBrightness}) {
      slider.addOnChangeListener(changed);
      slider.addOnSliderTouchListener(touched);
    }

    mDialog
        .findViewById(R.id.hero_look_reset)
        .setOnClickListener(
            v -> {
              remember();
              mRecolor = new TileRecolor();
              updateAll();
            });
    mDialog.findViewById(R.id.hero_look_save).setOnClickListener(v -> save());

    mGallery = mDialog.findViewById(R.id.hero_look_gallery);
    mGalleryTile = mTile;
    setupGallerySex();
    updateGallery();

    LinearLayout presets = mDialog.findViewById(R.id.hero_look_presets);
    for (int i = 0; i < PRESETS.length; i++) {
      int[] palette = PRESETS[i];
      addChoice(
          presets,
          mActivity.getString(PRESET_NAMES[i]),
          v -> {
            remember();
            mRecolor = TileRecolor.fromPalette(mColors, palette);
            updateAll();
          });
    }
    addChoice(
        presets,
        mActivity.getString(R.string.hero_look_random),
        v -> {
          remember();
          mRecolor = TileRecolor.fromPalette(mColors, randomPalette());
          updateAll();
        });

    if (mStartStyle != null) {
      remember();
      mRecolor = mStartStyle.apply(mColors);
      Toast.makeText(mActivity, R.string.hero_look_other_sex_applied, Toast.LENGTH_LONG).show();
    }
    updateAll();
    FullScreenPage.apply(mDialog.getWindow(), mDialog.findViewById(R.id.hero_look_page));
    mDialog.show();
    mAfter.postDelayed(mBlinkTick, Tileset.BLINK_MS);
  }

  /** Colors drawn from the choices, each one used once. */
  private static int[] randomPalette() {
    List<Integer> colors = new ArrayList<>();
    for (int rgb : PALETTE) colors.add(rgb);
    Collections.shuffle(colors);
    int[] palette = new int[MAX_COLORS];
    for (int i = 0; i < palette.length; i++) palette[i] = colors.get(i);
    return palette;
  }

  /** The pixel under a touch on the big tile, or -1 outside the tile. */
  private int pixelAt(MotionEvent event) {
    // The tile is square and fills the view
    int x = (int) (event.getX() * mWidth / mAfter.getWidth());
    int y = (int) (event.getY() * mHeight / mAfter.getHeight());
    if (x < 0 || y < 0 || x >= mWidth || y >= mHeight) return -1;
    return y * mWidth + x;
  }

  private boolean onTileTouched(View view, MotionEvent event) {
    int tool = mTools.getCheckedButtonId();
    if (tool == R.id.hero_look_tool_pencil || tool == R.id.hero_look_tool_eraser) {
      draw(view, event, tool == R.id.hero_look_tool_pencil);
      return true;
    }
    if (event.getActionMasked() != MotionEvent.ACTION_UP) return true;
    int index = pixelAt(event);
    if (index < 0) return true;
    // Eyedropper: the color touched is the one to replace
    int color = TileRecolor.colorAt(mPixels, index, mColors);
    if (color < 0) return true;
    if (!mColors.contains(color)) {
      mColors.add(color);
      updateColors();
    }
    chooseColor(color);
    view.performClick();
    return true;
  }

  /** Pencil, or eraser which gives back the pixel without the hand drawing. */
  private void draw(View view, MotionEvent event, boolean pencil) {
    int action = event.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      // Drawing, not scrolling the page
      view.getParent().requestDisallowInterceptTouchEvent(true);
      remember();
    } else if (action != MotionEvent.ACTION_MOVE) {
      if (action == MotionEvent.ACTION_UP) view.performClick();
      return;
    }
    int index = pixelAt(event);
    if (index < 0) return;
    Integer before = mRecolor.pixels.get(index);
    if (pencil) mRecolor.pixels.put(index, 0xff000000 | mBrushColor);
    else mRecolor.pixels.remove(index);
    if (!java.util.Objects.equals(before, mRecolor.pixels.get(index))) updatePreview();
  }

  private void updateBrush() {
    GradientDrawable square = new GradientDrawable();
    square.setCornerRadius(dp(6));
    square.setColor(0xff000000 | mBrushColor);
    square.setStroke(
        dp(1), MaterialColors.getColor(mBrush, com.google.android.material.R.attr.colorOutline));
    mBrush.setBackground(square);
  }

  private static final String CODE_PREFIX = "CNHLOOK1:";

  /** Copies the look as a short text, to share with other players. */
  private void copyCode() {
    try {
      org.json.JSONObject json = new org.json.JSONObject();
      json.put("w", mWidth);
      json.put("h", mHeight);
      json.put("look", new org.json.JSONObject(mRecolor.toJson()));
      String code =
          CODE_PREFIX
              + android.util.Base64.encodeToString(
                  json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                  android.util.Base64.NO_WRAP);
      android.content.ClipboardManager clipboard =
          mActivity.getSystemService(android.content.ClipboardManager.class);
      clipboard.setPrimaryClip(
          android.content.ClipData.newPlainText(mActivity.getString(R.string.hero_look), code));
      Toast.makeText(mActivity, R.string.hero_look_copied, Toast.LENGTH_SHORT).show();
    } catch (org.json.JSONException e) {
      Toast.makeText(mActivity, R.string.hero_look_bad_code, Toast.LENGTH_LONG).show();
    }
  }

  /** Takes a look copied by copyCode, here or on another phone. */
  private void pasteCode() {
    android.content.ClipboardManager clipboard =
        mActivity.getSystemService(android.content.ClipboardManager.class);
    android.content.ClipData clip = clipboard.getPrimaryClip();
    CharSequence text =
        clip != null && clip.getItemCount() > 0 ? clip.getItemAt(0).coerceToText(mActivity) : "";
    String code = text.toString().trim();
    try {
      if (!code.startsWith(CODE_PREFIX)) throw new IllegalArgumentException();
      byte[] bytes =
          android.util.Base64.decode(
              code.substring(CODE_PREFIX.length()), android.util.Base64.DEFAULT);
      org.json.JSONObject json =
          new org.json.JSONObject(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
      TileRecolor look = TileRecolor.fromJson(json.getJSONObject("look").toString());
      // Drawn pixels only fit a tile of the same size
      if (json.optInt("w") != mWidth || json.optInt("h") != mHeight) look.pixels.clear();
      remember();
      mRecolor = look;
      updateAll();
    } catch (IllegalArgumentException | org.json.JSONException e) {
      Toast.makeText(mActivity, R.string.hero_look_bad_code, Toast.LENGTH_LONG).show();
    }
  }

  private static boolean hasSex(int tile) {
    return tile >= 0 && tile < MONSTER_TILES;
  }

  private static boolean isFemale(int tile) {
    return hasSex(tile) && (tile & 1) == 1;
  }

  /** Female or male: the gallery shows its looks on the role's tile of that sex. */
  private void setupGallerySex() {
    LinearLayout row = mDialog.findViewById(R.id.hero_look_gallery_sex);
    if (!hasSex(mTile)) {
      row.setVisibility(View.GONE);
      return;
    }
    com.google.android.material.chip.Chip female =
        new com.google.android.material.chip.Chip(mActivity);
    com.google.android.material.chip.Chip male =
        new com.google.android.material.chip.Chip(mActivity);
    female.setText(R.string.hero_look_feminine);
    male.setText(R.string.hero_look_masculine);
    for (com.google.android.material.chip.Chip chip :
        new com.google.android.material.chip.Chip[] {female, male}) {
      chip.setCheckable(true);
      LinearLayout.LayoutParams params =
          new LinearLayout.LayoutParams(
              LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
      params.setMarginEnd(dp(8));
      row.addView(chip, params);
    }
    Runnable checks =
        () -> {
          female.setChecked(isFemale(mGalleryTile));
          male.setChecked(!isFemale(mGalleryTile));
        };
    female.setOnClickListener(
        v -> {
          mGalleryTile = mTile | 1;
          checks.run();
          updateGallery();
        });
    male.setOnClickListener(
        v -> {
          mGalleryTile = mTile & ~1;
          checks.run();
          updateGallery();
        });
    checks.run();
  }

  private void updateGallery() {
    mGallery.removeAllViews();
    List<Integer> colors = mColors;
    if (mGalleryTile != mTile) {
      Bitmap other = mTileset.getOriginalTile(mGalleryTile);
      if (other == null) {
        mGalleryTile = mTile;
      } else {
        int[] pixels = new int[other.getWidth() * other.getHeight()];
        other.getPixels(pixels, 0, other.getWidth(), 0, 0, other.getWidth(), other.getHeight());
        colors = TileRecolor.colorsOf(pixels, MAX_COLORS);
      }
    }
    for (LookGallery.Style style : LookGallery.STYLES) addStyle(mGallery, style, colors);
  }

  /**
   * A ready-made look, shown on the gallery's tile. Touching it takes it, keeping drawn pixels; on
   * the tile of the other sex, the page moves to that tile.
   */
  private void addStyle(LinearLayout row, LookGallery.Style style, List<Integer> colors) {
    int tile = mGalleryTile;
    Bitmap bitmap = mTileset.render(tile, style.apply(colors));
    if (bitmap == null) return;
    int name = isFemale(tile) ? style.feminine : style.name;
    LinearLayout cell = new LinearLayout(mActivity);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    cell.setPadding(dp(4), dp(4), dp(4), dp(4));
    cell.setBackgroundResource(android.R.drawable.list_selector_background);
    cell.setClickable(true);
    cell.setFocusable(true);
    ImageView image = new ImageView(mActivity);
    image.setImageDrawable(pixelated(bitmap));
    cell.addView(image, new LinearLayout.LayoutParams(dp(56), dp(56)));
    android.widget.TextView label = new android.widget.TextView(mActivity);
    label.setText(name);
    label.setTextSize(11);
    label.setGravity(android.view.Gravity.CENTER);
    cell.addView(
        label, new LinearLayout.LayoutParams(dp(84), LinearLayout.LayoutParams.WRAP_CONTENT));
    cell.setContentDescription(mActivity.getString(name));
    cell.setOnClickListener(
        v -> {
          if (tile != mTile) {
            mDialog.dismiss();
            open(mActivity, mState, tile, style);
            return;
          }
          remember();
          TileRecolor look = style.apply(mColors);
          look.pixels.putAll(mRecolor.pixels);
          look.followsHero = mRecolor.followsHero;
          mRecolor = look;
          updateAll();
        });
    row.addView(cell);
  }

  /** A small outlined button at the end of a row. */
  private void addChoice(LinearLayout row, CharSequence text, View.OnClickListener listener) {
    com.google.android.material.button.MaterialButton button =
        new com.google.android.material.button.MaterialButton(
            mActivity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    button.setText(text);
    button.setOnClickListener(listener);
    LinearLayout.LayoutParams params =
        new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    params.setMarginEnd(dp(8));
    row.addView(button, params);
  }

  /** Keeps the look as it is, before a change. */
  private void remember() {
    mUndo.push(mRecolor.copy());
    mRedo.clear();
    updateMenu();
  }

  /** Undo, or Redo with the deques swapped. */
  private void step(Deque<TileRecolor> from, Deque<TileRecolor> to) {
    if (from.isEmpty()) return;
    to.push(mRecolor);
    mRecolor = from.pop();
    updateAll();
  }

  private void updateMenu() {
    mToolbar.getMenu().findItem(R.id.hero_look_undo).setEnabled(!mUndo.isEmpty());
    mToolbar.getMenu().findItem(R.id.hero_look_redo).setEnabled(!mRedo.isEmpty());
  }

  private void updateAll() {
    updateMenu();
    mHue.setValue(snap(mRecolor.hue, -180, 180));
    mSaturation.setValue(snap(mRecolor.saturation * 100f, 0, 200));
    mBrightness.setValue(snap(mRecolor.brightness * 100f, -100, 100));
    updateColors();
    updateAccessories();
    updateBlink();
    updatePreview();
  }

  /** None, the accessories, or one of the tile's colors. */
  private void updateBlink() {
    mBlinkRow.removeAllViews();
    int[] choices = {TileRecolor.BLINK_NONE, TileRecolor.BLINK_ACCESSORIES};
    int[] names = {R.string.hero_look_blink_none, R.string.hero_look_accessories};
    for (int i = 0; i < choices.length; i++) {
      int choice = choices[i];
      com.google.android.material.chip.Chip chip =
          new com.google.android.material.chip.Chip(mActivity);
      chip.setText(names[i]);
      chip.setCheckable(true);
      chip.setChecked(mRecolor.blink == choice);
      chip.setOnClickListener(v -> setBlink(choice));
      LinearLayout.LayoutParams params =
          new LinearLayout.LayoutParams(
              LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
      params.setMarginEnd(dp(8));
      mBlinkRow.addView(chip, params);
    }
    for (int color : mColors) {
      View swatch = swatch(color, mRecolor.blink == color);
      swatch.setContentDescription(
          mActivity.getString(
              R.string.hero_look_color, String.format(Locale.ROOT, "#%06X", color)));
      swatch.setOnClickListener(v -> setBlink(color));
      LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(36), dp(36));
      params.setMarginEnd(dp(8));
      mBlinkRow.addView(swatch, params);
    }
  }

  private void setBlink(int blink) {
    remember();
    mRecolor.blink = blink;
    updateBlink();
    updatePreview();
  }

  private void updateAccessories() {
    mAccessoryRow.removeAllViews();
    for (int i = 0; i < TileRecolor.ACCESSORIES.length; i++) {
      String accessory = TileRecolor.ACCESSORIES[i];
      com.google.android.material.chip.Chip chip =
          new com.google.android.material.chip.Chip(mActivity);
      chip.setText(ACCESSORY_NAMES[i]);
      chip.setCheckable(true);
      chip.setChecked(mRecolor.accessories.contains(accessory));
      chip.setOnClickListener(
          v -> {
            remember();
            if (chip.isChecked()) mRecolor.accessories.add(accessory);
            else mRecolor.accessories.remove(accessory);
            updatePreview();
          });
      LinearLayout.LayoutParams params =
          new LinearLayout.LayoutParams(
              LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
      params.setMarginEnd(dp(8));
      mAccessoryRow.addView(chip, params);
    }
    View color = swatch(mRecolor.accessoryColor, false);
    color.setContentDescription(mActivity.getString(R.string.hero_look_accessory_color));
    color.setOnClickListener(
        v ->
            pickColor(
                mRecolor.accessoryColor,
                null,
                rgb -> {
                  remember();
                  mRecolor.accessoryColor = rgb;
                  updateAccessories();
                  updatePreview();
                }));
    mAccessoryRow.addView(color, new LinearLayout.LayoutParams(dp(36), dp(36)));
  }

  /** A value the slider accepts: within its range, on one of its steps. */
  private static float snap(float value, float from, float to) {
    return Math.max(from, Math.min(to, Math.round(value / 5f) * 5f));
  }

  private void updatePreview() {
    Bitmap tile = mTileset.render(mTile, mRecolor, mRecolor.blinks() ? mFrame : 0);
    if (tile != null) mAfter.setImageDrawable(pixelated(tile));
    if (mFloor != null && mFloor.getWidth() == mWidth && mFloor.getHeight() == mHeight) {
      Bitmap floor = mFloor.copy(Bitmap.Config.ARGB_8888, true);
      Bitmap hero = Bitmap.createBitmap(mWidth, mHeight, Bitmap.Config.ARGB_8888);
      hero.setPixels(mRecolor.applyWithoutBackground(mPixels), 0, mWidth, 0, 0, mWidth, mHeight);
      new android.graphics.Canvas(floor).drawBitmap(hero, 0, 0, null);
      mOnFloor.setImageDrawable(pixelated(floor));
    }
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
    Integer replaced = mRecolor.replacements.get(original);
    Runnable toOriginal =
        replaced == null
            ? null
            : () -> {
              remember();
              mRecolor.replacements.remove(original);
              updateColors();
              updatePreview();
            };
    pickColor(
        replaced != null ? replaced : original,
        toOriginal,
        rgb -> {
          remember();
          mRecolor.replacements.put(original, rgb);
          updateColors();
          updatePreview();
        });
  }

  /**
   * Offers the choices of colors, and a free choice. toOriginal, if not null, is offered as
   * "Original color".
   */
  private void pickColor(int current, Runnable toOriginal, IntConsumer picked) {
    GridLayout grid = new GridLayout(mActivity);
    grid.setColumnCount(4);
    grid.setPadding(dp(20), dp(12), dp(20), 0);
    MaterialAlertDialogBuilder builder =
        new MaterialAlertDialogBuilder(mActivity)
            .setTitle(R.string.hero_look_new_color)
            .setView(grid)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.hero_look_free_color, (d, w) -> freeColor(current, picked));
    if (toOriginal != null) {
      builder.setNeutralButton(R.string.hero_look_original, (d, w) -> toOriginal.run());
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
            picked.accept(rgb);
            dialog.dismiss();
          });
      grid.addView(swatch, params);
    }
    dialog.show();
  }

  /** Any color: hue, saturation and value, or its #RRGGBB code. */
  private void freeColor(int current, IntConsumer picked) {
    View root = mActivity.getLayoutInflater().inflate(R.layout.hero_look_free_color, null);
    View preview = root.findViewById(R.id.free_color_preview);
    EditText code = root.findViewById(R.id.free_color_code);
    Slider hue = root.findViewById(R.id.free_color_hue);
    Slider sat = root.findViewById(R.id.free_color_saturation);
    Slider val = root.findViewById(R.id.free_color_value);
    int[] color = {current & 0xffffff};
    boolean[] busy = {false};

    Runnable show =
        () -> {
          GradientDrawable circle = new GradientDrawable();
          circle.setShape(GradientDrawable.OVAL);
          circle.setColor(0xff000000 | color[0]);
          preview.setBackground(circle);
        };
    Runnable fromColor =
        () -> {
          float[] hsv = new float[3];
          TileRecolor.rgbToHsv(color[0], hsv);
          busy[0] = true;
          hue.setValue(Math.min(359f, Math.round(hsv[0])));
          sat.setValue(Math.round(hsv[1] * 100f));
          val.setValue(Math.round(hsv[2] * 100f));
          busy[0] = false;
        };
    Slider.OnChangeListener moved =
        (slider, value, fromUser) -> {
          if (busy[0]) return;
          color[0] =
              TileRecolor.hsvToRgb(
                  new float[] {hue.getValue(), sat.getValue() / 100f, val.getValue() / 100f});
          busy[0] = true;
          code.setText(String.format(Locale.ROOT, "%06X", color[0]));
          busy[0] = false;
          show.run();
        };
    hue.addOnChangeListener(moved);
    sat.addOnChangeListener(moved);
    val.addOnChangeListener(moved);
    code.addTextChangedListener(
        new android.text.TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {}

          @Override
          public void afterTextChanged(android.text.Editable s) {
            if (busy[0]) return;
            String text = s.toString().replace("#", "").trim();
            if (!text.matches("[0-9A-Fa-f]{6}")) return;
            color[0] = Integer.parseInt(text, 16);
            fromColor.run();
            show.run();
          }
        });
    code.setText(String.format(Locale.ROOT, "%06X", color[0]));
    fromColor.run();
    show.run();

    new MaterialAlertDialogBuilder(mActivity)
        .setTitle(R.string.hero_look_free_color)
        .setView(root)
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(android.R.string.ok, (d, w) -> picked.accept(color[0]))
        .show();
  }

  private void save() {
    boolean forPlayer = mOnlyPlayer.getVisibility() == View.VISIBLE && mOnlyPlayer.isChecked();
    mRecolor.followsHero = mFollowsHero.getVisibility() == View.VISIBLE && mFollowsHero.isChecked();
    if (!mTileset.setLook(mTile, mRecolor, forPlayer)) {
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
