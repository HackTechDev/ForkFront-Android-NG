package com.tbd.forkfront.engine;

import android.os.Handler;
import com.tbd.forkfront.context.CmdRegistry;
import com.tbd.forkfront.window.map.MapInputCoordinator;
import java.util.function.Consumer;

/** Handles outbound command sending to the NetHack engine. */
public final class EngineCommands {
  private boolean mIsDPadActive;
  private boolean mIsMouseLocked;
  private boolean mNumPad;
  private final EngineCommandSender mIO;
  private final MapInputCoordinator mMapCursor;

  public EngineCommands(EngineCommandSender io, MapInputCoordinator mapCursor) {
    mIO = io;
    mMapCursor = mapCursor;
  }

  public boolean sendKeyCmd(int key) {
    if (key <= 0 || key > 0xff) return false;
    mIO.sendKeyCmd((char) key);
    return true;
  }

  public boolean sendDirKeyCmd(int key) {
    if (key <= 0 || key > 0xff) return false;
    if (key == 0x80 || key == '\033') {
      mIsMouseLocked = false;
      mMapCursor.exitMapCursorMode();
    }
    if (mIsDPadActive) mIO.sendKeyCmd((char) key);
    else mIO.sendDirKeyCmd((char) key);
    return true;
  }

  public void sendStringCmd(String str) {
    if (str.startsWith("#")) {
      String cmd = str.substring(1).trim();
      mIO.pushInput(cmd);
      mIO.sendKeyCmd('#');
    } else {
      mIO.sendLineCmd(str);
    }
  }

  public void sendPosCmd(int x, int y) {
    mIsMouseLocked = false;
    mMapCursor.exitMapCursorMode();
    mIO.sendPosCmd(x, y);
  }

  public void executeCommand(CmdRegistry.CmdInfo cmd) {
    String command = cmd.getCommand();
    if (command.startsWith("#")) {
      sendStringCmd(command + "\n");
    } else if (!command.isEmpty()) {
      sendKeyCmd(command.charAt(0));
    }
  }

  public void saveAndQuit() {
    mIO.saveAndQuit();
  }

  public void saveState() {
    mIO.saveState();
  }

  public void requestEquipment(Consumer<String[][]> receiver) {
    mIO.requestEquipment(receiver);
  }

  public void requestObjectInfo(char letter, java.util.function.Consumer<String[]> receiver) {
    mIO.requestObjectInfo(letter, receiver);
  }

  public void query(int kind, int a, int b, java.util.function.Consumer<String[]> receiver) {
    mIO.query(kind, a, b, receiver);
  }

  public void equip(int slot, char letter, Runnable refused) {
    mIO.equip(slot, letter, refused);
  }

  public void waitReady() {
    mIO.waitReady();
  }

  public Handler getHandler() {
    return mIO.getHandler();
  }

  public boolean isMouseLocked() {
    return mIsMouseLocked;
  }

  public boolean expectsDirection() {
    return mIsDPadActive;
  }

  public boolean isNumPadOn() {
    return mNumPad;
  }

  // Package-private — called only by NhEngineCallbacks (or NH_State for now)
  void setDPadActive(boolean b) {
    mIsDPadActive = b;
  }

  void setMouseLocked(boolean b) {
    mIsMouseLocked = b;
  }

  void setNumPad(boolean b) {
    mNumPad = b;
  }
}
