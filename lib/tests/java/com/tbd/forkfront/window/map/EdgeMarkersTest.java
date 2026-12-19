package com.tbd.forkfront.window.map;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EdgeMarkersTest {
  // A frame from 10 to 990 across and 10 to 490 down
  private static float[] avoid(float x, float y, float[]... widgets) {
    return EdgeMarkers.avoid(x, y, 8, 12, 10, 10, 990, 490, widgets);
  }

  @Test
  public void keptWhereNoWidgetIs() {
    float[] p = avoid(990, 300, new float[] {0, 0, 100, 100});
    assertEquals(990, p[0], 0);
    assertEquals(300, p[1], 0);
  }

  @Test
  public void besideTheWidgetOnTheRightEdge() {
    float[] p = avoid(990, 300, new float[] {800, 200, 1000, 500});
    assertEquals(788, p[0], 0);
    assertEquals(300, p[1], 0);
  }

  @Test
  public void belowTheWidgetOnTheTopEdge() {
    float[] p = avoid(400, 10, new float[] {0, 0, 600, 120});
    assertEquals(400, p[0], 0);
    assertEquals(132, p[1], 0);
  }

  @Test
  public void keptWhenTheWidgetCoversTheWholeFrame() {
    float[] p = avoid(990, 300, new float[] {0, 0, 1000, 500});
    assertEquals(990, p[0], 0);
    assertEquals(300, p[1], 0);
  }
}
