package com.tbd.forkfront.mapeditor;

import com.tbd.forkfront.Log;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/** The engine's own translations, read from its message catalog (a gettext .mo file). */
final class GameText {
  private static final int MAGIC = 0x950412de;
  private static final char CONTEXT_END = 4;

  private final Map<String, String> mTexts = new HashMap<>();

  /** Without a readable file, the texts stay in English. */
  GameText(File moFile) {
    if (moFile == null || !moFile.exists()) return;
    try {
      ByteBuffer data = ByteBuffer.wrap(Files.readAllBytes(moFile.toPath()));
      data.order(ByteOrder.LITTLE_ENDIAN);
      if (data.getInt(0) != MAGIC) data.order(ByteOrder.BIG_ENDIAN);
      if (data.getInt(0) != MAGIC) throw new IOException("not a message catalog");
      int count = data.getInt(8);
      int keys = data.getInt(12);
      int values = data.getInt(16);
      for (int i = 0; i < count; i++) {
        String key = readString(data, keys + 8 * i);
        // Only entries with a context are used here
        if (key.indexOf(CONTEXT_END) > 0) mTexts.put(key, readString(data, values + 8 * i));
      }
    } catch (IOException | IndexOutOfBoundsException e) {
      Log.print("Cannot read " + moFile + ": " + e);
    }
  }

  /** Reads a string, up to the first zero: the plural forms come after it. */
  private static String readString(ByteBuffer data, int entry) {
    int length = data.getInt(entry);
    int offset = data.getInt(entry + 4);
    int end = offset;
    while (end < offset + length && data.get(end) != 0) end++;
    return new String(data.array(), offset, end - offset, StandardCharsets.UTF_8);
  }

  String get(String context, String text) {
    String translation = mTexts.get(context + CONTEXT_END + text);
    return translation == null || translation.isEmpty() ? text : translation;
  }
}
