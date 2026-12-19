package com.tbd.forkfront.window.map;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import com.tbd.forkfront.window.message.NHW_Message;
import com.tbd.forkfront.window.message.NHW_Status;

/**
 * The hit points lost, above the hero for a moment. After a big loss, the last message too, which
 * names what hit.
 */
final class DamagePopup
    implements NHW_Status.StatusUpdateListener, NHW_Message.MessageUpdateListener {
  static final long DURATION_MS = 1600;
  static final long BIG_DURATION_MS = 3500;

  /** Messages older than this are not the cause of the loss. */
  private static final long CAUSE_MS = 1500;

  /** Losses closer than this are one turn's blows: shown as their sum. */
  static final long SAME_TURN_MS = 600;

  private final NHW_Map mMap;
  private final Paint mNumber = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mBack = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF mRect = new RectF();
  private final float mDensity;

  private int mHp = -1;
  private int mHpMax;
  private String mLastMessage;
  private long mLastMessageAt;

  private String mShown;
  private String mCause;
  private long mShownAt;
  private long mDuration;
  private int mLost;

  DamagePopup(NHW_Map map, float density) {
    mMap = map;
    mDensity = density;
    mNumber.setTextSize(20 * density);
    mNumber.setFakeBoldText(true);
    mNumber.setColor(0xffff4060);
    mNumber.setShadowLayer(3 * density, 0, 0, 0xff000000);
    mNumber.setTextAlign(Paint.Align.CENTER);
    mBack.setColor(0xe6200a10);
    mText.setTextSize(13 * density);
    mText.setColor(0xffffffff);
  }

  /** Whether a loss is big enough to say what caused it: a fifth of the maximum, 3 at least. */
  static boolean isBig(int lost, int hpMax) {
    return lost >= Math.max(3, hpMax / 5);
  }

  @Override
  public void onFieldUpdated(int fieldIdx, NHW_Status.StatusField field) {
    if (fieldIdx == NHW_Status.BL_HPMAX) {
      mHpMax = parse(field.value, mHpMax);
      return;
    }
    if (fieldIdx != NHW_Status.BL_HP) return;
    int hp = parse(field.value, -1);
    if (hp < 0) return;
    int lost = mHp > 0 ? mHp - hp : 0;
    mHp = hp;
    if (lost <= 0) return;
    long now = SystemClock.uptimeMillis();
    mLost = addLoss(mShown != null ? mLost : 0, mShownAt, lost, now);
    mShown = "\u2212" + mLost;
    boolean big = isBig(mLost, mHpMax);
    mCause = big && mLastMessage != null && now - mLastMessageAt < CAUSE_MS ? mLastMessage : null;
    mShownAt = now;
    mDuration = mCause != null ? BIG_DURATION_MS : DURATION_MS;
    if (mMap.mUI != null) {
      mMap.mUI.requestRedraw();
      // Redrawn while it rises and fades, then once more to remove it
      for (long t = 100; t <= mDuration + 50; t += 100) {
        mMap.mUI.postDelayed(
            () -> {
              if (mMap.mUI != null) mMap.mUI.requestRedraw();
            },
            t);
      }
    }
  }

  /** The loss to show: added to the one shown if it came in the same turn. */
  static int addLoss(int shown, long shownAt, int lost, long now) {
    return shown > 0 && now - shownAt < SAME_TURN_MS ? shown + lost : lost;
  }

  private static int parse(String value, int fallback) {
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException | NullPointerException e) {
      return fallback;
    }
  }

  @Override
  public void onConditionsUpdated(long mask, long[] colorMasks) {}

  @Override
  public void onFlush() {}

  @Override
  public void onReset() {
    mHp = -1;
  }

  @Override
  public void onMessageAdded(String message) {
    if (message == null || message.trim().isEmpty()) return;
    mLastMessage = message.trim();
    mLastMessageAt = SystemClock.uptimeMillis();
  }

  @Override
  public void onMessagesCleared() {}

  @Override
  public void onMoreCountChanged(int moreCount) {}

  void draw(Canvas canvas, MapRenderer renderer) {
    if (mShown == null) return;
    long age = SystemClock.uptimeMillis() - mShownAt;
    if (age >= mDuration) {
      mShown = null;
      return;
    }
    float tileW = renderer.getScaledTileWidth();
    float cx = renderer.tileToScreenX(mMap.mPlayerPos.x) + tileW / 2;
    float top = renderer.tileToScreenY(mMap.mPlayerPos.y);
    float fade = Math.min(1f, (mDuration - age) / 400f);
    float rise = Math.min(1f, age / 600f) * 12 * mDensity;
    mNumber.setAlpha((int) (255 * fade));
    canvas.drawText(mShown, cx, top - 4 * mDensity - rise, mNumber);
    if (mCause == null) return;
    float pad = 6 * mDensity;
    String text = mCause.length() > 60 ? mCause.substring(0, 59) + "\u2026" : mCause;
    float width = Math.min(mText.measureText(text) + 2 * pad, canvas.getWidth() - 2 * pad);
    float height = mText.getTextSize() + 2 * pad;
    float left = Math.max(pad, Math.min(cx - width / 2, canvas.getWidth() - width - pad));
    float bubbleTop = top - mNumber.getTextSize() - 8 * mDensity - height - rise;
    if (bubbleTop < 0) bubbleTop = top + renderer.getScaledTileHeight() + 24 * mDensity;
    mRect.set(left, bubbleTop, left + width, bubbleTop + height);
    mBack.setAlpha((int) (230 * fade));
    mText.setAlpha((int) (255 * fade));
    canvas.drawRoundRect(mRect, 8 * mDensity, 8 * mDensity, mBack);
    canvas.save();
    canvas.clipRect(mRect);
    canvas.drawText(text, left + pad, bubbleTop + height - pad - mText.descent(), mText);
    canvas.restore();
  }
}
