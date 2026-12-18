package com.tbd.forkfront.herolook;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class LookGalleryTest {
  private static final List<Integer> COLORS = Arrays.asList(0x000000, 0xffb090, 0xffff00, 0xc05000);

  @Test
  public void everyStyleChangesTheTileButKeepsOutlinesAndSkin() {
    for (LookGallery.Style style : LookGallery.STYLES) {
      TileRecolor look = style.apply(COLORS);
      assertFalse(look.isIdentity());
      assertFalse(look.replacements.containsKey(0x000000));
      assertFalse(look.replacements.containsKey(0xffb090));
      assertEquals(2, look.replacements.size());
    }
  }

  @Test
  public void blinkingStylesHaveAccessories() {
    for (LookGallery.Style style : LookGallery.STYLES) {
      TileRecolor look = style.apply(COLORS);
      if (look.blink == TileRecolor.BLINK_ACCESSORIES) assertTrue(look.blinks());
    }
  }

  @Test
  public void twentyStylesWithBothNames() {
    assertEquals(20, LookGallery.STYLES.length);
    for (LookGallery.Style style : LookGallery.STYLES) {
      assertTrue(style.name != 0 && style.feminine != 0);
    }
  }
}
