package com.tbd.forkfront.widgets;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.widget.LinearLayout;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.AutoFitTextView;
import com.tbd.forkfront.ui.ThemeUtils;
import com.tbd.forkfront.window.message.NHW_Status;
import com.tbd.forkfront.window.message.StatusConditions;
import com.tbd.forkfront.window.text.TextAttr;
import java.util.HashMap;
import java.util.Map;

public class StatusWidget extends ControlWidget implements NHW_Status.StatusUpdateListener {
  private static final int ROW_COUNT = 3;

  /**
   * Row that ends with the badges: hunger, encumbrance and conditions. The one of the attributes,
   * the shortest: a row of their own would not fit in the height of the widget.
   */
  private static final int BADGE_ROW = 1;

  /** Conditions that kill if nothing is done (bit numbers of BL_MASK_* in botl.h). */
  private static final long DEADLY =
      (1L << 7) | (1L << 13) | (1L << 18) | (1L << 20) | (1L << 21) | (1L << 24);

  /** Conditions that hinder: blind, confused, hallucinating, paralysed, asleep... */
  private static final long HINDERING =
      (1L << 1)
          | (1L << 3)
          | (1L << 9)
          | (1L << 10)
          | (1L << 11)
          | (1L << 15)
          | (1L << 17)
          | (1L << 22)
          | (1L << 26)
          | (1L << 27)
          | (1L << 28);

  private static final int BAR_COUNT = 2;

  private NHW_Status mStatusWindow;
  private AutoFitTextView[] mViews;
  private StatBarView mHealthBar;
  private StatBarView mPowerBar;
  private SpannableStringBuilder[] mRows;
  private Map<Integer, NHW_Status.StatusField> mFieldCache;
  private long mConditionMask;
  private long[] mConditionColorMasks;
  private boolean mNeedsRender;

  public StatusWidget(Context context, NHW_Status statusWindow) {
    super(context, createStatusView(context), "status");
    android.util.Log.d("StatusWidget", "Constructor called");
    mStatusWindow = statusWindow;
    mFieldCache = new HashMap<>();
    mConditionColorMasks = new long[20];
    mRows = new SpannableStringBuilder[ROW_COUNT];
    for (int i = 0; i < ROW_COUNT; i++) {
      mRows[i] = new SpannableStringBuilder();
    }

    // Initialize view references directly
    mViews = new AutoFitTextView[ROW_COUNT];
    LinearLayout container = (LinearLayout) getContentView();
    mHealthBar = (StatBarView) container.getChildAt(0);
    mPowerBar = (StatBarView) container.getChildAt(1);
    for (int i = 0; i < ROW_COUNT; i++) {
      mViews[i] = (AutoFitTextView) container.getChildAt(i + BAR_COUNT);
    }
    // Many badges must not push the hit points out of the widget
    mViews[BADGE_ROW].setMaxLines(1);
    mViews[BADGE_ROW].setEllipsize(android.text.TextUtils.TruncateAt.END);
    // Keep the background behind the text only, to show more of the map
    container.getLayoutParams().height = LayoutParams.WRAP_CONTENT;
    android.util.Log.d(
        "StatusWidget", "Views initialized: view0=" + mViews[0] + ", view1=" + mViews[1]);

    // Register as listener
    statusWindow.addListener(this);
    android.util.Log.d("StatusWidget", "Registered as listener");
  }

