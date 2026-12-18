package com.tbd.forkfront.herolook;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class TileRecolorTest {
  private static final int BLACK = 0xff000000;
  private static final int RED = 0xffff0000;
  private static final int DARKER_RED = 0xffd00000;
  private static final int WHITE = 0xffffffff;

  @Test
  public void identityKeepsThePixels() {
    int[] pixels = {BLACK, RED, WHITE};
    assertArrayEquals(pixels, new TileRecolor().apply(pixels));
  }

  @Test
  public void hsvRoundTrip() {
    float[] hsv = new float[3];
    for (int rgb : new int[] {0x123456, 0xff8000, 0x00e5ff, 0x808080, 0xffffff, 0}) {
      TileRecolor.rgbToHsv(rgb, hsv);
      assertTrue(TileRecolor.distance2(rgb, TileRecolor.hsvToRgb(hsv)) <= 3);
    }
  }

  @Test
  public void replacingKeepsTheShadingAndTheBackground() {
    TileRecolor recolor = new TileRecolor();
    recolor.replacements.put(0xff0000, 0x0000ff);
    int[] out = recolor.apply(new int[] {BLACK, RED, DARKER_RED, WHITE});
    assertEquals(BLACK, out[0]);
    assertEquals(0xff0000ff, out[1]);
    // Darker red becomes darker blue
    assertTrue(TileRecolor.distance2(out[2], 0x0000d0) <= 3);
    assertEquals(0xff, out[2] >>> 24);
    assertEquals(WHITE, out[3]);
  }

  @Test
  public void hueTurnsEveryColorButTheBackground() {
    TileRecolor recolor = new TileRecolor();
    recolor.hue = 120f;
    int[] out = recolor.apply(new int[] {BLACK, RED});
    assertEquals(BLACK, out[0]);
    assertEquals(0xff00ff00, out[1]);
  }

  @Test
  public void transparentPixelsStay() {
    TileRecolor recolor = new TileRecolor();
    recolor.brightness = 1f;
    int[] out = recolor.apply(new int[] {0x00000000, 0x40ff0000, RED});
    assertEquals(0x40ff0000, out[1]);
    assertEquals(WHITE, out[2]);
  }

  @Test
  public void colorsOfSkipsTheBackgroundAndSortsByCount() {
    List<Integer> colors =
        TileRecolor.colorsOf(new int[] {BLACK, BLACK, WHITE, WHITE, RED, RED, RED, BLACK}, 8);
    assertEquals(2, colors.size());
    assertEquals(0xff0000, (int) colors.get(0));
    assertEquals(0xffffff, (int) colors.get(1));
  }

  @Test
  public void paletteKeepsOutlinesAndSkin() {
    java.util.List<Integer> colors =
        java.util.Arrays.asList(0x000000, 0xffb090, 0xffff00, 0xc05000);
    TileRecolor recolor = TileRecolor.fromPalette(colors, new int[] {0x00e5ff, 0xff2bd6});
    assertEquals(2, recolor.replacements.size());
    assertEquals(Integer.valueOf(0x00e5ff), recolor.replacements.get(0xffff00));
    assertEquals(Integer.valueOf(0xff2bd6), recolor.replacements.get(0xc05000));
  }

  @Test
  public void colorAtFindsTheNearestColor() {
    int[] pixels = {BLACK, 0xfff00000, 0xff123456};
    java.util.List<Integer> colors = java.util.Arrays.asList(0xff0000);
    assertEquals(-1, TileRecolor.colorAt(pixels, 0, colors));
    assertEquals(0xff0000, TileRecolor.colorAt(pixels, 1, colors));
    assertEquals(0x123456, TileRecolor.colorAt(pixels, 2, colors));
  }

  @Test
  public void drawnPixelsGoOverTheRest() {
    TileRecolor recolor = new TileRecolor();
    recolor.hue = 120f;
    recolor.pixels.put(0, WHITE);
    recolor.pixels.put(1, BLACK);
    int[] out = recolor.apply(new int[] {BLACK, RED, RED});
    assertEquals(WHITE, out[0]);
    assertEquals(BLACK, out[1]);
    assertTrue(TileRecolor.distance2(out[2], 0x00ff00) <= 3);
  }

  @Test
  public void withoutBackgroundKeepsDrawnPixels() {
    TileRecolor recolor = new TileRecolor();
    recolor.pixels.put(1, WHITE);
    int[] out = recolor.applyWithoutBackground(new int[] {BLACK, BLACK, RED});
    assertEquals(0, out[0]);
    assertEquals(WHITE, out[1]);
    assertEquals(RED, out[2]);
  }

  /** A 16 by 16 tile with a red figure in columns 6 to 9, rows 4 to 15. */
  private static int[] figure() {
    int[] pixels = new int[256];
    java.util.Arrays.fill(pixels, BLACK);
    for (int y = 4; y < 16; y++) for (int x = 6; x < 10; x++) pixels[y * 16 + x] = RED;
    return pixels;
  }

  @Test
  public void crestGoesAboveTheHead() {
    TileRecolor recolor = new TileRecolor();
    recolor.accessories.add(TileRecolor.CREST);
    int[] out = recolor.apply(figure());
    assertEquals(0xff00e5ff, out[2 * 16 + 7]);
    assertEquals(BLACK, out[2 * 16 + 2]);
  }

  @Test
  public void capeStaysBehindTheFigure() {
    TileRecolor recolor = new TileRecolor();
    recolor.accessories.add(TileRecolor.CAPE);
    int[] out = recolor.apply(figure());
    assertEquals(RED, out[10 * 16 + 7]);
    assertTrue(out[10 * 16 + 4] != BLACK);
    assertEquals(BLACK, out[1 * 16 + 4]);
  }

  @Test
  public void haloSurroundsTheFigure() {
    TileRecolor recolor = new TileRecolor();
    recolor.accessories.add(TileRecolor.HALO);
    int[] out = recolor.apply(figure());
    assertTrue(out[8 * 16 + 5] != BLACK);
    assertEquals(RED, out[8 * 16 + 6]);
    assertEquals(BLACK, out[8 * 16 + 2]);
  }

  @Test
  public void blinkingColorIsDimmedInTheSecondPicture() {
    TileRecolor recolor = new TileRecolor();
    recolor.blink = 0xff0000;
    assertTrue(recolor.blinks());
    int[] first = recolor.apply(new int[] {BLACK, RED, WHITE}, 0);
    int[] second = recolor.apply(new int[] {BLACK, RED, WHITE}, 1);
    assertEquals(RED, first[1]);
    assertTrue(TileRecolor.distance2(second[1], 0x660000) <= 3);
    assertEquals(WHITE, second[2]);
  }
}
