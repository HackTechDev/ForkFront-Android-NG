package com.tbd.forkfront.equipment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EquipmentTest {
  @Test
  public void readsTheSlots() {
    String[] slots = new String[Equipment.Slot.values().length];
    slots[Equipment.Slot.HEAD.ordinal()] = "812\td\tun casque +1";
    slots[Equipment.Slot.CHAINED.ordinal()] = "900\t \tun lourd boulet";
    Equipment equipment = new Equipment(slots);
    Equipment.Item head = equipment.get(Equipment.Slot.HEAD);
    assertEquals(812, head.tile);
    assertEquals('d', head.letter);
    assertEquals("un casque +1", head.name);
    assertEquals(' ', equipment.get(Equipment.Slot.CHAINED).letter);
    assertNull(equipment.get(Equipment.Slot.FEET));
  }

  @Test
  public void missingSlotsAreEmpty() {
    assertNull(new Equipment(new String[0]).get(Equipment.Slot.WEAPON));
  }
}
