package com.tbd.forkfront.context;

import android.content.Context;
import android.content.res.Resources;
import com.tbd.forkfront.R;
import com.tbd.forkfront.settings.GameLanguage;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Registry of all available NetHack commands with metadata for UI display and discovery. */
public class CmdRegistry {

  public enum Category {
    MOVEMENT(R.string.cat_movement),
    COMBAT(R.string.cat_combat),
    INVENTORY(R.string.cat_inventory),
    MAGIC(R.string.cat_magic),
    INTERACTION(R.string.cat_interaction),
    INFORMATION(R.string.cat_information),
    MISC(R.string.cat_misc),
    SYSTEM(R.string.cat_system);

    private final int nameResId;

    Category(int nameResId) {
      this.nameResId = nameResId;
    }

    public String getDisplayName() {
      return sResources.getString(nameResId);
    }
  }

  public static class CmdInfo {
    private final String command;
    private final int nameResId;
    private final int descResId;
    private final int iconResId; // Placeholder for icon resources
    private final Category category;

    public CmdInfo(String command, int nameResId, int descResId, Category category) {
      this.command = command;
      this.nameResId = nameResId;
      this.descResId = descResId;
      this.category = category;
      this.iconResId = 0; // To be populated later
    }

    public String getCommand() {
      return command;
    }

    public String getDisplayName() {
      return sResources.getString(nameResId);
    }

    public String getDescription() {
      return sResources.getString(descResId);
    }

    public Category getCategory() {
      return category;
    }

    public int getIconResId() {
      return iconResId;
    }

    /**
     * Returns the command string with control characters converted to caret notation. Printable
     * commands are returned as-is.
     */
    public String getDisplayCommand() {
      if (command.length() == 1) {
        char c = command.charAt(0);
        if (c < 32) {
          return "^" + (char) (c + 64);
        }
        if (c == 127) {
          return "^?";
        }
      }
      return command;
    }

    public String getDisplayLabel() {
      return getDisplayName() + " (" + getDisplayCommand() + ")";
    }

    @Override
    public String toString() {
      return getDisplayName();
    }
  }

  public interface OnCommandListener {
    void onCommandExecute(CmdInfo cmd);
  }

  private static final Map<String, CmdInfo> COMMANDS = new HashMap<>();
  private static final List<CmdInfo> ALL_COMMANDS = new ArrayList<>();

  private static final Set<String> HIDDEN_FROM_PALETTE =
      Collections.unmodifiableSet(
          new HashSet<>(
              Arrays.asList("y", "k", "u", "h", "l", "b", "j", "n", "S", "#quit", "#version")));

  private static Resources sResources;
  private static List<CmdInfo> sAllSorted = Collections.emptyList();
  private static List<CmdInfo> sPaletteSorted = Collections.emptyList();
  private static final Map<Category, List<CmdInfo>> BY_CATEGORY;

