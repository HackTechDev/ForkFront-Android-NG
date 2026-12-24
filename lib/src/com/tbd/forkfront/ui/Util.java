package com.tbd.forkfront.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import com.tbd.forkfront.R;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class Util {
  public static View inflate(Context context, int layoutId) {
    LayoutInflater vi = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    return vi.inflate(layoutId, null);
  }

  public static View inflate(Context context, int layoutId, View parent) {
    View v = inflate(context, layoutId);
    ((ViewGroup) parent).addView(v);
    return v;
  }

  public static View inflate(AppCompatActivity context, int layoutId, int parentId) {
    View v = inflate(context, layoutId);
    ((ViewGroup) context.findViewById(parentId)).addView(v);
    return v;
  }

  public static boolean hasPhysicalKeyboard(Context context) {
    int keyboard = context.getResources().getConfiguration().keyboard;
    return keyboard == Configuration.KEYBOARD_QWERTY;
  }

  public static void showKeyboard(final Context context, final View input) {
    // Never explicitly open soft keyboard if physical keyboard is present
    if (!hasPhysicalKeyboard(context)) {
      input.post(
          new Runnable() {
            public void run() {
              InputMethodManager imm =
                  (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
              imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
            }
          });
    }
  }

  public static void hideKeyboard(Context context, EditText input) {
    InputMethodManager imm =
        (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
    imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
  }

  public static void hideKeyboard(Context context, View view) {
    view.setFocusable(false);
    InputMethodManager imm =
        (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
    imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
  }

  /**
   * Gives the focus back to the game once a text field is removed. In touch mode Android leaves it
   * to nobody: the keyboard stays bound to the removed field, and takes the next keys typed.
   */
  public static void focusGame(Activity activity) {
    View game = activity.findViewById(R.id.drawer_layout);
    if (game != null) game.requestFocus();
  }

  public static int parseInt(String string, int def) {
    try {
      return Integer.parseInt(string);
    } catch (NumberFormatException e) {
      // Silent fallback: return the provided default value.
    }
    return def;
  }

  /**
   * Copies bytes from the input stream to the output stream. The caller is responsible for closing
   * both streams.
   */
  public static void copy(InputStream is, OutputStream os) throws IOException {
    byte[] buf = new byte[10240];
    int read;
    while ((read = is.read(buf)) != -1) os.write(buf, 0, read);
  }

  /** Ends the process, and the engine with it, then starts the app again. */
  public static void restartApp(Activity activity) {
    Intent launch =
        activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
    if (launch != null) {
      activity.startActivity(Intent.makeRestartActivityTask(launch.getComponent()));
    }
    Runtime.getRuntime().exit(0);
  }
}
