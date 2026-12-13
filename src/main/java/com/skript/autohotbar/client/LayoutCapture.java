package com.skript.autohotbar.client;

import com.skript.autohotbar.client.rule.ItemRule;
import com.skript.autohotbar.client.rule.WeaponCategory;
import com.skript.autohotbar.client.rule.WeaponEval;
import com.skript.autohotbar.client.rule.WeaponVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

public final class LayoutCapture {
   private LayoutCapture() {}

   public static Layout capture(String name, Inventory inventory) {
      Layout layout = new Layout(name, "minecraft:stone");
      boolean iconSet = false;
      for (int target = 0; target < LoadoutSlots.TARGET_COUNT; target++) {
         ItemStack stack = inventory.getItem(LoadoutSlots.inventoryIndex(LoadoutSlots.destination(target)));
         if (stack.isEmpty()) {
            continue;
         }
         if (!iconSet) {
            layout.iconItemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            iconSet = true;
         }
         layout.slots.get(target).rules.add(ruleFor(stack));
      }
      return layout;
   }

   public static ItemRule ruleFor(ItemStack stack) {
      for (WeaponCategory category : WeaponCategory.values()) {
         if (category != WeaponCategory.BLOCK && WeaponEval.matchesCategory(stack, category)) {
            ItemRule rule = ItemRule.weapon(category, variantFor(stack, category));
            rule.allowEquivalentStacks = true;
            return rule;
         }
      }
      ItemRule rule = ItemRule.specific(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), false);
      rule.allowEquivalentStacks = true;
      return rule;
   }

   private static WeaponVariant variantFor(ItemStack stack, WeaponCategory category) {
      return switch (category) {
         case MACE -> {
            if (WeaponEval.enchLevel(stack, Enchantments.BREACH) > 0) yield WeaponVariant.BREACH;
            if (WeaponEval.enchLevel(stack, Enchantments.DENSITY) > 0) yield WeaponVariant.DENSITY;
            yield WeaponVariant.BEST;
         }
         case TRIDENT -> {
            if (WeaponEval.enchLevel(stack, Enchantments.RIPTIDE) > 0) yield WeaponVariant.RIPTIDE;
            if (WeaponEval.enchLevel(stack, Enchantments.CHANNELING) > 0) yield WeaponVariant.CHANNELING;
            if (WeaponEval.enchLevel(stack, Enchantments.LOYALTY) > 0) yield WeaponVariant.LOYALTY;
            if (WeaponEval.enchLevel(stack, Enchantments.IMPALING) > 0) yield WeaponVariant.IMPALING;
            yield WeaponVariant.BEST;
         }
         case SPEAR -> WeaponEval.enchLevel(stack, Enchantments.LUNGE) > 0 ? WeaponVariant.LUNGE : WeaponVariant.BEST;
         case AXE, PICKAXE, SHOVEL, HOE ->
            WeaponEval.enchLevel(stack, Enchantments.EFFICIENCY) > 0 ? WeaponVariant.FASTEST : WeaponVariant.BEST;
         case RAIL -> WeaponVariant.ANY_RAIL;
         default -> WeaponVariant.BEST;
      };
   }
}