  static {
    add("y", R.string.cmd_move_north_west, R.string.cmd_move_north_west_desc, Category.MOVEMENT);
    add("k", R.string.cmd_move_north, R.string.cmd_move_north_desc, Category.MOVEMENT);
    add("u", R.string.cmd_move_north_east, R.string.cmd_move_north_east_desc, Category.MOVEMENT);
    add("h", R.string.cmd_move_west, R.string.cmd_move_west_desc, Category.MOVEMENT);
    add("l", R.string.cmd_move_east, R.string.cmd_move_east_desc, Category.MOVEMENT);
    add("b", R.string.cmd_move_south_west, R.string.cmd_move_south_west_desc, Category.MOVEMENT);
    add("j", R.string.cmd_move_south, R.string.cmd_move_south_desc, Category.MOVEMENT);
    add("n", R.string.cmd_move_south_east, R.string.cmd_move_south_east_desc, Category.MOVEMENT);
    add(".", R.string.cmd_wait, R.string.cmd_wait_desc, Category.MOVEMENT);
    add("<", R.string.cmd_up_stairs, R.string.cmd_up_stairs_desc, Category.MOVEMENT);
    add(">", R.string.cmd_down_stairs, R.string.cmd_down_stairs_desc, Category.MOVEMENT);
    add("_", R.string.cmd_travel, R.string.cmd_travel_desc, Category.MOVEMENT);
    add("M", R.string.cmd_move_far, R.string.cmd_move_far_desc, Category.MOVEMENT);

    add("F", R.string.cmd_force_fight, R.string.cmd_force_fight_desc, Category.COMBAT);
    add(
        "m",
        R.string.cmd_move_without_picking_up,
        R.string.cmd_move_without_picking_up_desc,
        Category.COMBAT);
    add("t", R.string.cmd_throw, R.string.cmd_throw_desc, Category.COMBAT);
    add("f", R.string.cmd_fire, R.string.cmd_fire_desc, Category.COMBAT);
    add("a", R.string.cmd_apply, R.string.cmd_apply_desc, Category.COMBAT);
    add("z", R.string.cmd_zap_wand, R.string.cmd_zap_wand_desc, Category.COMBAT);
    add(String.valueOf((char) 4), R.string.cmd_kick, R.string.cmd_kick_desc, Category.COMBAT);

    add("i", R.string.cmd_inventory, R.string.cmd_inventory_desc, Category.INVENTORY);
    add("d", R.string.cmd_drop_item, R.string.cmd_drop_item_desc, Category.INVENTORY);
    add("D", R.string.cmd_drop_many, R.string.cmd_drop_many_desc, Category.INVENTORY);
    add("w", R.string.cmd_wield_weapon, R.string.cmd_wield_weapon_desc, Category.INVENTORY);
    add("W", R.string.cmd_wear_armor, R.string.cmd_wear_armor_desc, Category.INVENTORY);
    add("T", R.string.cmd_take_off_armor, R.string.cmd_take_off_armor_desc, Category.INVENTORY);
    add("A", R.string.cmd_take_off_many, R.string.cmd_take_off_many_desc, Category.INVENTORY);
    add("P", R.string.cmd_put_on_accessory, R.string.cmd_put_on_accessory_desc, Category.INVENTORY);
    add("R", R.string.cmd_remove_accessory, R.string.cmd_remove_accessory_desc, Category.INVENTORY);
    add("Q", R.string.cmd_quiver, R.string.cmd_quiver_desc, Category.INVENTORY);
    add("q", R.string.cmd_quaff_potion, R.string.cmd_quaff_potion_desc, Category.INVENTORY);
    add("e", R.string.cmd_eat_food, R.string.cmd_eat_food_desc, Category.INVENTORY);
    add("x", R.string.cmd_swap_weapons, R.string.cmd_swap_weapons_desc, Category.INVENTORY);
    add("(", R.string.cmd_show_tools, R.string.cmd_show_tools_desc, Category.INVENTORY);
    add(")", R.string.cmd_show_gold, R.string.cmd_show_gold_desc, Category.INVENTORY);
    add("[", R.string.cmd_show_armor, R.string.cmd_show_armor_desc, Category.INVENTORY);

    add("o", R.string.cmd_open_door, R.string.cmd_open_door_desc, Category.INTERACTION);
    add("c", R.string.cmd_close_door, R.string.cmd_close_door_desc, Category.INTERACTION);
    add(",", R.string.cmd_pick_up, R.string.cmd_pick_up_desc, Category.INTERACTION);
    add("s", R.string.cmd_search, R.string.cmd_search_desc, Category.INTERACTION);
    add(String.valueOf((char) 1), R.string.cmd_repeat, R.string.cmd_repeat_desc, Category.MISC);
    add("E", R.string.cmd_engrave, R.string.cmd_engrave_desc, Category.INTERACTION);
    add("C", R.string.cmd_call_name, R.string.cmd_call_name_desc, Category.INTERACTION);
    add("#dip", R.string.cmd_dip, R.string.cmd_dip_desc, Category.INTERACTION);
    add("#loot", R.string.cmd_loot, R.string.cmd_loot_desc, Category.INTERACTION);
    add("#sit", R.string.cmd_sit, R.string.cmd_sit_desc, Category.INTERACTION);
    add("#chat", R.string.cmd_chat, R.string.cmd_chat_desc, Category.INTERACTION);
    add("#force", R.string.cmd_force, R.string.cmd_force_desc, Category.INTERACTION);
    add("#ride", R.string.cmd_ride, R.string.cmd_ride_desc, Category.INTERACTION);
    add("#tip", R.string.cmd_tip, R.string.cmd_tip_desc, Category.INTERACTION);
    add("#untrap", R.string.cmd_untrap, R.string.cmd_untrap_desc, Category.INTERACTION);

    add("Z", R.string.cmd_cast_spell, R.string.cmd_cast_spell_desc, Category.MAGIC);
    add("r", R.string.cmd_read_scroll, R.string.cmd_read_scroll_desc, Category.MAGIC);
    add("#enhance", R.string.cmd_enhance_skills, R.string.cmd_enhance_skills_desc, Category.MAGIC);
    add("#pray", R.string.cmd_pray, R.string.cmd_pray_desc, Category.MAGIC);
    add("#invoke", R.string.cmd_invoke, R.string.cmd_invoke_desc, Category.MAGIC);
    add("#teleport", R.string.cmd_teleport, R.string.cmd_teleport_desc, Category.MAGIC);

    add(";", R.string.cmd_look_around, R.string.cmd_look_around_desc, Category.INFORMATION);
    add(":", R.string.cmd_look_at_floor, R.string.cmd_look_at_floor_desc, Category.INFORMATION);
    add("\\", R.string.cmd_discoveries, R.string.cmd_discoveries_desc, Category.INFORMATION);
    add("O", R.string.cmd_options, R.string.cmd_options_desc, Category.INFORMATION);
    add("^", R.string.cmd_show_traps, R.string.cmd_show_traps_desc, Category.INFORMATION);
    add("?", R.string.cmd_help, R.string.cmd_help_desc, Category.INFORMATION);
    add("/", R.string.cmd_identify_symbol, R.string.cmd_identify_symbol_desc, Category.INFORMATION);
    add("V", R.string.cmd_history, R.string.cmd_history_desc, Category.INFORMATION);
    add("X", R.string.cmd_attributes, R.string.cmd_attributes_desc, Category.INFORMATION);
    add("#annotate", R.string.cmd_annotate, R.string.cmd_annotate_desc, Category.INFORMATION);
    add("#conduct", R.string.cmd_conduct, R.string.cmd_conduct_desc, Category.INFORMATION);
    add("#overview", R.string.cmd_overview, R.string.cmd_overview_desc, Category.INFORMATION);

    add("#jump", R.string.cmd_jump, R.string.cmd_jump_desc, Category.MOVEMENT);
    add("#turn", R.string.cmd_turn, R.string.cmd_turn_desc, Category.MISC);
    add("#wipe", R.string.cmd_wipe, R.string.cmd_wipe_desc, Category.MISC);

    add("S", R.string.cmd_save_game, R.string.cmd_save_game_desc, Category.SYSTEM);
    add("#quit", R.string.cmd_quit, R.string.cmd_quit_desc, Category.SYSTEM);
    add("#version", R.string.cmd_version, R.string.cmd_version_desc, Category.SYSTEM);

    Map<Category, List<CmdInfo>> byCat = new HashMap<>();
    for (CmdInfo cmd : ALL_COMMANDS) {
      byCat.computeIfAbsent(cmd.getCategory(), k -> new ArrayList<>()).add(cmd);
    }
    Map<Category, List<CmdInfo>> byCatUnmod = new HashMap<>();
    for (Category cat : Category.values()) {
      List<CmdInfo> list = byCat.getOrDefault(cat, Collections.emptyList());
      byCatUnmod.put(cat, Collections.unmodifiableList(new ArrayList<>(list)));
    }
    BY_CATEGORY = Collections.unmodifiableMap(byCatUnmod);
  }

