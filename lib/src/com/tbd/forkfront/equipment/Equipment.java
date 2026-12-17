package com.tbd.forkfront.equipment;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.tbd.forkfront.R;
import java.util.EnumMap;
import java.util.Map;

/** What the hero wears and wields. */
class Equipment {
  /**
   * Same order as in GetEquipment() of winandroid.c. Also the order on the page, three by line: as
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
  }

  private final Map<Slot, Item> mItems = new EnumMap<>(Slot.class);

  /**
   * @param slots "tile, tab, letter, tab, name" for each slot, or null for an empty one
   */
  Equipment(String[] slots) {
    for (Slot slot : Slot.values()) {
      String text = slot.ordinal() < slots.length ? slots[slot.ordinal()] : null;
      if (text == null) continue;
      String[] fields = text.split("\t", 3);
      mItems.put(slot, new Item(Integer.parseInt(fields[0]), fields[1].charAt(0), fields[2]));
    }
  }

  @Nullable
  Item get(Slot slot) {
    return mItems.get(slot);
  }
}
