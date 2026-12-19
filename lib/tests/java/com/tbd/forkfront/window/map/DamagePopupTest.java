package com.tbd.forkfront.window.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DamagePopupTest {
  @Test
  public void aFifthOfTheMaximumIsBig() {
    assertTrue(DamagePopup.isBig(10, 50));
    assertFalse(DamagePopup.isBig(9, 50));
  }

  @Test
  public void atLeastThree() {
    assertFalse(DamagePopup.isBig(2, 8));
    assertTrue(DamagePopup.isBig(3, 8));
  }

  @Test
  public void blowsOfOneTurnAreAdded() {
    assertEquals(7, DamagePopup.addLoss(3, 1000, 4, 1200));
    assertEquals(4, DamagePopup.addLoss(3, 1000, 4, 2000));
    assertEquals(4, DamagePopup.addLoss(0, 1000, 4, 1100));
  }
}