  /**
   * Loads the command names in the current language. Must be called by every activity that can be
   * started directly, before any other use of this class.
   */
  public static void init(Context context) {
    sResources = GameLanguage.wrap(context.getApplicationContext()).getResources();

    List<CmdInfo> sorted = new ArrayList<>(ALL_COMMANDS);
    Collections.sort(
        sorted,
        (a, b) -> {
          int catCompare = a.getCategory().compareTo(b.getCategory());
          if (catCompare != 0) return catCompare;
          return compareNames(a, b);
        });
    sAllSorted = Collections.unmodifiableList(sorted);

    List<CmdInfo> palette = new ArrayList<>();
    for (CmdInfo cmd : sorted) {
      if (isPaletteVisible(cmd)) {
        palette.add(cmd);
      }
    }
    sPaletteSorted = Collections.unmodifiableList(palette);
  }

  /** Compares names following the rules of the current language, for accented letters. */
  public static int compareNames(CmdInfo a, CmdInfo b) {
    return Collator.getInstance().compare(a.getDisplayName(), b.getDisplayName());
  }

  private static void add(String command, int nameResId, int descResId, Category cat) {
    CmdInfo info = new CmdInfo(command, nameResId, descResId, cat);
    COMMANDS.put(command, info);
    ALL_COMMANDS.add(info);
  }

  public static CmdInfo get(String command) {
    return COMMANDS.get(command);
  }

  public static List<CmdInfo> getAll() {
    return Collections.unmodifiableList(ALL_COMMANDS);
  }

  public static List<CmdInfo> getByCategory(Category category) {
    return BY_CATEGORY.getOrDefault(category, Collections.emptyList());
  }

  /** Returns commands sorted by category, then alphabetically within each category. */
  public static List<CmdInfo> getAllSorted() {
    return sAllSorted;
  }

  /**
   * Returns true if the command should appear in the command palette widget. Filters out
   * directional movement (covered by d-pad), save/quit (covered by sidebar), and version
   * (non-gameplay).
   */
  public static boolean isPaletteVisible(CmdInfo cmd) {
    return !HIDDEN_FROM_PALETTE.contains(cmd.getCommand());
  }

  /** Returns all palette-visible commands sorted by category and name. */
  public static List<CmdInfo> getPaletteSorted() {
    return sPaletteSorted;
  }
}
