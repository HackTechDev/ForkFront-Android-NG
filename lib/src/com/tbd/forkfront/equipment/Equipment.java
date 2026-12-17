package com.tbd.forkfront.equipment;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.tbd.forkfront.R;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What the hero wears and wields, and what could be instead. */
class Equipment {
  /**
   * Same order as enum equip_slots in winandroid.c. Also the order on the page, three by line: as
   * facing the hero, whose right hand is on the left.
   */
  enum Slot {
    EYES(R.string.slot_eyes),
    HEAD(R.string.slot_head),
    NECK(R.string.slot_neck),
    CLOAK(R.string.slot_cloak),
    BODY(R.string.slot_body),
    SHIRT(R.string.slot_shirt),
    WEAPON(R.string.slot_weapon),
    HANDS(R.string.slot_hands),
    SHIELD(R.string.slot_shield),
    RIGHT_RING(R.string.slot_ring_right),
    FEET(R.string.slot_feet),
    LEFT_RING(R.string.slot_ring_left),
    SECOND_WEAPON(R.string.slot_second_weapon),
    CHAINED(R.string.slot_chained),
    QUIVER(R.string.slot_quiver);

    @StringRes final int label;

    Slot(@StringRes int label) {
      this.label = label;
    }
  }

  static class Item {
    final int tile;

    /** In the inventory, or a space if it is not there. */
    final char letter;

    final String name;

    Item(int tile, char letter, String name) {
      this.tile = tile;
      this.letter = letter;
      this.name = name;
    }

    String getLabel() {
      return letter == ' ' ? name : letter + " - " + name;
    }
  }

  private final Map<Slot, Item> mItems = new EnumMap<>(Slot.class);
  private final Map<Slot, List<Item>> mChoices = new EnumMap<>(Slot.class);

  /**
   * @param slots for each slot, what is there (or null) then what could be put there, as "tile,
   *     tab, letter, tab, name"
   */
  Equipment(String[][] slots) {
    for (Slot slot : Slot.values()) {
      String[] items = slots[slot.ordinal()];
      if (items[0] != null) mItems.put(slot, parse(items[0]));
      List<Item> choices = new ArrayList<>();
      for (int i = 1; i < items.length; i++) choices.add(parse(items[i]));
      mChoices.put(slot, choices);
    }
  }

  private static Item parse(String text) {
    String[] fields = text.split("\t", 3);
    return new Item(Integer.parseInt(fields[0]), fields[1].charAt(0), fields[2]);
  }

  @Nullable
  Item get(Slot slot) {
    return mItems.get(slot);
  }

  /** Objects of the inventory to propose: none if the slot has to be emptied first. */
  List<Item> getChoices(Slot slot) {
    boolean replace = slot == Slot.WEAPON || slot == Slot.QUIVER;
    return mItems.containsKey(slot) && !replace ? new ArrayList<>() : mChoices.get(slot);
  }
}
