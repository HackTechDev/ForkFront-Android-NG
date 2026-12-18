package com.tbd.forkfront.herolook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * How the player changed the colors of a tile: some colors replaced by others, then hue, saturation
 * and brightness for the whole tile. The background of the tile, the color of its top left corner,
 * never changes. Works on ARGB pixels, so that it does not depend on Android.
 */
public final class TileRecolor {
  /** How far a pixel may be from a color to be replaced with it (RGB distance). */
  private static final int TOLERANCE = 56;

  /** How far a pixel may be from the background to be left alone. */
  private static final int BACKGROUND_TOLERANCE = 16;

  /** Degrees, from -180 to 180. */
  public float hue;

  /** Factor, from 0 to 2. */
  public float saturation = 1f;

  /** From -1, black, to 1, white. */
  public float brightness;

  /** Colors of the tile (RGB) and what they become. */
  public final Map<Integer, Integer> replacements = new LinkedHashMap<>();

  /** Accessories drawn on a square tile, found from the shape of the character. */
  public static final String VISOR = "visor";

  public static final String IMPLANT = "implant";
  public static final String CREST = "crest";
  public static final String CAPE = "cape";

  /** A neon outline around the character, drawn last. */
  public static final String HALO = "halo";

  public static final String[] ACCESSORIES = {VISOR, IMPLANT, CREST, CAPE, HALO};

  public final java.util.Set<String> accessories = new java.util.LinkedHashSet<>();

  /** Color of the accessories (RGB). */
  public int accessoryColor = 0x00e5ff;

  /** No blinking. */
  public static final int BLINK_NONE = -1;

  /** The accessories blink. */
  public static final int BLINK_ACCESSORIES = -2;

  /** A color of the tile (RGB) that blinks, or BLINK_NONE or BLINK_ACCESSORIES. */
  public int blink = BLINK_NONE;

  /** Also drawn on the monster the hero turns into, without the drawn pixels. */
  public boolean followsHero;

  /** Pixels drawn by hand (index in the tile, ARGB), over the other changes. */
  public final Map<Integer, Integer> pixels = new LinkedHashMap<>();

  public boolean isIdentity() {
    return hue == 0f
        && saturation == 1f
        && brightness == 0f
        && replacements.isEmpty()
        && accessories.isEmpty()
        && blink < 0
        && pixels.isEmpty();
  }

  /** Returns the changed pixels; the tile itself is not changed. */
  public int[] apply(int[] pixels) {
    return apply(pixels, 0);
  }

  /** Whether the look has a second picture, shown in turn with the first. */
  public boolean blinks() {
    return blink == BLINK_ACCESSORIES ? !accessories.isEmpty() : blink >= 0;
  }

  /** Picture 0, or picture 1 where the blinking part is dimmed. */
  public int[] apply(int[] pixels, int frame) {
    int[] out = pixels.clone();
    if (isIdentity() || pixels.length == 0) return out;
    int background = pixels[0];
    float[] hsv = new float[3];
    float[] from = new float[3];
    float[] to = new float[3];
    for (int i = 0; i < out.length; i++) {
      int p = pixels[i];
      if (isBackground(p, background)) continue;
      rgbToHsv(p, hsv);
      for (Map.Entry<Integer, Integer> r : replacements.entrySet()) {
        if (distance2(p, r.getKey()) <= TOLERANCE * TOLERANCE) {
          // Keep the shading of the pixel around the new color
          rgbToHsv(r.getKey(), from);
          rgbToHsv(r.getValue(), to);
          hsv[0] = to[0];
          hsv[1] = clamp(to[1] + hsv[1] - from[1]);
          hsv[2] = clamp(to[2] + hsv[2] - from[2]);
          break;
        }
      }
      hsv[0] = ((hsv[0] + hue) % 360f + 360f) % 360f;
      hsv[1] = clamp(hsv[1] * saturation);
      if (brightness >= 0) {
        // Toward white
        hsv[2] += (1f - hsv[2]) * brightness;
        hsv[1] *= 1f - brightness;
      } else {
        hsv[2] *= 1f + brightness;
      }
      out[i] = (p & 0xff000000) | hsvToRgb(hsv);
    }
    boolean dim = frame == 1 && blinks();
    if (dim && blink >= 0) {
      for (int i = 0; i < out.length; i++) {
        boolean near = distance2(pixels[i], blink) <= TOLERANCE * TOLERANCE;
        if (near && !isBackground(pixels[i], pixels[0])) {
          out[i] = (out[i] & 0xff000000) | shade(out[i], 0.6f);
        }
      }
    }
    if (!accessories.isEmpty()) {
      addAccessories(pixels, out, dim && blink == BLINK_ACCESSORIES ? 0.6f : 0f);
    }
    for (Map.Entry<Integer, Integer> e : this.pixels.entrySet()) {
      if (e.getKey() >= 0 && e.getKey() < out.length) out[e.getKey()] = e.getValue();
    }
    if (accessories.contains(HALO)) addHalo(pixels, out);
    return out;
  }

