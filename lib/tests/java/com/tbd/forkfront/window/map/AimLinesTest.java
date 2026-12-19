package com.tbd.forkfront.window.map;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AimLinesTest {
  /** A row of squares seen up to {@code seen}, with one monster at {@code monster}. */
  private static AimLines.Squares row(int monster, int seen) {
    return new AimLines.Squares() {
      @Override
      public boolean isTarget(int x, int y) {
        return x == monster && y == 0;
      }

      @Override
      public boolean isKnown(int x, int y) {
        return x <= seen;
      }
    };
  }

  @Test
  public void theFirstMonsterOnTheLine() {
    assertEquals(3, AimLines.firstTarget(0, 0, 1, 0, 80, 21, row(3, 80)));
  }

  @Test
  public void noneBeyondTheRange() {
    assertEquals(0, AimLines.firstTarget(0, 0, 1, 0, 80, 21, row(AimLines.RANGE + 1, 80)));
  }

  @Test
  public void noneBehindUnseenSquares() {
    assertEquals(0, AimLines.firstTarget(0, 0, 1, 0, 80, 21, row(5, 3)));
  }

  @Test
  public void noneOutsideTheMap() {
    assertEquals(0, AimLines.firstTarget(0, 0, -1, 0, 80, 21, row(-1, 80)));
  }
}
