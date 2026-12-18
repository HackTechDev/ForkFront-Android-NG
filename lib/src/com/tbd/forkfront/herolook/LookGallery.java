package com.tbd.forkfront.herolook;

import com.tbd.forkfront.R;
import java.util.List;

/** Ready-made looks of the Cyberpunk world, applied to the colors of any tile. */
final class LookGallery {
  private LookGallery() {}

  static final class Style {
    final int name;
    // The name for a woman, where French makes a difference
    final int feminine;
    final int[] palette;
    final String[] accessories;
    final int accessoryColor;
    final boolean blinks;
    final float saturation;
    final float brightness;

    Style(
        int name,
        int feminine,
        int[] palette,
        String[] accessories,
        int accessoryColor,
        boolean blinks,
        float saturation,
        float brightness) {
      this.name = name;
      this.feminine = feminine;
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
        R.string.look_netrunner_f,
        new int[] {0x00e5ff, 0x1a237e, 0x8b5cf6, 0x2979ff},
        new String[] {VISOR, IMPLANT},
        0x00e5ff,
        true,
        1f,
        0f),
    new Style(
        R.string.look_street_samurai,
        R.string.look_street_samurai,
        new int[] {0xff1744, 0x212121, 0xeeeeee, 0xb71c1c},
        new String[] {CREST},
        0xff1744,
        false,
        1f,
        0f),
    new Style(
        R.string.look_corpo,
        R.string.look_corpo,
        new int[] {0x37474f, 0xeceff1, 0x263238, 0xffc400},
        new String[] {VISOR},
        0xffc400,
        false,
        1f,
        0f),
    new Style(
        R.string.look_nomad,
        R.string.look_nomad,
        new int[] {0x8d6e63, 0xff8a00, 0x5d4037, 0xffcc80},
        new String[] {CAPE},
        0x795548,
        false,
        1f,
        0f),
    new Style(
        R.string.look_punk,
        R.string.look_punk,
        new int[] {0xff2bd6, 0x39ff14, 0x212121, 0xffe600},
        new String[] {CREST},
        0x39ff14,
        false,
        1f,
        0f),
    new Style(
        R.string.look_technomancer,
        R.string.look_technomancer_f,
        new int[] {0x8b5cf6, 0x1de9b6, 0x311b92, 0xe1bee7},
        new String[] {IMPLANT, HALO},
        0x1de9b6,
        true,
        1f,
        0f),
    new Style(
        R.string.look_ghost,
        R.string.look_ghost,
        new int[] {0xeceff1, 0xb0bec5, 0x90a4ae, 0xffffff},
        new String[] {HALO},
        0xb2ebf2,
        false,
        0.4f,
        0.1f),
    new Style(
        R.string.look_biohacker,
        R.string.look_biohacker_f,
        new int[] {0x76ff03, 0x1b5e20, 0xc6ff00, 0x00e676},
        new String[] {IMPLANT},
        0x76ff03,
        true,
        1f,
        0f),
    new Style(
        R.string.look_enforcer,
        R.string.look_enforcer,
        new int[] {0x2979ff, 0x0d47a1, 0xeceff1, 0x1a237e},
        new String[] {VISOR},
        0xff1744,
        true,
        1f,
        0f),
    new Style(
        R.string.look_idol,
        R.string.look_idol,
        new int[] {0xff80ab, 0xff2bd6, 0xffffff, 0x8b5cf6},
        new String[] {HALO},
        0xff2bd6,
        false,
        1f,
        0f),
    new Style(
        R.string.look_neon_geisha,
        R.string.look_neon_geisha,
        new int[] {0xff2bd6, 0xffffff, 0x1a237e, 0xff1744},
        new String[] {HALO, IMPLANT},
        0xff80ab,
        false,
        1f,
        0f),
    new Style(
        R.string.look_mercenary,
        R.string.look_mercenary,
        new int[] {0x4e5b31, 0x2e3b2f, 0x8d6e63, 0x212121},
        new String[] {VISOR},
        0xff8a00,
        false,
        1f,
        0f),
    new Style(
        R.string.look_rocker,
        R.string.look_rocker_f,
        new int[] {0x212121, 0xff1744, 0x9e9e9e, 0xeeeeee},
        new String[] {CAPE},
        0xb71c1c,
        false,
        1f,
        0f),
    new Style(
        R.string.look_street_medic,
        R.string.look_street_medic,
        new int[] {0xeeeeee, 0x1de9b6, 0xff1744, 0xb0bec5},
        new String[] {IMPLANT},
        0x1de9b6,
        true,
        1f,
        0f),
    new Style(
        R.string.look_chrome_hacker,
        R.string.look_chrome_hacker_f,
        new int[] {0xb0bec5, 0x00e5ff, 0x78909c, 0xeceff1},
        new String[] {VISOR, HALO},
        0x00e5ff,
        false,
        1f,
        0f),
    new Style(
        R.string.look_yakuza,
        R.string.look_yakuza,
        new int[] {0x212121, 0xeeeeee, 0xffc400, 0xb71c1c},
        new String[] {IMPLANT},
        0xffc400,
        false,
        1f,
        0f),
    new Style(
        R.string.look_pilot,
        R.string.look_pilot,
        new int[] {0xff8a00, 0x263238, 0xeceff1, 0x2979ff},
        new String[] {VISOR},
        0xff8a00,
        false,
        1f,
        0f),
    new Style(
        R.string.look_fallen_angel,
        R.string.look_fallen_angel_f,
        new int[] {0xeeeeee, 0x9e9e9e, 0x311b92, 0xffe600},
        new String[] {HALO, CAPE},
        0x8b5cf6,
        false,
        1f,
        0f),
    new Style(
        R.string.look_alley_gang,
        R.string.look_alley_gang,
        new int[] {0xff8a00, 0x212121, 0x39ff14, 0x5d4037},
        new String[] {CREST},
        0xff8a00,
        false,
        1f,
        0f),
    new Style(
        R.string.look_android,
        R.string.look_android,
        new int[] {0xeceff1, 0x00e5ff, 0x90a4ae, 0x2979ff},
        new String[] {VISOR, IMPLANT},
        0x00e5ff,
        true,
        0.8f,
        0f),
  };
}
