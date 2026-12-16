package com.tbd.forkfront.window.message;

import android.content.res.Resources;
import com.tbd.forkfront.R;

/** Names of the status conditions, such as Blind, sent by the engine as a bit mask. */
public final class StatusConditions {
  private StatusConditions() {}

  /** Names indexed by bit number: entry n is for (1 << n), in the order of BL_MASK_* in botl.h. */
  public static String[] names(Resources res) {
    return res.getStringArray(R.array.status_conditions);
  }
}