  private static LinearLayout createStatusView(Context context) {
    LinearLayout container = new LinearLayout(context);
    container.setOrientation(LinearLayout.VERTICAL);
    container.setLayoutParams(
        new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    // First, so that they stay visible if the widget is too small for all its rows
    StatBarView healthBar = new StatBarView(context, 5);
    healthBar.setVisibility(GONE);
    container.addView(healthBar);

    StatBarView powerBar = new StatBarView(context, 3);
    powerBar.setVisibility(GONE);
    LinearLayout.LayoutParams powerParams =
        new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    powerParams.topMargin = Math.round(2 * context.getResources().getDisplayMetrics().density);
    container.addView(powerBar, powerParams);

    int color = ThemeUtils.resolveColor(context, R.attr.colorOnSurface, R.color.md_theme_onSurface);

    for (int i = 0; i < ROW_COUNT; i++) {
      AutoFitTextView line = new AutoFitTextView(context);
      line.setTextColor(color);
      line.setTextSize(15);
      line.setLayoutParams(
          new LinearLayout.LayoutParams(
              LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
      container.addView(line);
    }

    return container;
  }

  // StatusUpdateListener implementation

  @Override
  public void onFieldUpdated(int fieldIdx, NHW_Status.StatusField field) {
    mFieldCache.put(fieldIdx, field);
    mNeedsRender = true;
  }

  @Override
  public void onConditionsUpdated(long mask, long[] colorMasks) {
    mConditionMask = mask;
    System.arraycopy(
        colorMasks,
        0,
        mConditionColorMasks,
        0,
        Math.min(colorMasks.length, mConditionColorMasks.length));
    mNeedsRender = true;
  }

  @Override
  public void onFlush() {
    if (mNeedsRender) {
      render();
      mNeedsRender = false;
    }
  }

  @Override
  public void onReset() {
    mNeedsRender = true;
    render();
  }

  @Override
  public void setFontSize(int size) {
    super.setFontSize(size);
    if (mViews != null) {
      for (AutoFitTextView v : mViews) {
        if (v != null) {
          v.setBaseTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, size);
        }
      }
    }
  }

  @Override
  public void setWidgetData(WidgetData data) {
    super.setWidgetData(data);
    setFontSize(data.fontSize);
  }

  private void render() {
    if (mViews == null) return;
    for (int i = 0; i < ROW_COUNT; i++) {
      if (mViews[i] == null) return;
    }

    for (int i = 0; i < ROW_COUNT; i++) {
      mRows[i] = new SpannableStringBuilder();
    }

    buildRow1();
    buildRow2();
    buildRow3();
    updateBars();

    for (int i = 0; i < ROW_COUNT; i++) {
      mViews[i].setText(mRows[i]);
      mViews[i].requestLayout();
    }
  }

  private void updateBars() {
    NHW_Status.StatusField hp = mFieldCache.get(NHW_Status.BL_HP);
    // Same color as the hit points in the text, set by the hilite_status options
    int hpColor = hp != null ? nhColorToRGB(hp.color & 0xFF) : 0;
    updateBar(mHealthBar, "healthBar", NHW_Status.BL_HP, NHW_Status.BL_HPMAX, hpColor);
    int powerColor = ContextCompat.getColor(getContext(), R.color.nh_power_bar);
    updateBar(mPowerBar, "powerBar", NHW_Status.BL_ENE, NHW_Status.BL_ENEMAX, powerColor);
  }

  private void updateBar(StatBarView bar, String prefKey, int field, int maxField, int color) {
    NHW_Status.StatusField value = mFieldCache.get(field);
    NHW_Status.StatusField max = mFieldCache.get(maxField);
    boolean show =
        value != null
            && value.enabled
            && max != null
            && max.enabled
            && PreferenceManager.getDefaultSharedPreferences(getContext())
                .getBoolean(prefKey, true);
    if (show) {
      try {
        bar.setValue(
            Integer.parseInt(value.value.trim()), Integer.parseInt(max.value.trim()), color);
      } catch (NumberFormatException e) {
        show = false;
      }
    }
    bar.setVisibility(show ? VISIBLE : GONE);
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    // The settings may have changed
    if (hasFocus) updateBars();
  }

  private void buildRow1() {
    NHW_Status.StatusField title = mFieldCache.get(NHW_Status.BL_TITLE);
    if (title != null && title.enabled && !title.value.isEmpty()) {
      appendTitle(title);
    }

    NHW_Status.StatusField align = mFieldCache.get(NHW_Status.BL_ALIGN);
    if (align != null && align.enabled && !align.value.isEmpty()) {
      appendField(0, align.value + " ", align.color);
    }

    NHW_Status.StatusField score = mFieldCache.get(NHW_Status.BL_SCORE);
    if (score != null && score.enabled && !score.value.isEmpty()) {
      appendLabeled(0, label(R.string.status_score), score.value, score.color);
    }
  }

  private void buildRow2() {
    appendStat(1, NHW_Status.BL_STR, label(R.string.status_str));
    appendStat(1, NHW_Status.BL_DX, label(R.string.status_dex));
    appendStat(1, NHW_Status.BL_CO, label(R.string.status_con));
    appendStat(1, NHW_Status.BL_IN, label(R.string.status_int));
    appendStat(1, NHW_Status.BL_WI, label(R.string.status_wis));
    appendStat(1, NHW_Status.BL_CH, label(R.string.status_cha));
  }

  private void buildRow3() {
    NHW_Status.StatusField levelDesc = mFieldCache.get(NHW_Status.BL_LEVELDESC);
    if (levelDesc != null && levelDesc.enabled && !levelDesc.value.isEmpty()) {
      appendField(2, levelDesc.value + " ", levelDesc.color);
    }

    NHW_Status.StatusField gold = mFieldCache.get(NHW_Status.BL_GOLD);
    if (gold != null && gold.enabled && !gold.value.isEmpty()) {
      appendLabeled(2, "$:", gold.value + " ", gold.color);
    }

    NHW_Status.StatusField hp = mFieldCache.get(NHW_Status.BL_HP);
    NHW_Status.StatusField hpmax = mFieldCache.get(NHW_Status.BL_HPMAX);
    if (hp != null && hp.enabled && hpmax != null && hpmax.enabled) {
      appendLabeled(2, label(R.string.status_hp), hp.value + "(" + hpmax.value + ") ", hp.color);
    }

    NHW_Status.StatusField ene = mFieldCache.get(NHW_Status.BL_ENE);
    NHW_Status.StatusField enemax = mFieldCache.get(NHW_Status.BL_ENEMAX);
    if (ene != null && ene.enabled && enemax != null && enemax.enabled) {
      appendLabeled(2, label(R.string.status_pw), ene.value + "(" + enemax.value + ") ", ene.color);
    }

    NHW_Status.StatusField ac = mFieldCache.get(NHW_Status.BL_AC);
    if (ac != null && ac.enabled) {
      appendLabeled(2, label(R.string.status_ac), ac.value + " ", ac.color);
    }

    NHW_Status.StatusField xp = mFieldCache.get(NHW_Status.BL_XP);
    if (xp != null && xp.enabled) {
      String xpText = xp.value;

      NHW_Status.StatusField exp = mFieldCache.get(NHW_Status.BL_EXP);
      if (exp != null && exp.enabled && !exp.value.isEmpty()) {
        xpText += "/" + exp.value;
      }

      appendLabeled(2, label(R.string.status_xp), xpText + " ", xp.color);
    }

    NHW_Status.StatusField time = mFieldCache.get(NHW_Status.BL_TIME);
    if (time != null && time.enabled && !time.value.isEmpty()) {
      appendLabeled(2, label(R.string.status_time), time.value + " ", time.color);
    }

    NHW_Status.StatusField hunger = mFieldCache.get(NHW_Status.BL_HUNGER);
    if (hunger != null && hunger.enabled && !hunger.value.trim().isEmpty()) {
      appendBadge(hunger.value.trim(), hunger.color, R.color.nh_badge_warning);
    }

    NHW_Status.StatusField cap = mFieldCache.get(NHW_Status.BL_CAP);
    if (cap != null && cap.enabled && !cap.value.trim().isEmpty()) {
      appendBadge(cap.value.trim(), cap.color, R.color.nh_badge_warning);
    }

    appendConditions();
  }

  /** A badge in the colour chosen by the hilite_status options, or else in {@code defaultColor}. */
  private void appendBadge(String text, int nhColor, int defaultColor) {
    int color =
        (nhColor & 0xFF) != TextAttr.NO_COLOR
            ? nhColorToRGB(nhColor & 0xFF)
            : ContextCompat.getColor(getContext(), defaultColor);
    SpannableStringBuilder row = mRows[BADGE_ROW];
    int start = row.length();
    row.append(text);
    row.setSpan(
        new BadgeSpan(color, getResources().getDisplayMetrics().density), start, row.length(), 0);
  }

  private void appendStat(int row, int fieldIdx, String prefix) {
    NHW_Status.StatusField field = mFieldCache.get(fieldIdx);
    if (field != null && field.enabled && !field.value.isEmpty()) {
      appendLabeled(row, prefix, field.value + " ", field.color);
    }
  }

  private void appendTitle(NHW_Status.StatusField title) {
    int color = ThemeUtils.accent(getContext(), R.color.nh_status_title, R.attr.nhTertiary);
    // Keep the color chosen by the player's hilite_status options, if any
    if (Color.alpha(color) == 0 || (title.color & 0xFF) != TextAttr.NO_COLOR) {
      appendField(0, title.value + " ", title.color);
    } else {
      mRows[0].append(TextAttr.style(title.value + " ", (title.color >> 8) & 0xFF, color));
    }
  }

  private void appendLabeled(int row, String label, String value, int color) {
    int labelColor = ThemeUtils.accent(getContext(), R.color.nh_status_label, R.attr.nhPrimary);
    if (Color.alpha(labelColor) == 0) {
      appendField(row, label + value, color);
    } else {
      mRows[row].append(TextAttr.style(label, TextAttr.ATTR_NONE, labelColor));
      appendField(row, value, color);
    }
  }

  private void appendField(int row, String text, int color) {
    int attr = (color >> 8) & 0xFF;
    int nhColor = color & 0xFF;
    int rgbColor = nhColorToRGB(nhColor);
    mRows[row].append(TextAttr.style(text, attr, rgbColor));
  }

  private void appendConditions() {
    // Display active conditions from bitmask, the deadly ones first
    String[] names = StatusConditions.names(getResources());
    for (int pass = 0; pass < 3; pass++) {
      for (int i = 0; i < names.length; i++) {
        long bit = 1L << i;
        if ((mConditionMask & bit) == 0) continue;
        int level = (DEADLY & bit) != 0 ? 0 : (HINDERING & bit) != 0 ? 1 : 2;
        if (level != pass) continue;
        int fallback =
            level == 0
                ? R.color.nh_badge_deadly
                : level == 1 ? R.color.nh_badge_warning : R.color.nh_badge_info;
        appendBadge(names[i], findConditionColor(bit), fallback);
      }
    }
  }

  private int findConditionColor(long conditionBit) {
    // Check colormasks to find the color for this condition
    for (int i = 0; i < mConditionColorMasks.length; i++) {
      if ((mConditionColorMasks[i] & conditionBit) != 0) {
        return i;
      }
    }
    return TextAttr.NO_COLOR;
  }

  private int nhColorToRGB(int nhColor) {
    int[] palette = TextAttr.getPalette(getContext());
    if (nhColor >= 0 && nhColor < palette.length) {
      return palette[nhColor];
    }
    return 0xFF000000; // Default to black
  }

  @Override
  protected void onDetachedFromWindow() {
    super.onDetachedFromWindow();
    if (mStatusWindow != null) {
      mStatusWindow.removeListener(this);
    }
  }

  private String label(int resId) {
    return getResources().getString(resId);
  }
}
