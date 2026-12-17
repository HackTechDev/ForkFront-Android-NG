package com.tbd.forkfront.widgets;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LowHealthTest {
  private final LowHealth mHealth = new LowHealth();

  @Test
  public void lowUnderThirtyPercent() {
    mHealth.update(30, 100);
    assertFalse(mHealth.isLow());
    mHealth.update(29, 100);
    assertTrue(mHealth.isLow());
    mHealth.update(40, 100);
    assertFalse(mHealth.isLow());
  }

  @Test
  public void warnsAtEachLossOnly() {
    assertFalse(mHealth.update(100, 100));
    assertFalse(mHealth.update(50, 100)); // Not low yet
    assertTrue(mHealth.update(20, 100));
    assertFalse(mHealth.update(20, 100));
    assertFalse(mHealth.update(21, 100));
    assertTrue(mHealth.update(15, 100));
  }

  @Test
  public void resumingAGameDoesNotWarn() {
    assertFalse(mHealth.update(2, 16));
    assertTrue(mHealth.isLow());
    mHealth.reset();
    assertFalse(mHealth.isLow());
    assertFalse(mHealth.update(1, 16));
  }

  @Test
  public void nothingForTheDead() {
    mHealth.update(5, 16);
    assertFalse(mHealth.update(0, 16));
    assertFalse(mHealth.isLow());
    assertFalse(mHealth.update(-3, 16));
  }
}
