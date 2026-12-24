package com.tbd.forkfront.engine;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SaveMetadataTest {
  @Rule public TemporaryFolder folder = new TemporaryFolder();

  private File file(String name, long time, String text) throws IOException {
    File f = folder.newFile(name);
    try (FileWriter w = new FileWriter(f)) {
      w.write(text);
    }
    f.setLastModified(time);
    return f;
  }

  @Test
  public void lastPlayedIsTheSaveTime() throws IOException {
    file("1sam", 5_000_000L, "x");
    file("1sam.meta", 9_000_000L, "role=Solo\n");
    file("1samuel", 7_000_000L, "x");
    assertEquals(5_000_000L, SaveMetadata.lastPlayed(folder.getRoot(), "sam"));
    assertEquals(7_000_000L, SaveMetadata.lastPlayed(folder.getRoot(), "samuel"));
    assertEquals(0L, SaveMetadata.lastPlayed(folder.getRoot(), "nobody"));
  }

  @Test
  public void summaryIsRead() throws IOException {
    file("1sam.meta", 1000L, "role=Solo\nsummary=Niv:2 PV:16(16) T:1\n");
    SaveMetadata meta = SaveMetadata.load(folder.getRoot(), "sam");
    assertEquals("Solo", meta.getRole());
    assertEquals("Niv:2 PV:16(16) T:1", meta.getSummary());
  }

  @Test
  public void fileNameKeepsAccents() {
    assertEquals("Élodie", SaveMetadata.fileName("Élodie"));
    assertEquals("Jean_d_Arc", SaveMetadata.fileName("Jean d.Arc"));
  }
}
