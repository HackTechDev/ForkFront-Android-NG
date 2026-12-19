package com.tbd.forkfront.ui;

import static org.junit.Assert.assertEquals;

import java.util.List;
import org.junit.Test;

public class LevelFeaturesDialogTest {
  @Test
  public void readsTheLinesOfTheEngine() {
    List<LevelFeaturesDialog.Place> places =
        LevelFeaturesDialog.parse(
            new String[] {"70\t2\t68\tescalier descendant", "4\t1\t2\tfontaine"});
    assertEquals(2, places.size());
    assertEquals(70, places.get(0).x);
    assertEquals(2, places.get(0).y);
    assertEquals(68, places.get(0).distance);
    assertEquals("fontaine", places.get(1).name);
  }

  @Test
  public void skipsBrokenLines() {
    assertEquals(0, LevelFeaturesDialog.parse(new String[] {"x\ty", "a\tb\tc\td"}).size());
    assertEquals(0, LevelFeaturesDialog.parse(null).size());
  }
}
