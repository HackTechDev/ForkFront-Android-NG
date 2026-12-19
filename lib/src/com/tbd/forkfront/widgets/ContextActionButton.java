package com.tbd.forkfront.widgets;

import android.view.View;
import com.google.android.material.button.MaterialButton;
import com.tbd.forkfront.context.CmdRegistry;
import com.tbd.forkfront.context.ContextualActionsEngine;
import com.tbd.forkfront.context.GameContextListener;
import com.tbd.forkfront.engine.EngineCommands;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * One button whose command follows the hero's square: Go down on stairs, Pick up on objects, Drink
 * at a fountain, Open next to a closed door, Search elsewhere.
 */
public final class ContextActionButton {
  /** Most useful first: what is on the hero's square, then next to it. */
  static final String[] PRIORITY = {">", "<", ",", "q", "#sit", "o", "#loot", "e", "s"};

  private ContextActionButton() {}

  /** The command to show among those the context allows, or Search. */
  static String pick(List<String> commands) {
    for (String command : PRIORITY) {
      if (commands.contains(command)) return command;
    }
    return "s";
  }

  /** Makes the button follow the context and send its command, outside the edit mode. */
  public static void bind(
      MaterialButton button,
      ContextualActionsEngine engine,
      EngineCommands commands,
      BooleanSupplier editMode) {
    button.setTag("s");
    GameContextListener listener =
        actions -> {
          List<String> keys = new ArrayList<>();
          for (CmdRegistry.CmdInfo info : actions) keys.add(info.getCommand());
          String command = pick(keys);
          CmdRegistry.CmdInfo info = CmdRegistry.get(command);
          if (info == null) return;
          button.post(
              () -> {
                button.setTag(command);
                button.setText(info.getDisplayName());
              });
        };
    button.addOnAttachStateChangeListener(
        new View.OnAttachStateChangeListener() {
          @Override
          public void onViewAttachedToWindow(View v) {
            engine.register(listener);
          }

          @Override
          public void onViewDetachedFromWindow(View v) {
            engine.unregister(listener);
          }
        });
    button.setOnClickListener(
        v -> {
          if (commands == null || editMode.getAsBoolean()) return;
          String command = (String) button.getTag();
          if (command.startsWith("#")) commands.sendStringCmd(command + "\n");
          else commands.sendKeyCmd(command.charAt(0));
        });
  }
}
