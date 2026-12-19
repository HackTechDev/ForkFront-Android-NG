package com.tbd.forkfront.ui;

import android.content.Intent;
import android.graphics.Rect;
import android.os.Build;
import android.view.MenuItem;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.preference.PreferenceManager;
import com.google.android.material.navigation.NavigationView;
import com.tbd.forkfront.ForkFront;
import com.tbd.forkfront.NH_State;
import com.tbd.forkfront.R;
import com.tbd.forkfront.equipment.EquipmentPage;
import com.tbd.forkfront.gamepad.GamepadDispatcher;
import com.tbd.forkfront.gamepad.UiContext;
import com.tbd.forkfront.gamepad.UiContextArbiter;
import com.tbd.forkfront.help.HelpPage;
import com.tbd.forkfront.herolook.HeroLookPage;
import com.tbd.forkfront.mapeditor.MapEditorActivity;
import com.tbd.forkfront.settings.WidgetLayout;
import java.util.Collections;

public class DrawerMenuController {

  private final ForkFront mActivity;
  private DrawerLayout mDrawerLayout;
  private DrawerUiCapture mDrawerUiCapture;

  public DrawerMenuController(ForkFront activity) {
    mActivity = activity;
  }

  public void setup(UiContextArbiter uiContextArbiter, GamepadDispatcher gamepadDispatcher) {
    mDrawerLayout = mActivity.findViewById(R.id.drawer_layout);
    NavigationView navigationView = mActivity.findViewById(R.id.nav_view);
    if (navigationView != null) {
      navigationView.setNavigationItemSelectedListener(
          item -> {
            handleNavigationItemSelected(item.getItemId());
            if (mDrawerLayout != null) mDrawerLayout.closeDrawers();
            return true;
          });
    }

    updateMapEditorItem(navigationView);

    View menuButton = mActivity.findViewById(R.id.btn_menu);
    if (menuButton != null) {
      menuButton.setOnClickListener(v -> openDrawer());
      updateMenuButton();
      WidgetLayout widgets = mActivity.findViewById(R.id.widgetLayout1);
      // Also called when a widget is moved, and when the screen is rotated
      widgets.addOnLayoutChangeListener(
          (v, l, t, r, b, oldL, oldT, oldR, oldB) -> placeMenuButton(menuButton, widgets));
    }

    if (mDrawerLayout != null) {
      mDrawerLayout.addDrawerListener(
          new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {
              mDrawerLayout.invalidate();
              if (slideOffset > 0
                  && uiContextArbiter != null
                  && !uiContextArbiter.contains(UiContext.DRAWER_OPEN)) {
                uiContextArbiter.push(UiContext.DRAWER_OPEN);
              }
            }

            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
              if (uiContextArbiter != null && uiContextArbiter.current() != UiContext.DRAWER_OPEN) {
                uiContextArbiter.push(UiContext.DRAWER_OPEN);
              }
              NavigationView nav = mActivity.findViewById(R.id.nav_view);
              if (nav != null && gamepadDispatcher != null) {
                if (mDrawerUiCapture == null) {
                  mDrawerUiCapture = new DrawerUiCapture(mDrawerLayout, nav);
                }
                gamepadDispatcher.enterUiCapture(mDrawerUiCapture);
              }
              if (nav != null) focusFirstMenuItemWhenReady(nav);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
              if (uiContextArbiter != null) {
                uiContextArbiter.remove(UiContext.DRAWER_OPEN);
              }
              if (gamepadDispatcher != null && mDrawerUiCapture != null) {
                gamepadDispatcher.exitUiCapture(mDrawerUiCapture);
              }
            }

            @Override
            public void onDrawerStateChanged(int newState) {
              if (newState != DrawerLayout.STATE_IDLE && uiContextArbiter != null) {
                uiContextArbiter.pushUnique(UiContext.DRAWER_OPEN);
              }
            }
          });
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mDrawerLayout != null) {
      int edgePx = (int) (32 * mActivity.getResources().getDisplayMetrics().density);
      mDrawerLayout.addOnLayoutChangeListener(
          (v, l, t, r, b, ol, ot, or, ob) -> {
            Rect rect = new Rect(v.getWidth() - edgePx, 0, v.getWidth(), v.getHeight());
            v.setSystemGestureExclusionRects(Collections.singletonList(rect));
          });
    }
  }

  public void openDrawer() {
    if (mDrawerLayout != null) mDrawerLayout.openDrawer(GravityCompat.END);
  }

  /**
   * Keeps the menu button off the widgets: in the top right corner if it is free, otherwise at the
   * first free place down the left edge. Only its icon counts, not the touch margin around it.
   */
  private void placeMenuButton(View button, WidgetLayout widgets) {
    int size = mActivity.getResources().getDimensionPixelSize(R.dimen.menu_button_size);
    int cornerX = widgets.getWidth() - size;
    int x = cornerX;
    int y = 0;
    if (!isFreeForIcon(widgets, cornerX, 0, size)) {
      int bottom =
          widgets.getHeight()
              - mActivity.getResources().getDimensionPixelSize(R.dimen.command_palette_peek_height);
      for (int top = 0; top + size <= bottom; top += size / 8) {
        if (isFreeForIcon(widgets, 0, top, size)) {
          x = 0;
          y = top;
          break;
        }
      }
    }
    // Relative to the corner, where the layout puts the button
    button.setTranslationX(x - cornerX);
    button.setTranslationY(y);

    View recenter = mActivity.findViewById(R.id.btn_recenter);
    if (recenter != null) placeBelow(recenter, widgets, x, y + size, size, cornerX);
  }

  /** In the column of the menu button, under it, where there is no widget. */
  private void placeBelow(
      View button, WidgetLayout widgets, int x, int from, int size, int cornerX) {
    int bottom =
        widgets.getHeight()
            - mActivity.getResources().getDimensionPixelSize(R.dimen.command_palette_peek_height);
    int y = from;
    for (int top = from; top + size <= bottom; top += size / 8) {
      if (isFreeForIcon(widgets, x, top, size)) {
        y = top;
        break;
      }
    }
    button.setTranslationX(x - cornerX);
    button.setTranslationY(y);
  }

  private static boolean isFreeForIcon(WidgetLayout widgets, int x, int y, int size) {
    int margin = size / 4;
    return widgets.isAreaFree(x + margin, y + margin, x + size - margin, y + size - margin);
  }

  /** Closes the drawer if it is open. Returns false if it was not. */
  public boolean closeDrawerIfOpen() {
    if (mDrawerLayout == null || !mDrawerLayout.isDrawerOpen(GravityCompat.END)) return false;
    mDrawerLayout.closeDrawer(GravityCompat.END);
    return true;
  }

  /** Shows or hides the menu button, as chosen in the settings. */
  public void updateMenuButton() {
    // The settings may have changed which entries the side menu shows
    updateMapEditorItem(mActivity.findViewById(R.id.nav_view));
    View button = mActivity.findViewById(R.id.btn_menu);
    if (button == null) return;
    boolean show =
        PreferenceManager.getDefaultSharedPreferences(mActivity).getBoolean("menuButton", true);
    button.setVisibility(show ? View.VISIBLE : View.GONE);
  }

  public DrawerLayout getDrawerLayout() {
    return mDrawerLayout;
  }

  public void setDrawerEditMode(boolean editMode) {
    NavigationView navigationView = mActivity.findViewById(R.id.nav_view);
    if (navigationView == null) return;
    navigationView.getMenu().clear();
    navigationView.inflateMenu(editMode ? R.menu.drawer_menu_edit : R.menu.drawer_menu);
    updateMapEditorItem(navigationView);
  }

  private void updateMapEditorItem(NavigationView navigationView) {
    if (navigationView == null) return;
    MenuItem item = navigationView.getMenu().findItem(R.id.nav_map_editor);
    if (item != null) item.setVisible(MapEditorActivity.isAvailable(mActivity));
    MenuItem copies = navigationView.getMenu().findItem(R.id.nav_named_copies);
    if (copies != null)
      copies.setVisible(com.tbd.forkfront.engine.NamedCopies.isEnabled(mActivity));
  }

  private void handleNavigationItemSelected(int itemId) {
    NH_State state = mActivity.getState();
    if (state == null) return;

    if (itemId == R.id.nav_settings) {
      mActivity.launchSettings();
    } else if (itemId == R.id.nav_edit_overlay) {
      state.getWidgets().setEditMode(true);
    } else if (itemId == R.id.nav_stats) {
      GameStatsDialog.show(mActivity, state);
    } else if (itemId == R.id.nav_named_copies) {
      NamedCopiesDialog.show(mActivity, state);
    } else if (itemId == R.id.nav_layouts) {
      LayoutsDialog.show(mActivity, state.getWidgets().getPrimaryWidgetLayout());
    } else if (itemId == R.id.nav_messages) {
      if (state.getMessageWindow() != null) state.getMessageWindow().showHistory();
    } else if (itemId == R.id.nav_overview) {
      LevelFeaturesDialog.show(mActivity, state);
    } else if (itemId == R.id.nav_equipment) {
      EquipmentPage.open(mActivity, state);
    } else if (itemId == R.id.nav_hero_look) {
      HeroLookPage.open(mActivity, state);
    } else if (itemId == R.id.nav_map_editor) {
      mActivity.startActivity(new Intent(mActivity, MapEditorActivity.class));
    } else if (itemId == R.id.nav_quit) {
      showQuitConfirmation();
    } else if (itemId == R.id.nav_quit_no_save) {
      showQuitNoSaveConfirmation();
    } else if (itemId == R.id.nav_help_page) {
      HelpPage.open(mActivity);
    } else if (itemId == R.id.nav_help) {
      state.getCommands().sendKeyCmd('?');
    } else if (itemId == R.id.nav_version) {
      state.getCommands().sendStringCmd("#version\n");
    } else if (itemId == R.id.nav_add_widget) {
      state
          .getWidgets()
          .showAddWidgetDialog(mActivity, state.getWidgets().getPrimaryWidgetLayout());
    } else if (itemId == R.id.nav_save_changes) {
      state.getWidgets().saveLayoutAndExitEditMode();
    } else if (itemId == R.id.nav_discard_changes) {
      state.getWidgets().discardChangesAndExitEditMode();
    }
  }

  private void showQuitConfirmation() {
    new androidx.appcompat.app.AlertDialog.Builder(mActivity)
        .setTitle(R.string.save_and_quit)
        .setMessage(R.string.save_and_quit_confirm)
        .setPositiveButton(
            android.R.string.ok,
            (dialog, which) -> {
              NH_State state = mActivity.getState();
              if (state != null) {
                state.getCommands().saveAndQuit();
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void showQuitNoSaveConfirmation() {
    new androidx.appcompat.app.AlertDialog.Builder(mActivity)
        .setTitle(R.string.quit_no_save)
        .setMessage(R.string.quit_no_save_confirm)
        .setPositiveButton(
            android.R.string.ok,
            (dialog, which) -> {
              NH_State state = mActivity.getState();
              if (state != null) {
                state.getCommands().sendStringCmd("#quit\n");
              }
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  private void focusFirstMenuItemWhenReady(NavigationView nav) {
    final NavigationView navFinal = nav;
    final int[] tries = {0};
    final android.view.ViewTreeObserver.OnGlobalLayoutListener[] holder =
        new android.view.ViewTreeObserver.OnGlobalLayoutListener[1];
    holder[0] =
        new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
          @Override
          public void onGlobalLayout() {
            View target = findFirstMenuItem(navFinal);
            if (target != null) {
              target.requestFocus();
              navFinal.getViewTreeObserver().removeOnGlobalLayoutListener(holder[0]);
            } else if (++tries[0] > 5) {
              navFinal.getViewTreeObserver().removeOnGlobalLayoutListener(holder[0]);
            }
          }
        };
    navFinal.getViewTreeObserver().addOnGlobalLayoutListener(holder[0]);
  }

  private View findFirstMenuItem(android.view.ViewGroup group) {
    for (int i = 0; i < group.getChildCount(); i++) {
      View child = group.getChildAt(i);
      if (child.getClass().getSimpleName().equals("NavigationMenuItemView")
          && child.isFocusable()
          && child.getVisibility() == View.VISIBLE) {
        return child;
      }
      if (child instanceof android.view.ViewGroup) {
        View found = findFirstMenuItem((android.view.ViewGroup) child);
        if (found != null) return found;
      }
    }
    return null;
  }

  private View findFirstFocusableChild(android.view.ViewGroup group) {
    for (int i = 0; i < group.getChildCount(); i++) {
      View child = group.getChildAt(i);
      if (child.isFocusable() && child.getVisibility() == View.VISIBLE) {
        return child;
      }
      if (child instanceof android.view.ViewGroup) {
        View found = findFirstFocusableChild((android.view.ViewGroup) child);
        if (found != null) return found;
      }
    }
    return null;
  }
}
