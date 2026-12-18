package com.tbd.forkfront.window.map;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.text.TextPaint;
import android.util.LruCache;
import android.widget.Toast;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.Log;
import com.tbd.forkfront.R;
import com.tbd.forkfront.herolook.TileRecolor;
import com.tbd.forkfront.ui.Util;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class Tileset {
  public final int OVERLAY_DETECT = 0x04;
  public final int OVERLAY_PET = 0x08;
  public final int OVERLAY_OBJPILE = 0x40;

  private static final String LOCAL_TILESET_NAME = "custom_tileset";

  /** In the app's private storage; exported with the games. */
  public static final String LOOKS_DIR = "tile_looks";

  private Bitmap mBitmap;
  private Bitmap mOverlay;
  private int mTileW;
  private int mTileH;
  private String mTilesetName = "";
  private int mnCols;
  private Context mContext;
  private boolean mFallbackRenderer;
  private final LruCache<Integer, Bitmap> mTileCache;
  // Tiles whose colors the player changed, drawn instead of the tileset's
  // Changed on the UI thread, read by the map's drawing thread: replaced, never changed in place
  private volatile Map<Integer, Bitmap> mLooks = new HashMap<>();
  // Second pictures of the blinking looks
  private volatile Map<Integer, Bitmap> mBlinking = new HashMap<>();
  private String mPlayer;

  /** Monster tiles come first, a male then a female for each monster. */
  public static final int MONSTER_TILES = 788;

  // The hero's look, to draw on the monster the hero turns into
  private volatile int mHeroTile = -1;
  private volatile TileRecolor mHeroLook;
  private final Map<Integer, Bitmap> mFollowing = new java.util.concurrent.ConcurrentHashMap<>();
  private final String mNamespace;

  public Tileset(Context context) {
    mContext = context;
    mNamespace = context.getResources().getString(R.string.namespace);
    mPlayer = PreferenceManager.getDefaultSharedPreferences(context).getString("lastUsername", "");
    // Cache up to ~1MB of tiles (typical tile is small)
    final int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
    final int cacheSize = maxMemory / 32;
    mTileCache =
        new LruCache<Integer, Bitmap>(cacheSize) {
          @Override
          protected int sizeOf(Integer key, Bitmap bitmap) {
            return bitmap.getByteCount() / 1024;
          }
        };
  }

  public void setContext(Context context) {
    mContext = context;
  }

  public void updateTileset(SharedPreferences prefs, Resources r) {
    mFallbackRenderer = prefs.getBoolean("fallbackRenderer", false);

    String tilesetName = prefs.getString("tileset", "TTY");
    boolean customTiles = prefs.getBoolean("customTiles", false);

    boolean TTY = tilesetName.equals("TTY");
    int tileW, tileH;
    if (customTiles) {
      try {
        tileW = Integer.parseInt(prefs.getString("customTileW", "32"));
        tileH = Integer.parseInt(prefs.getString("customTileH", "32"));
      } catch (NumberFormatException e) {
        tileW = 32;
        tileH = 32;
      }
    } else {
      tileW = prefs.getInt("tileW", 32);
      tileH = prefs.getInt("tileH", 32);
    }

    if (mTilesetName.equals(tilesetName) && tileW == mTileW && tileH == mTileH) return;
    mTilesetName = tilesetName;

    if (!TTY && (tileW <= 0 || tileH <= 0)) {
      Toast.makeText(
              mContext,
              mContext.getString(R.string.tileset_bad_size, tileW, tileH),
              Toast.LENGTH_LONG)
          .show();
      TTY = true;
    }

    if (!TTY) {
      mTileW = tileW;
      mTileH = tileH;

      if (customTiles) loadCustomTileset(tilesetName);
      else loadFromResources(tilesetName, r);

      int id = mContext.getResources().getIdentifier("overlays", "drawable", mNamespace);
      if (id > 0) {
        BitmapDrawable bmpDrawable = (BitmapDrawable) r.getDrawable(id);
        mOverlay = bmpDrawable.getBitmap();
      } else mOverlay = null;

      if (mBitmap == null || mOverlay == null) TTY = true;
      else mnCols = mBitmap.getWidth() / mTileW;

      if (mnCols <= 0) {
        Toast.makeText(
                mContext,
                mContext.getString(R.string.tileset_bad_settings, tilesetName, mTileW, mTileH),
                Toast.LENGTH_LONG)
            .show();
        TTY = true;
      }
    }

    if (TTY) {
      clearBitmap();
      mTileW = 0;
      mTileH = 0;
      mnCols = 0;
    } else {
      loadLooks();
    }
  }

  private void clearBitmap() {
    mTileCache.evictAll();
    mLooks = new HashMap<>();
    mBlinking = new HashMap<>();
    mHeroLook = null;
    mFollowing.clear();
    mBitmap = null;
  }

  /** The changes of the player are kept for each tileset and tile size. */
  private File getLooksDir() {
    String name = (mTilesetName + "_" + mTileW + "x" + mTileH).replaceAll("[^A-Za-z0-9_.-]", "_");
    return new File(new File(mContext.getFilesDir(), LOOKS_DIR), name);
  }

  /** The looks of the character being played, drawn instead of the shared ones; or null. */
  private File getPlayerDir() {
    if (mPlayer.isEmpty()) return null;
    return new File(getLooksDir(), "player_" + mPlayer.replaceAll("[^A-Za-z0-9_.-]", "_"));
  }

  /** The name of the character being played, or "" before a game starts. */
  public String getPlayer() {
    return mPlayer;
  }

  /** Called when a game starts: each character may have looks of its own. */
  public void setPlayer(String player) {
    if (player == null) player = "";
    if (player.equals(mPlayer)) return;
    mPlayer = player;
    mTileCache.evictAll();
    if (mBitmap != null) loadLooks();
  }

  private static void listLooks(File dir, Map<Integer, File> files) {
    File[] list = dir != null ? dir.listFiles() : null;
    if (list == null) return;
    for (File file : list) {
      String name = file.getName();
      if (!file.isFile() || !name.matches("\\d+\\.json")) continue;
      files.put(Integer.parseInt(name.substring(0, name.length() - 5)), file);
    }
  }

  private void loadLooks() {
    Map<Integer, Bitmap> looks = new HashMap<>();
    Map<Integer, Bitmap> blinking = new HashMap<>();
    int heroTile = -1;
    TileRecolor heroLook = null;
    Map<Integer, File> files = new HashMap<>();
    listLooks(getLooksDir(), files);
    listLooks(getPlayerDir(), files);
    for (Map.Entry<Integer, File> e : files.entrySet()) {
      try {
        TileRecolor recolor = TileRecolor.fromJson(readText(e.getValue()));
        Bitmap look = render(e.getKey(), recolor);
        if (look != null) looks.put(e.getKey(), look);
        Bitmap second = recolor.blinks() ? render(e.getKey(), recolor, 1) : null;
        if (second != null) blinking.put(e.getKey(), second);
        if (recolor.followsHero) {
          heroTile = e.getKey();
          heroLook = recolor.copy();
          // Drawn pixels only fit the hero's own tile
          heroLook.pixels.clear();
        }
      } catch (Exception ex) {
        Log.print("Cannot read " + e.getValue() + ": " + ex);
      }
    }
    mLooks = looks;
    mBlinking = blinking;
    mHeroTile = heroTile;
    mHeroLook = heroLook;
    mFollowing.clear();
  }

  /** The tile as the tileset draws it, or null; a copy that can be changed. */
  public Bitmap getOriginalTile(int tile) {
    if (mBitmap == null || tile < 0) return null;
    Point ofs = getTileBitmapOffset(tile);
    if (ofs.x + mTileW > mBitmap.getWidth() || ofs.y + mTileH > mBitmap.getHeight()) return null;
    return Bitmap.createBitmap(mBitmap, ofs.x, ofs.y, mTileW, mTileH)
        .copy(Bitmap.Config.ARGB_8888, true);
  }

  /** The tile with the changes, or null if the tile cannot be read. */
  public Bitmap render(int tile, TileRecolor recolor) {
    return render(tile, recolor, 0);
  }

  /** One of the two pictures of a blinking look. */
  public Bitmap render(int tile, TileRecolor recolor, int frame) {
    Bitmap original = getOriginalTile(tile);
    if (original == null) return null;
    int[] pixels = new int[mTileW * mTileH];
    original.getPixels(pixels, 0, mTileW, 0, 0, mTileW, mTileH);
    original.setPixels(recolor.apply(pixels, frame), 0, mTileW, 0, 0, mTileW, mTileH);
    return original;
  }

  /** How long each picture of a blinking look stays, in milliseconds. */
  public static final int BLINK_MS = 500;

  /** Whether some looks blink: the map must then be drawn again regularly. */
  public boolean hasAnimation() {
    return !mBlinking.isEmpty();
  }

  /** The look of a tile as it is drawn: the character's own, or else the shared one. */
  public TileRecolor getLook(int tile) {
    TileRecolor look = readLook(getPlayerDir(), tile);
    if (look == null) look = readLook(getLooksDir(), tile);
    return look != null ? look : new TileRecolor();
  }

  /** Whether the character being played has a look of its own for this tile. */
  public boolean hasPlayerLook(int tile) {
    File dir = getPlayerDir();
    return dir != null && new File(dir, tile + ".json").isFile();
  }

  private static TileRecolor readLook(File dir, int tile) {
    if (dir == null) return null;
    File file = new File(dir, tile + ".json");
    if (!file.isFile()) return null;
    try {
      return TileRecolor.fromJson(readText(file));
    } catch (Exception e) {
      Log.print("Cannot read " + file + ": " + e);
      return null;
    }
  }

  /**
   * Keeps the changes of a tile, for the character being played or for all, or forgets them if
   * there are none.
   */
  public boolean setLook(int tile, TileRecolor recolor, boolean forPlayer) {
    File dir = forPlayer ? getPlayerDir() : getLooksDir();
    if (dir == null) return false;
    File file = new File(dir, tile + ".json");
    mTileCache.remove(tile);
    if (recolor.isIdentity()) {
      if (file.exists() && !file.delete()) return false;
    } else {
      // The engine's umask applies to the whole process: a folder made now cannot be entered
      // until it is made executable, so they are made one at a time
      File root = new File(mContext.getFilesDir(), LOOKS_DIR);
      for (File folder : new File[] {root, getLooksDir(), dir}) {
        if (!folder.isDirectory() && !folder.mkdir()) return false;
        folder.setExecutable(true, true);
      }
      try (OutputStream out = new FileOutputStream(file)) {
        out.write(recolor.toJson().getBytes(StandardCharsets.UTF_8));
      } catch (Exception e) {
        Log.print("Cannot write " + file + ": " + e);
        return false;
      }
    }
    loadLooks();
    return true;
  }

  private static String readText(File file) throws java.io.IOException {
    try (InputStream in = new FileInputStream(file)) {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      Util.copy(in, out);
      return out.toString("UTF-8");
    }
  }

  private void loadCustomTileset(String tilesetName) {
    clearBitmap();
    mBitmap = tryLoadBitmap(getLocalTilesetFile(mContext).getPath(), false);
    // Fallback if coming from an old version
    if (mBitmap == null) mBitmap = tryLoadBitmap(tilesetName, true);
    if (mBitmap == null)
      Toast.makeText(mContext, R.string.tileset_custom_error, Toast.LENGTH_LONG).show();
  }

  private Bitmap tryLoadBitmap(String path, boolean logFailure) {
    Bitmap bitmap = null;
    try {
      bitmap = BitmapFactory.decodeFile(path);
    } catch (Exception e) {
      if (logFailure)
        Toast.makeText(
                mContext,
                mContext.getString(R.string.tileset_custom_error_detail, e.toString()),
                Toast.LENGTH_LONG)
            .show();
    } catch (OutOfMemoryError e) {
      if (logFailure)
        Toast.makeText(
                mContext,
                mContext.getString(
                    R.string.tileset_custom_error_detail,
                    mContext.getString(R.string.out_of_memory)),
                Toast.LENGTH_LONG)
            .show();
    }
    return bitmap;
  }

  private void loadFromResources(String tilesetName, Resources r) {
    int id = r.getIdentifier(tilesetName, "drawable", mNamespace);

    clearBitmap();
    if (id > 0) {
      BitmapDrawable bmpDrawable = (BitmapDrawable) r.getDrawable(id);
      mBitmap = bmpDrawable.getBitmap();
    }
  }

  private Point getTileBitmapOffset(int iTile) {
    if (mBitmap == null) return new Point(0, 0);

    int iRow = iTile / mnCols;
    int iCol = iTile - iRow * mnCols;

    int x = iCol * mTileW;
    int y = iRow * mTileH;

    return new Point(x, y);
  }

  private Bitmap getTile(int iTile) {
    if (mBitmap == null) return null;
    Bitmap bitmap = mTileCache.get(iTile);
    if (bitmap == null) {
      Point ofs = getTileBitmapOffset(iTile);

      try {
        bitmap = Bitmap.createBitmap(mBitmap, ofs.x, ofs.y, mTileW, mTileH);
        mTileCache.put(iTile, bitmap);
      } catch (Exception e) {
        // Invalid glyph; return null so caller can handle fallback
        return null;
      }
    }
    return bitmap;
  }

  public int getTileWidth() {
    return mTileW;
  }

  public int getTileHeight() {
    return mTileH;
  }

  public Rect getOverlayRect() {
    return new Rect(0, 0, mTileW, mTileH);
  }

  public Bitmap getTileOverlay(short overlay) {
    if ((overlay & (OVERLAY_PET | OVERLAY_DETECT | OVERLAY_OBJPILE)) != 0) return mOverlay;
    return null;
  }

  public boolean hasTiles() {
    return mBitmap != null;
  }

  /** Draws the tile where the hero stands: a monster the hero turned into takes the hero's look. */
  public void drawHero(Canvas canvas, int glyph, Rect dst, TextPaint paint) {
    if (mHeroLook != null
        && glyph >= 0
        && glyph < MONSTER_TILES
        && glyph != mHeroTile
        && !mLooks.containsKey(glyph)) {
      Bitmap look = mFollowing.get(glyph);
      if (look == null) {
        look = render(glyph, mHeroLook);
        if (look != null) mFollowing.put(glyph, look);
      }
      if (look != null) {
        canvas.drawBitmap(look, new Rect(0, 0, mTileW, mTileH), dst, paint);
        return;
      }
    }
    drawTile(canvas, glyph, dst, paint);
  }

  public void drawTile(Canvas canvas, int glyph, Rect dst, TextPaint paint) {
    if (mBitmap == null) return;
    Rect src = new Rect();
    Bitmap look = mLooks.get(glyph);
    if (look != null && (android.os.SystemClock.uptimeMillis() / BLINK_MS) % 2 == 1) {
      Bitmap second = mBlinking.get(glyph);
      if (second != null) look = second;
    }
    if (look != null) {
      src.set(0, 0, mTileW, mTileH);
      canvas.drawBitmap(look, src, dst, paint);
      return;
    }
    if (mFallbackRenderer) {
      Bitmap bitmap = getTile(glyph);
      if (bitmap == null) return;
      src.left = 0;
      src.top = 0;
      src.right = getTileWidth();
      src.bottom = getTileHeight();
      canvas.drawBitmap(bitmap, src, dst, paint);
    } else {
      Point ofs = getTileBitmapOffset(glyph);
      src.left = ofs.x;
      src.top = ofs.y;
      src.right = ofs.x + getTileWidth();
      src.bottom = ofs.y + getTileHeight();
      canvas.drawBitmap(mBitmap, src, dst, paint);
    }
  }

  public static boolean createCustomTilesetLocalCopy(Context context, android.net.Uri from) {
    try (InputStream inputStream = context.getContentResolver().openInputStream(from);
        OutputStream outputStream = new FileOutputStream(getLocalTilesetFile(context), false)) {
      if (inputStream == null) return false;
      Util.copy(inputStream, outputStream);
      return true;
    } catch (Exception e) {
      Toast.makeText(
              context, context.getString(R.string.tileset_error, e.getMessage()), Toast.LENGTH_LONG)
          .show();
    }
    return false;
  }

  public static File getLocalTilesetFile(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    File dir = new File(prefs.getString("datadir", ""));
    File file = new File(dir, LOCAL_TILESET_NAME);
    return file;
  }
}
