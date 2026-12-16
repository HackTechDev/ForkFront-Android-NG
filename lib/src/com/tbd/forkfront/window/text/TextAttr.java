package com.tbd.forkfront.window.text;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.ThemeUtils;

public class TextAttr {
  /** Index of NO_COLOR in the palette. */
  public static final int NO_COLOR = 8;

  public static final int ATTR_NONE = (1 << 0);
  public static final int ATTR_BOLD = (1 << 1);
  public static final int ATTR_DIM = (1 << 2);
  public static final int ATTR_ULINE = (1 << 4);
  public static final int ATTR_BLINK = (1 << 5);
  public static final int ATTR_INVERSE = (1 << 7);
  public static final int ATTR_UNDEFINED = (1 << 8);

  private static int[] sDarkPalette;
  private static int[] sLightPalette;

  public static Spanned style(String str, int attr) {
    return style(str, attr, (Context) null);
  }

  public static Spanned style(String str, int attr, Context context) {
    int color = Color.WHITE;
    if (context != null) {
      TypedValue typedValue = new TypedValue();
      if (context.getTheme().resolveAttribute(R.attr.colorOnSurface, typedValue, true)) {
        color = typedValue.data;
      }
    }

    if (attr == 0 || attr == ATTR_NONE || attr == ATTR_UNDEFINED) return style(str, attr, color);

    if ((attr & ATTR_INVERSE) != 0) {
      int inverseColor =
          (context != null)
              ? ThemeUtils.resolveColor(context, R.attr.colorPrimary, R.color.md_theme_primary)
              : 0xFFA8C7FF; // keep a sane dark-theme default for the null-context path
      return style(str, attr, inverseColor);
    }

    if ((attr & ATTR_DIM) != 0) {
      int dimColor =
          (context != null)
              ? ThemeUtils.resolveColor(
                  context, R.attr.colorOnSurfaceVariant, R.color.md_theme_onSurfaceVariant)
              : Color.GRAY;
      return style(str, attr, dimColor);
    }

    if ((attr & ATTR_BLINK) != 0)
      return style(str, attr, 0xFFF88017); // INTENTIONAL: game blink color

    return style(str, attr, color);
  }

  public static Spanned style(String str, int attr, int color, Context context) {
    int finalColor = color;
    if (context != null && color >= 0 && color < 16) {
      int[] palette = getPalette(context);
      finalColor = palette[color];
    }
    return style(str, attr, finalColor);
  }

  public static Spanned style(String str, int attr, int color) {

    Spannable span = new SpannableString(str);

    if ((attr & ATTR_INVERSE) == 0)
      span.setSpan(new ForegroundColorSpan(color), 0, str.length(), 0);
    else {
      // Headers/Inverse: use color (Primary) and force BOLD, no background span
      span.setSpan(new ForegroundColorSpan(color), 0, str.length(), 0);
      span.setSpan(new StyleSpan(Typeface.BOLD), 0, str.length(), 0);
    }

    if ((attr & ATTR_BOLD) != 0) span.setSpan(new StyleSpan(Typeface.BOLD), 0, str.length(), 0);

    if ((attr & ATTR_ULINE) != 0) span.setSpan(new UnderlineSpan(), 0, str.length(), 0);

    return span;
  }

  /** The 16 NetHack colors, for the dark or light theme; index 8 is the default text color. */
  public static int[] getPalette(Context context) {
    Resources res = context.getResources();
    int nightModeFlags = res.getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
    boolean isDark = nightModeFlags == Configuration.UI_MODE_NIGHT_YES;

    // Called for each map tile in ASCII mode, so read the resources only once
    int[] palette = isDark ? sDarkPalette : sLightPalette;
    if (palette == null) {
      palette = res.getIntArray(R.array.nh_palette);
      if (isDark) sDarkPalette = palette;
      else sLightPalette = palette;
    }
    return palette;
  }
}
