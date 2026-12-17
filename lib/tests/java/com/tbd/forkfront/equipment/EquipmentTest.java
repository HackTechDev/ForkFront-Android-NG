package com.tbd.forkfront.equipment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class EquipmentTest {
  private String[][] mSlots;

  @Before
  public void setUp() {
    mSlots = new String[Equipment.Slot.values().length][1];
  }

  private void set(Equipment.Slot slot, String... items) {
    mSlots[slot.ordinal()] = items;
  }

  @Test
  public void readsTheSlots() {
    set(Equipment.Slot.HEAD, "812\td\tun casque +1");
    set(Equipment.Slot.CHAINED, "900\t \tun lourd boulet");
    Equipment equipment = new Equipment(mSlots);
    Equipment.Item head = equipment.get(Equipment.Slot.HEAD);
    assertEquals(812, head.tile);
    assertEquals('d', head.letter);
    assertEquals("d - un casque +1", head.getLabel());
    assertEquals("un lourd boulet", equipment.get(Equipment.Slot.CHAINED).getLabel());
    assertNull(equipment.get(Equipment.Slot.FEET));
  }

  @Test
  public void proposesObjectsForAnEmptySlot() {
    set(Equipment.Slot.FEET, null, "5\tk\tdes bottes", "6\tm\tdes sandales");
    Equipment equipment = new Equipment(mSlots);
    assertNull(equipment.get(Equipment.Slot.FEET));
    assertEquals(2, equipment.getChoices(Equipment.Slot.FEET).size());
    assertEquals('m', equipment.getChoices(Equipment.Slot.FEET).get(1).letter);
    assertTrue(equipment.getChoices(Equipment.Slot.HEAD).isEmpty());
  }

  @Test
  public void onlyReplacesWhatIsHeld() {
    set(Equipment.Slot.HEAD, "1\ta\tun casque", "2\tb\tun chapeau");
    set(Equipment.Slot.WEAPON, "3\tc\tune dague", "4\td\tun sabre");
    Equipment equipment = new Equipment(mSlots);
    assertTrue(equipment.getChoices(Equipment.Slot.HEAD).isEmpty());
    assertEquals(1, equipment.getChoices(Equipment.Slot.WEAPON).size());
  }
}
