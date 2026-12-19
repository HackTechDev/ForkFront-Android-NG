package com.tbd.forkfront.engine;

import static org.junit.Assert.assertNull;

import org.junit.Test;

public class NamedCopiesTest {
  @Test
  public void onlyZipFilesAreCopies() {
    assertNull(NamedCopies.nameOf("rescue.tmp"));
    assertNull(NamedCopies.nameOf(".zip"));
  }
}
