package com.tbd.forkfront.window.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class HeroAlertsTest {
  @Test
  public void notHungryAndUnencumberedShowNothing() {
    assertEquals(0, HeroAlerts.hungerColor(1));
    assertEquals(0, HeroAlerts.loadColor(0));
  }

  @Test
  public void weakIsMoreSeriousThanHungry() {
    assertNotEquals(0, HeroAlerts.hungerColor(2));
    assertNotEquals(HeroAlerts.hungerColor(2), HeroAlerts.hungerColor(3));
    assertEquals(HeroAlerts.hungerColor(3), HeroAlerts.hungerColor(5));
  }

  @Test
  public void loadGetsRedder() {
    assertNotEquals(HeroAlerts.loadColor(1), HeroAlerts.loadColor(2));
    assertEquals(HeroAlerts.loadColor(3), HeroAlerts.loadColor(5));
  }
}