  /**
   * The color of the list a pixel belongs to, or the pixel's own color (RGB) if none is near; -1
   * for the background.
   */
  public static int colorAt(int[] pixels, int index, List<Integer> colors) {
    int p = pixels[index];
    if (isBackground(p, pixels[0])) return -1;
    int best = -1;
    int bestDistance = TOLERANCE * TOLERANCE + 1;
    for (int c : colors) {
      int d = distance2(p, c);
      if (d < bestDistance) {
        best = c;
        bestDistance = d;
      }
    }
    return best >= 0 ? best : p & 0xffffff;
  }

  /** Draws the accessories in out, placed from the shape of the character in the pixels. */
  private void addAccessories(int[] pixels, int[] out, float dim) {
    int w = (int) Math.round(Math.sqrt(pixels.length));
    if (w * w != pixels.length) return;
    int background = pixels[0];
    int top = -1, bottom = -1;
    for (int i = 0; i < pixels.length; i++) {
      if (isBackground(pixels[i], background)) continue;
      if (top < 0) top = i / w;
      bottom = i / w;
    }
    if (top < 0) return;
    int u = Math.max(1, w / 16);
    int height = bottom - top + 1;

    // The head: its middle, and its width a little below its top
    int headRow = Math.min(top + 2 * u, bottom);
    int left = w, right = -1;
    long sum = 0;
    int count = 0;
    for (int y = top; y <= headRow; y++) {
      for (int x = 0; x < w; x++) {
        if (isBackground(pixels[y * w + x], background)) continue;
        sum += x;
        count++;
        if (y == headRow) {
          left = Math.min(left, x);
          right = Math.max(right, x);
        }
      }
    }
    int cx = (int) (sum / count);
    int half = Math.max(u, right >= left ? (right - left + 1) / 2 : u);
    int eyes = top + Math.round(height * 0.18f);
    int base = shade(accessoryColor, dim);
    int color = 0xff000000 | base;

    if (accessories.contains(CAPE)) {
      // Behind the character: only where the tile shows its background
      int shoulders = top + Math.round(height * 0.33f);
      int dark = 0xff000000 | shade(base, 0.45f);
      for (int y = shoulders; y <= bottom - u && y < w; y++) {
        float t = (y - shoulders) / (float) Math.max(1, bottom - shoulders);
        int capeHalf = half + u + Math.round(t * 2 * u);
        for (int x = cx - capeHalf; x <= cx + capeHalf; x++) {
          if (x >= 0 && x < w && isBackground(pixels[y * w + x], background)) {
            out[y * w + x] = dark;
          }
        }
      }
    }
    if (accessories.contains(CREST)) {
      for (int y = Math.max(0, top - 2 * u); y < top + u; y++) {
        for (int x = cx - u / 2; x < cx - u / 2 + u; x++) {
          if (x >= 0 && x < w) out[y * w + x] = color;
        }
      }
    }
    if (accessories.contains(VISOR)) {
      for (int y = eyes; y < eyes + u && y < w; y++) {
        for (int x = Math.max(0, cx - half); x <= Math.min(w - 1, cx + half); x++) {
          out[y * w + x] = color;
        }
      }
    }
    if (accessories.contains(IMPLANT)) {
      int light = 0xff000000 | (dim > 0 ? base : shade(base, -0.5f));
      int x0 = Math.min(w - u, cx + half - u);
      for (int y = eyes + u; y < eyes + 2 * u && y < w; y++) {
        for (int x = x0; x < x0 + u; x++) if (x >= 0) out[y * w + x] = light;
      }
    }
  }

  /** Lights the background around the character, as far as a sixteenth of the tile. */
  private void addHalo(int[] pixels, int[] out) {
    int w = (int) Math.round(Math.sqrt(pixels.length));
    if (w * w != pixels.length) return;
    int background = pixels[0];
    boolean[] figure = new boolean[out.length];
    for (int i = 0; i < out.length; i++) {
      figure[i] = out[i] != pixels[i] || !isBackground(pixels[i], background);
    }
    int u = Math.max(1, w / 16);
    for (int y = 0; y < w; y++) {
      for (int x = 0; x < w; x++) {
        int i = y * w + x;
        if (figure[i]) continue;
        boolean near = false;
        for (int dy = -u; dy <= u && !near; dy++) {
          for (int dx = -u; dx <= u && !near; dx++) {
            int nx = x + dx, ny = y + dy;
            near = nx >= 0 && ny >= 0 && nx < w && ny < w && figure[ny * w + nx];
          }
        }
        if (near) out[i] = blend(out[i], accessoryColor, 0.55f);
      }
    }
  }

