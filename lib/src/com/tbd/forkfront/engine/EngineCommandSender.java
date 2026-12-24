package com.tbd.forkfront.engine;

import android.os.Handler;
import androidx.annotation.AnyThread;
import com.tbd.forkfront.window.menu.MenuItem;
import java.util.ArrayList;
import java.util.function.Consumer;

/**
 * Interface for sending commands to the NetHack engine. Decouples UI components from the concrete
 * NetHackIO implementation.
 */
public interface EngineCommandSender {
  @AnyThread
  void sendKeyCmd(char key);

  @AnyThread
  void sendDirKeyCmd(char key);

  @AnyThread
  void sendPosCmd(int x, int y);

  @AnyThread
  void sendLineCmd(String str);

  @AnyThread
  void sendSelectCmd(long id, int count);

  @AnyThread
  void sendSelectCmd(ArrayList<MenuItem> items);

  @AnyThread
  void sendSelectNoneCmd();

  @AnyThread
  void sendCancelSelectCmd();

  // Lifecycle and sync
  /** See {@link NetHackIO#sendExtCmd}. */
  @AnyThread
  void sendExtCmd(String name);

  @AnyThread
  void saveAndQuit();

  @AnyThread
  void saveState();

  @AnyThread
  void waitReady();

  @AnyThread
  void requestEquipment(Consumer<String[][]> receiver);

  @AnyThread
  void requestObjectInfo(char letter, Consumer<String[]> receiver);

  /** See {@link NetHackIO#query}. */
  @AnyThread
  void query(int kind, int a, int b, Consumer<String[]> receiver);

  @AnyThread
  void equip(int slot, char letter, Runnable refused);

  @AnyThread
  Handler getHandler();
}
