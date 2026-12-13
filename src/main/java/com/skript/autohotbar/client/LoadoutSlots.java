package com.skript.autohotbar.client;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;

public final class LoadoutSlots {
   public static final int HOTBAR_SIZE = 9;
   public static final int OFFHAND = HOTBAR_SIZE;
   public static final int TARGET_COUNT = HOTBAR_SIZE + 1;
   public static final int OFFHAND_SOURCE = 36;
   public static final int SOURCE_COUNT = OFFHAND_SOURCE + 1;

   private LoadoutSlots() {}

   public static int destination(int target) {
      return target == OFFHAND ? OFFHAND_SOURCE : target;
   }

   public static int inventoryIndex(int source) {
      return source == OFFHAND_SOURCE ? Inventory.SLOT_OFFHAND : source;
   }

   public static int menuIndex(int source) {
      if (source == OFFHAND_SOURCE) {
         return InventoryMenu.SHIELD_SLOT;
      }
      return source < HOTBAR_SIZE ? InventoryMenu.USE_ROW_SLOT_START + source : source;
   }

   public static String label(int target) {
      return target == OFFHAND ? "Offhand" : "Slot " + (target + 1);
   }
}