  /** a moved toward b (RGB) by t, keeping the alpha of a. */
  static int blend(int a, int b, float t) {
    int r = Math.round(((a >> 16) & 0xff) * (1 - t) + ((b >> 16) & 0xff) * t);
    int g = Math.round(((a >> 8) & 0xff) * (1 - t) + ((b >> 8) & 0xff) * t);
    int bl = Math.round((a & 0xff) * (1 - t) + (b & 0xff) * t);
    return (a & 0xff000000) | r << 16 | g << 8 | bl;
  }

  /** Darker (amount above 0) or toward white (below 0). */
  static int shade(int rgb, float amount) {
    float[] hsv = new float[3];
    rgbToHsv(rgb, hsv);
    if (amount >= 0) {
      hsv[2] *= 1f - amount;
    } else {
      hsv[1] *= 1f + amount;
      hsv[2] += (1f - hsv[2]) * -amount;
    }
    return hsvToRgb(hsv);
  }

  /** The changed pixels with the tile's background made transparent, for drawing on a floor. */
  public int[] applyWithoutBackground(int[] pixels) {
    int[] out = apply(pixels);
    for (int i = 0; i < out.length; i++) {
      if (isBackground(pixels[i], pixels[0]) && !this.pixels.containsKey(i)) out[i] = 0;
    }
    return out;
  }

  /** The main colors of a tile (RGB), most frequent first, without its background. */
  public static List<Integer> colorsOf(int[] pixels, int max) {
    if (pixels.length == 0) return Collections.emptyList();
    int background = pixels[0];
    Map<Integer, long[]> buckets = new LinkedHashMap<>();
    for (int p : pixels) {
      if (isBackground(p, background)) continue;
      int key = ((p >> 21) & 0x7) << 6 | ((p >> 13) & 0x7) << 3 | ((p >> 5) & 0x7);
      long[] sums = buckets.get(key);
      if (sums == null) buckets.put(key, sums = new long[4]);
      sums[0]++;
      sums[1] += (p >> 16) & 0xff;
      sums[2] += (p >> 8) & 0xff;
      sums[3] += p & 0xff;
    }
    List<long[]> sorted = new ArrayList<>(buckets.values());
    sorted.sort((a, b) -> Long.compare(b[0], a[0]));
    List<Integer> colors = new ArrayList<>();
    for (long[] sums : sorted) {
      if (colors.size() >= max || sums[0] < 2) break;
      int color =
          (int) (sums[1] / sums[0]) << 16
              | (int) (sums[2] / sums[0]) << 8
              | (int) (sums[3] / sums[0]);
      boolean near = false;
      for (int c : colors) near |= distance2(c, color) <= TOLERANCE * TOLERANCE;
      if (!near) colors.add(color);
    }
    return colors;
  }

  /**
   * A color that a palette may replace: not near black, which draws outlines, and not the color of
   * skin, so that faces stay faces.
   */
  public static boolean isPaintable(int rgb) {
    float[] hsv = new float[3];
    rgbToHsv(rgb, hsv);
    if (hsv[2] < 0.2f) return false;
    boolean skin = hsv[0] <= 50f && hsv[1] >= 0.15f && hsv[1] <= 0.65f && hsv[2] >= 0.55f;
    return !skin;
  }

  /** Gives the colors of a palette, in turn, to the paintable colors of a tile. */
  public static TileRecolor fromPalette(List<Integer> colors, int[] palette) {
    TileRecolor recolor = new TileRecolor();
    int n = 0;
    for (int color : colors) {
      if (isPaintable(color)) recolor.replacements.put(color, palette[n++ % palette.length]);
    }
    return recolor;
  }

  public String toJson() throws JSONException {
    JSONObject json = new JSONObject();
    json.put("hue", hue);
    json.put("saturation", saturation);
    json.put("brightness", brightness);
    JSONArray list = new JSONArray();
    for (Map.Entry<Integer, Integer> r : replacements.entrySet()) {
      list.put(new JSONArray().put(r.getKey()).put(r.getValue()));
    }
    json.put("replacements", list);
    JSONArray drawn = new JSONArray();
    for (Map.Entry<Integer, Integer> e : pixels.entrySet()) {
      drawn.put(new JSONArray().put(e.getKey()).put(e.getValue()));
    }
    json.put("pixels", drawn);
    JSONArray worn = new JSONArray();
    for (String a : accessories) worn.put(a);
    json.put("accessories", worn);
    json.put("accessoryColor", accessoryColor);
    json.put("followsHero", followsHero);
    json.put("blink", blink);
    return json.toString();
  }

