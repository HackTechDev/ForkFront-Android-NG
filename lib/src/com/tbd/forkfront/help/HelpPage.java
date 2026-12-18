package com.tbd.forkfront.help;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.ArrayRes;
import androidx.annotation.IdRes;
import androidx.preference.PreferenceManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.tbd.forkfront.R;
import com.tbd.forkfront.ui.FullScreenPage;

/**
 * Full-screen page for new players: what the gestures do, and the words of the theme if it has its
 * own.
 */
public final class HelpPage {
  private static final String SEEN_KEY = "helpSeen";

  private HelpPage() {}

  /** Shows the page the first time only, and runs what follows once it is closed. */
  public static void showOnce(Context context, Runnable then) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    if (prefs.getBoolean(SEEN_KEY, false)) {
      then.run();
      return;
    }
    Dialog dialog = create(context);
    dialog.setOnDismissListener(
        d -> {
          prefs.edit().putBoolean(SEEN_KEY, true).apply();
          then.run();
        });
    dialog.show();
  }

  public static void open(Context context) {
    create(context).show();
  }

  private static Dialog create(Context context) {
    Dialog dialog = new Dialog(context, R.style.Theme_ForkFront);
    dialog.setContentView(R.layout.help);
    MaterialToolbar toolbar = dialog.findViewById(R.id.help_toolbar);
    toolbar.setNavigationOnClickListener(v -> dialog.dismiss());
    dialog.findViewById(R.id.help_done).setOnClickListener(v -> dialog.dismiss());

    fill(dialog, R.id.help_gestures, R.array.help_gestures);
    fill(dialog, R.id.help_controls, R.array.help_controls);
    boolean hasWords = fill(dialog, R.id.help_words, R.array.help_words);
    dialog.findViewById(R.id.help_words_title).setVisibility(hasWords ? View.VISIBLE : View.GONE);

    // For the arrows of a gamepad, which scroll the page from here
    dialog.findViewById(R.id.help_scroll).requestFocus();
    FullScreenPage.apply(dialog.getWindow(), dialog.findViewById(R.id.help_page));
    return dialog;
  }

  /** Returns false if there is nothing to show. */
  private static boolean fill(Dialog dialog, @IdRes int listId, @ArrayRes int texts) {
    LinearLayout list = dialog.findViewById(listId);
    LayoutInflater inflater = dialog.getLayoutInflater();
    // Not getStringArray(), which loses the bold
    CharSequence[] items = dialog.getContext().getResources().getTextArray(texts);
    for (CharSequence item : items) {
      TextView view = (TextView) inflater.inflate(R.layout.help_item, list, false);
      view.setText(item);
      list.addView(view);
    }
    return items.length > 0;
  }
}
