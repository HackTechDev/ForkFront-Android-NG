package com.tbd.forkfront.widgets;

/** Tells when the hit points are low, and when losing some deserves a warning. */
class LowHealth {
  private static final int PERCENT = 30;

  private static final int UNKNOWN = -1;

  private int mHp = UNKNOWN;
  private boolean mLow;

  /**
   * @return whether hit points were lost and few are left. Never at the first update: the player
   *     who resumes a game has not just been hurt.
   */
  boolean update(int hp, int hpMax) {
    boolean lost = mHp != UNKNOWN && hp < mHp;
    mHp = hp;
    mLow = hp > 0 && hp * 100L < hpMax * (long) PERCENT;
    return mLow && lost;
  }

  void reset() {
    mHp = UNKNOWN;
    mLow = false;
  }

  boolean isLow() {
    return mLow;
  }
}
