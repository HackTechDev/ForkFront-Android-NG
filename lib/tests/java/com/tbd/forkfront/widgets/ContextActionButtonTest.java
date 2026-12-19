package com.tbd.forkfront.widgets;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class ContextActionButtonTest {
  @Test
  public void stairsComeFirst() {
    assertEquals(">", ContextActionButton.pick(Arrays.asList("s", "o", ",", ">")));
  }

  @Test
  public void objectsBeforeDoors() {
    assertEquals(",", ContextActionButton.pick(Arrays.asList("s", "o", ",", "e")));
  }

  @Test
  public void searchWhenNothingElse() {
    assertEquals("s", ContextActionButton.pick(Arrays.asList("s", "#chat")));
    assertEquals("s", ContextActionButton.pick(Collections.emptyList()));
  }
}
