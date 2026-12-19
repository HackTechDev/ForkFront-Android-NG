package com.tbd.forkfront.window.message;

import android.content.SharedPreferences;
import android.text.SpannableStringBuilder;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.tbd.forkfront.R;
import com.tbd.forkfront.engine.NetHackIO;
import com.tbd.forkfront.input.Input;
import com.tbd.forkfront.input.KeyEventResult;
import com.tbd.forkfront.ui.AutoFitTextView;
import com.tbd.forkfront.ui.ThemeUtils;
import com.tbd.forkfront.widgets.LowHealthView;
import com.tbd.forkfront.window.NH_Window;
import com.tbd.forkfront.window.text.TextAttr;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class NHW_Status implements NH_Window {
  // Listener interface for status updates
  public interface StatusUpdateListener {
    void onFieldUpdated(int fieldIdx, StatusField field);

    void onConditionsUpdated(long mask, long[] colorMasks);

    void onFlush();

    void onReset();
  }

  // Field-based status storage
  private Map<Integer, StatusField> mFields;
  private long mConditionMask;
  private long[] mConditionColorMasks;
  private List<StatusUpdateListener> mListeners;

  private NetHackIO mIO;
  private UI mUI;
  private boolean mIsVisible;
  private int mWid;

  // Status field container - made public for listener access
  public static class StatusField {
    public boolean enabled;
    public String name;
    public String value;
    public int color;

    /**
     * For the hunger, the state of the engine (0 satiated, 1 not hungry, 2 hungry, 3 weak, 4
     * fainting...); for the load, 0 unencumbered to 5 overloaded.
     */
    public int level;

    StatusField(String name) {
      this.name = name;
      this.enabled = false;
      this.value = "";
      this.color = 0;
    }

    // Copy constructor for immutable snapshots
    StatusField(StatusField other) {
      this.enabled = other.enabled;
      this.name = other.name;
      this.value = other.value;
      this.color = other.color;
      this.level = other.level;
    }
  }

  // Field indices (from botl.h)
  public static final int BL_TITLE = 0;
  public static final int BL_STR = 1;
  public static final int BL_DX = 2;
  public static final int BL_CO = 3;
  public static final int BL_IN = 4;
  public static final int BL_WI = 5;
  public static final int BL_CH = 6;
  public static final int BL_ALIGN = 7;
  public static final int BL_SCORE = 8;
  public static final int BL_CAP = 9;
  public static final int BL_GOLD = 10;
  public static final int BL_ENE = 11;
  public static final int BL_ENEMAX = 12;
  public static final int BL_XP = 13;
  public static final int BL_AC = 14;
  public static final int BL_HD = 15;
  public static final int BL_TIME = 16;
  public static final int BL_HUNGER = 17;
  public static final int BL_HP = 18;
  public static final int BL_HPMAX = 19;
  public static final int BL_LEVELDESC = 20;
  public static final int BL_EXP = 21;
  public static final int BL_CONDITION = 22;
  public static final int BL_FLUSH = -1;
  public static final int BL_RESET = -2;

  public NHW_Status(AppCompatActivity context, NetHackIO io) {
    mIO = io;
    mFields = new HashMap<>();
    mConditionMask = 0;
    mConditionColorMasks = new long[20]; // BL_ATTCLR_MAX
    mListeners = new ArrayList<>();
    setContext(context);
  }

  public void addListener(StatusUpdateListener listener) {
    if (!mListeners.contains(listener)) {
      mListeners.add(listener);
      // Send current state snapshot to new listener
      for (Map.Entry<Integer, StatusField> entry : mFields.entrySet()) {
        listener.onFieldUpdated(entry.getKey(), new StatusField(entry.getValue()));
      }
      listener.onConditionsUpdated(mConditionMask, mConditionColorMasks.clone());
      // Trigger render with current data
      listener.onFlush();
    }
  }

  public void removeListener(StatusUpdateListener listener) {
    mListeners.remove(listener);
  }

  public Map<Integer, StatusField> getFields() {
    return new HashMap<>(mFields);
  }

  public long getConditionMask() {
    return mConditionMask;
  }

  public long[] getConditionColorMasks() {
    return mConditionColorMasks.clone();
  }

  @Override
  public String getTitle() {
    return "NHW_Status";
  }

  @Override
  public void setContext(AppCompatActivity context) {
    mUI = new UI(context);
    if (mIsVisible) mUI.showInternal();
    else mUI.hideInternal();
    mUI.updateLowHealth();
  }

  @Override
  public void show(boolean bBlocking) {
    mIsVisible = true;
    mUI.showInternal();
    if (bBlocking) {
      // unblock immediately
      mIO.sendKeyCmd(' ');
    }
  }

  @Override
  public void destroy() {
    hide();
  }

  public void hide() {
    mIsVisible = false;
    mUI.hideInternal();
  }

  public void setId(int wid) {
    mWid = wid;
  }

  @Override
  public int id() {
    return mWid;
  }

  @Override
  public void clear() {
    mFields.clear();
    mConditionMask = 0;
    mUI.hideInternal();
    mUI.updateLowHealth();
  }

  // Field-based status methods (called from JNI)

  public void statusInit() {
    // Initialize field storage
    mFields.clear();
    mConditionMask = 0;
    notifyReset();
  }

  public void statusEnableField(int fieldIdx, String name, String fmt, boolean enable) {
    if (fieldIdx < 0 || fieldIdx == BL_CONDITION) {
      return; // BL_CONDITION handled separately
    }

    StatusField field = mFields.get(fieldIdx);
    if (field == null) {
      field = new StatusField(name);
      mFields.put(fieldIdx, field);
    }
    field.enabled = enable;
    field.name = name;
  }

  public void statusUpdate(
      int fieldIdx,
      String value,
      long conditionMask,
      int chg,
      int percent,
      int color,
      long[] colormasks) {
    // Handle special field indices
    if (fieldIdx == BL_FLUSH) {
      mUI.render();
      notifyFlush();
      return;
    }

    if (fieldIdx == BL_RESET) {
      mUI.forceRedraw();
      notifyReset();
      return;
    }

    // Handle BL_CONDITION specially (it's a bitmask, not a string)
    if (fieldIdx == BL_CONDITION) {
      mConditionMask = conditionMask;
      if (colormasks != null) {
        System.arraycopy(
            colormasks,
            0,
            mConditionColorMasks,
            0,
            Math.min(colormasks.length, mConditionColorMasks.length));
      }
      notifyConditionsUpdated();
      return;
    }

    // Regular field update
    StatusField field = mFields.get(fieldIdx);
    if (field == null) {
      field = new StatusField("Field" + fieldIdx);
      mFields.put(fieldIdx, field);
    }

    // Handle BL_GOLD special format ($:123) - strip the "$:" prefix
    if (fieldIdx == BL_GOLD && value != null && value.startsWith("$:")) {
      field.value = value.substring(2);
    } else {
      field.value = value != null ? value : "";
    }

    field.color = color;
    field.level = percent;
    notifyFieldUpdated(fieldIdx, field);
  }

  private void notifyFieldUpdated(int fieldIdx, StatusField field) {
    StatusField copy = new StatusField(field);
    for (StatusUpdateListener listener : mListeners) {
      listener.onFieldUpdated(fieldIdx, copy);
    }
  }

  private void notifyConditionsUpdated() {
    long maskCopy = mConditionMask;
    long[] colorsCopy = mConditionColorMasks.clone();
    for (StatusUpdateListener listener : mListeners) {
      listener.onConditionsUpdated(maskCopy, colorsCopy);
    }
  }

  private void notifyFlush() {
    for (StatusUpdateListener listener : mListeners) {
      listener.onFlush();
    }
  }

  private void notifyReset() {
    for (StatusUpdateListener listener : mListeners) {
      listener.onReset();
    }
  }

  public void statusFinish() {
    mFields.clear();
    mUI.updateLowHealth();
  }

  // Legacy NH_Window interface - not used in field-based mode

  @Override
  public void printString(int attr, String str, int append, int color) {
    // Not used in field-based status mode
  }

  public void redraw() {
    mUI.render();
  }

  @Override
  public void setCursorPos(int x, int y) {}

  @Override
  public boolean isVisible() {
    return mIsVisible;
  }

  @Override
  public boolean handleGamepadKey(android.view.KeyEvent ev) {
    return false;
  }

  @Override
  public boolean handleGamepadMotion(android.view.MotionEvent ev) {
    return false;
  }

  @Override
  public KeyEventResult handleKeyDown(
      char ch, int nhKey, int keyCode, Set<Input.Modifier> modifiers, int repeatCount) {
    return KeyEventResult.IGNORED;
  }

  public float getHeight() {
    return mUI.getHeight();
  }

  @Override
  public void preferencesUpdated(SharedPreferences prefs) {}

  private class UI {
    private AutoFitTextView[] mViews;
    private SpannableStringBuilder[] mRows;
    private final LowHealthView mLowHealth;

    public UI(AppCompatActivity context) {
      mViews = new AutoFitTextView[2];
      mViews[0] = (AutoFitTextView) context.findViewById(R.id.nh_stat0);
      mViews[1] = (AutoFitTextView) context.findViewById(R.id.nh_stat1);
      mRows = new SpannableStringBuilder[2];
      mRows[0] = new SpannableStringBuilder();
      mRows[1] = new SpannableStringBuilder();
      mLowHealth = context.findViewById(R.id.low_health);

      // Set text color theme-aware
      int color =
          ThemeUtils.resolveColor(context, R.attr.colorOnSurface, R.color.md_theme_onSurface);
      mViews[0].setTextColor(color);
      mViews[1].setTextColor(color);
    }

    public void showInternal() {
      mViews[0].setVisibility(View.VISIBLE);
      mViews[1].setVisibility(View.VISIBLE);
    }

    public void hideInternal() {
      mViews[0].setVisibility(View.GONE);
      mViews[1].setVisibility(View.GONE);
    }

    public void render() {
      mRows[0] = new SpannableStringBuilder();
      mRows[1] = new SpannableStringBuilder();

      buildRow1();
      buildRow2();

      mViews[0].setText(mRows[0]);
      mViews[1].setText(mRows[1]);

      mViews[0].requestLayout();
      mViews[1].requestLayout();

      updateLowHealth();
    }

    void updateLowHealth() {
      StatusField hp = mFields.get(BL_HP);
      StatusField hpmax = mFields.get(BL_HPMAX);
      if (hp != null && hp.enabled && hpmax != null && hpmax.enabled) {
        try {
          mLowHealth.setHealth(
              Integer.parseInt(hp.value.trim()), Integer.parseInt(hpmax.value.trim()));
          return;
        } catch (NumberFormatException e) {
          // Not received yet
        }
      }
      mLowHealth.reset();
    }

    private void buildRow1() {
      StatusField title = mFields.get(BL_TITLE);
      if (title != null && title.enabled && !title.value.isEmpty()) {
        appendField(0, title.value + " ", title.color);
      }

      appendStat(0, BL_STR, label(R.string.status_str));
      appendStat(0, BL_DX, label(R.string.status_dex));
      appendStat(0, BL_CO, label(R.string.status_con));
      appendStat(0, BL_IN, label(R.string.status_int));
      appendStat(0, BL_WI, label(R.string.status_wis));
      appendStat(0, BL_CH, label(R.string.status_cha));

      StatusField align = mFields.get(BL_ALIGN);
      if (align != null && align.enabled) {
        appendField(0, align.value + " ", align.color);
      }

      StatusField score = mFields.get(BL_SCORE);
      if (score != null && score.enabled) {
        appendField(0, label(R.string.status_score) + score.value + " ", score.color);
      }
    }

    private void buildRow2() {
      StatusField dlvl = mFields.get(BL_LEVELDESC);
      if (dlvl != null && dlvl.enabled) {
        appendField(1, dlvl.value + " ", dlvl.color);
      }

      StatusField gold = mFields.get(BL_GOLD);
      if (gold != null && gold.enabled) {
        appendField(1, "$:" + gold.value + " ", gold.color);
      }

      StatusField hp = mFields.get(BL_HP);
      StatusField hpmax = mFields.get(BL_HPMAX);
      if (hp != null && hp.enabled && hpmax != null && hpmax.enabled) {
        appendField(1, label(R.string.status_hp) + hp.value + "(" + hpmax.value + ") ", hp.color);
      }

      StatusField pw = mFields.get(BL_ENE);
      StatusField pwmax = mFields.get(BL_ENEMAX);
      if (pw != null && pw.enabled && pwmax != null && pwmax.enabled) {
        appendField(1, label(R.string.status_pw) + pw.value + "(" + pwmax.value + ") ", pw.color);
      }

      StatusField ac = mFields.get(BL_AC);
      if (ac != null && ac.enabled) {
        appendField(1, label(R.string.status_ac) + ac.value + " ", ac.color);
      }

      StatusField exp = mFields.get(BL_EXP);
      StatusField xp = mFields.get(BL_XP);
      if (exp != null && exp.enabled) {
        String xpVal = xp != null && xp.enabled ? "/" + xp.value : "";
        appendField(1, label(R.string.status_xp) + exp.value + xpVal + " ", exp.color);
      }

      StatusField time = mFields.get(BL_TIME);
      if (time != null && time.enabled) {
        appendField(1, label(R.string.status_time) + time.value + " ", time.color);
      }

      StatusField hunger = mFields.get(BL_HUNGER);
      if (hunger != null && hunger.enabled && !hunger.value.isEmpty()) {
        appendField(1, hunger.value + " ", hunger.color);
      }

      String[] names = StatusConditions.names(mViews[0].getResources());
      for (int i = 0; i < names.length; i++) {
        long bit = 1L << i;
        if ((mConditionMask & bit) != 0) {
          appendField(1, names[i] + " ", conditionColor(bit));
        }
      }
    }

    /** Color whose mask includes this condition, or -1 for the default text color. */
    private int conditionColor(long bit) {
      for (int i = 0; i < 16; i++) {
        if ((mConditionColorMasks[i] & bit) != 0) return i;
      }
      return -1;
    }

    private String label(int resId) {
      return mViews[0].getResources().getString(resId);
    }

    private void appendStat(int row, int fieldIdx, String label) {
      StatusField field = mFields.get(fieldIdx);
      if (field != null && field.enabled) {
        appendField(row, label + field.value + " ", field.color);
      }
    }

    private void appendField(int row, String text, int nhColor) {
      int start = mRows[row].length();
      mRows[row].append(text);
      int end = mRows[row].length();

      int[] palette = TextAttr.getPalette(mViews[row].getContext());
      int rgb;
      if (nhColor >= 0 && nhColor < palette.length) {
        rgb = palette[nhColor];
      } else {
        rgb = mViews[row].getCurrentTextColor();
      }
      mRows[row].setSpan(new android.text.style.ForegroundColorSpan(rgb), start, end, 0);
    }

    public void forceRedraw() {
      render();
    }

    public float getHeight() {
      return mViews[0].getHeight() + mViews[1].getHeight();
    }
  }
}
