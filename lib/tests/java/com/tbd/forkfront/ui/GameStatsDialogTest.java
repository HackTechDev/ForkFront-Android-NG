package com.tbd.forkfront.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GameStatsDialogTest {
  @Test
  public void theCreaturesComeUnderTheirHeading() {
    String[] lines = {"T1", "D2", "X3", "G4", "V5", "5 x chacal"};
    assertEquals(
        "T1\nD2\nX3\nG4\nV5\n\nKilled:\n5 x chacal", GameStatsDialog.format(lines, "Killed:"));
  }

  @Test
  public void noHeadingWithoutCreatures() {
    String[] lines = {"T1", "D2", "X3", "G4", "V0"};
    assertEquals("T1\nD2\nX3\nG4\nV0", GameStatsDialog.format(lines, "Killed:"));
  }
}
