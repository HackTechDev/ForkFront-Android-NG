package com.tbd.forkfront.herolook;

import com.tbd.forkfront.R;
import java.util.List;

/** Ready-made looks of the Cyberpunk world, applied to the colors of any tile. */
final class LookGallery {
  private LookGallery() {}

  static final class Style {
    final int name;
    final int[] palette;
    final String[] accessories;
    final int accessoryColor;
    final boolean blinks;
    final float saturation;
    final float brightness;

    Style(
        int name,
        int[] palette,
        String[] accessories,
        int accessoryColor,
        boolean blinks,
        float saturation,
        float brightness) {
      this.name = name;
      this.palette = palette;
      this.accessories = accessories;
      this.accessoryColor = accessoryColor;
      this.blinks = blinks;
      this.saturation = saturation;
      this.brightness = brightness;
    }

    /** The look for a tile whose main colors are given. */
    TileRecolor apply(List<Integer> colors) {
      TileRecolor look = TileRecolor.fromPalette(colors, palette);
      for (String a : accessories) look.accessories.add(a);
      look.accessoryColor = accessoryColor;
      if (blinks) look.blink = TileRecolor.BLINK_ACCESSORIES;
      look.saturation = saturation;
      look.brightness = brightness;
      return look;
    }
  }

  private static final String VISOR = TileRecolor.VISOR;
  private static final String IMPLANT = TileRecolor.IMPLANT;
  private static final String CREST = TileRecolor.CREST;
  private static final String CAPE = TileRecolor.CAPE;
  private static final String HALO = TileRecolor.HALO;

  static final Style[] STYLES = {
    new Style(
        R.string.look_netrunner,
        new int[] {0x00e5ff, 0x1a237e, 0x8b5cf6, 0x2979ff},
        new String[] {VISOR, IMPLANT},
        0x00e5ff,
        true,
        1f,
        0f),
    new Style(
        R.string.look_street_samurai,
        new int[] {0xff1744, 0x212121, 0xeeeeee, 0xb71c1c},
        new String[] {CREST},
        0xff1744,
        false,
        1f,
        0f),
    new Style(
        R.string.look_corpo,
        new int[] {0x37474f, 0xeceff1, 0x263238, 0xffc400},
        new String[] {VISOR},
        0xffc400,
        false,
        1f,
        0f),
    new Style(
        R.string.look_nomad,
        new int[] {0x8d6e63, 0xff8a00, 0x5d4037, 0xffcc80},
        new String[] {CAPE},
        0x795548,
        false,
        1f,
        0f),
    new Style(
        R.string.look_punk,
        new int[] {0xff2bd6, 0x39ff14, 0x212121, 0xffe600},
        new String[] {CREST},
        0x39ff14,
        false,
        1f,
        0f),
    new Style(
        R.string.look_technomancer,
        new int[] {0x8b5cf6, 0x1de9b6, 0x311b92, 0xe1bee7},
        new String[] {IMPLANT, HALO},
        0x1de9b6,
        true,
        1f,
        0f),
    new Style(
        R.string.look_ghost,
        new int[] {0xeceff1, 0xb0bec5, 0x90a4ae, 0xffffff},
        new String[] {HALO},
        0xb2ebf2,
        false,
        0.4f,
        0.1f),
    new Style(
        R.string.look_biohacker,
        new int[] {0x76ff03, 0x1b5e20, 0xc6ff00, 0x00e676},
        new String[] {IMPLANT},
        0x76ff03,
        true,
        1f,
        0f),
    new Style(
        R.string.look_enforcer,
        new int[] {0x2979ff, 0x0d47a1, 0xeceff1, 0x1a237e},
        new String[] {VISOR},
        0xff1744,
        true,
        1f,
        0f),
    new Style(
        R.string.look_idol,
        new int[] {0xff80ab, 0xff2bd6, 0xffffff, 0x8b5cf6},
        new String[] {HALO},
        0xff2bd6,
        false,
        1f,
        0f),
  };
}