  public static TileRecolor fromJson(String text) throws JSONException {
    JSONObject json = new JSONObject(text);
    TileRecolor recolor = new TileRecolor();
    recolor.hue = (float) json.optDouble("hue", 0);
    recolor.saturation = (float) json.optDouble("saturation", 1);
    recolor.brightness = (float) json.optDouble("brightness", 0);
    JSONArray list = json.optJSONArray("replacements");
    for (int i = 0; list != null && i < list.length(); i++) {
      JSONArray pair = list.getJSONArray(i);
      recolor.replacements.put(pair.getInt(0) & 0xffffff, pair.getInt(1) & 0xffffff);
    }
    JSONArray worn = json.optJSONArray("accessories");
    for (int i = 0; worn != null && i < worn.length(); i++) {
      recolor.accessories.add(worn.getString(i));
    }
    recolor.accessoryColor = json.optInt("accessoryColor", recolor.accessoryColor) & 0xffffff;
    recolor.followsHero = json.optBoolean("followsHero", false);
    recolor.blink = json.optInt("blink", BLINK_NONE);
    if (recolor.blink >= 0) recolor.blink &= 0xffffff;
    JSONArray drawn = json.optJSONArray("pixels");
    for (int i = 0; drawn != null && i < drawn.length(); i++) {
      JSONArray pair = drawn.getJSONArray(i);
      recolor.pixels.put(pair.getInt(0), pair.getInt(1));
    }
    return recolor;
  }

  public TileRecolor copy() {
    TileRecolor copy = new TileRecolor();
    copy.hue = hue;
    copy.saturation = saturation;
    copy.brightness = brightness;
    copy.replacements.putAll(replacements);
    copy.pixels.putAll(pixels);
    copy.accessories.addAll(accessories);
    copy.accessoryColor = accessoryColor;
    copy.followsHero = followsHero;
    copy.blink = blink;
    return copy;
  }

  private static boolean isBackground(int p, int background) {
    if ((p >>> 24) < 128) return true;
    return (background >>> 24) >= 128
        && distance2(p, background) <= BACKGROUND_TOLERANCE * BACKGROUND_TOLERANCE;
  }

  static int distance2(int a, int b) {
    int dr = ((a >> 16) & 0xff) - ((b >> 16) & 0xff);
    int dg = ((a >> 8) & 0xff) - ((b >> 8) & 0xff);
    int db = (a & 0xff) - (b & 0xff);
    return dr * dr + dg * dg + db * db;
  }

  private static float clamp(float v) {
    return v < 0f ? 0f : Math.min(v, 1f);
  }

  public static void rgbToHsv(int rgb, float[] hsv) {
    float r = ((rgb >> 16) & 0xff) / 255f;
    float g = ((rgb >> 8) & 0xff) / 255f;
    float b = (rgb & 0xff) / 255f;
    float max = Math.max(r, Math.max(g, b));
    float min = Math.min(r, Math.min(g, b));
    float delta = max - min;
    float h;
    if (delta == 0f) h = 0f;
    else if (max == r) h = 60f * (((g - b) / delta) % 6f);
    else if (max == g) h = 60f * ((b - r) / delta + 2f);
    else h = 60f * ((r - g) / delta + 4f);
    hsv[0] = h < 0f ? h + 360f : h;
    hsv[1] = max == 0f ? 0f : delta / max;
    hsv[2] = max;
  }

  public static int hsvToRgb(float[] hsv) {
    float h = hsv[0], s = hsv[1], v = hsv[2];
    float c = v * s;
    float x = c * (1f - Math.abs((h / 60f) % 2f - 1f));
    float m = v - c;
    float r, g, b;
    if (h < 60f) {
      r = c;
      g = x;
      b = 0f;
    } else if (h < 120f) {
      r = x;
      g = c;
      b = 0f;
    } else if (h < 180f) {
      r = 0f;
      g = c;
      b = x;
    } else if (h < 240f) {
      r = 0f;
      g = x;
      b = c;
    } else if (h < 300f) {
      r = x;
      g = 0f;
      b = c;
    } else {
      r = c;
      g = 0f;
      b = x;
    }
    return Math.round((r + m) * 255f) << 16
        | Math.round((g + m) * 255f) << 8
        | Math.round((b + m) * 255f);
  }
}
