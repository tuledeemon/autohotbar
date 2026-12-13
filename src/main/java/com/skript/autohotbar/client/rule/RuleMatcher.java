package com.skript.autohotbar.client.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class RuleMatcher {
   private RuleMatcher() {
   }

   public static int findBestSlot(ItemRule rule, List<ItemStack> stacks, boolean[] skip, Set<String> claimedIds) {
      return findBestSlot(rule, stacks, skip, claimedIds, -1, false);
   }

   public static int findBestSlot(ItemRule rule, List<ItemStack> stacks, boolean[] skip, Set<String> claimedIds, int preferred, boolean allowEquivalent) {
      if (rule == null) {
         return -1;
      }

      return switch (rule.kind) {
         case SPECIFIC, WEAPON -> {
            int best = -1;
            double bestScore = Double.NEGATIVE_INFINITY;
            Item specific = rule.kind == ItemRule.Kind.SPECIFIC ? parseItem(rule.itemId) : null;
            for (int i = 0; i < stacks.size(); i++) {
               if (skip[i]) {
                  continue;
               }
               ItemStack stack = stacks.get(i);
               double score = score(rule, stack, specific);
               if (score == Double.NEGATIVE_INFINITY) {
                  continue;
               }
               if (!allowEquivalent && !rule.allowEquivalentStacks && claimedIds.contains(WeaponEval.stackSignature(stack))) {
                  continue;
               }
               if (score > bestScore || score == bestScore && i == preferred) {
                  bestScore = score;
                  best = i;
               }
            }
            yield best;
         }
         case CONDITIONAL, EMPTY -> -1;
      };
   }

   public static double score(ItemRule rule, ItemStack stack) {
      return score(rule, stack, rule.kind == ItemRule.Kind.SPECIFIC ? parseItem(rule.itemId) : null);
   }

   private static double score(ItemRule rule, ItemStack stack, Item specific) {
      if (stack.isEmpty()) {
         return Double.NEGATIVE_INFINITY;
      }
      if (rule.kind == ItemRule.Kind.WEAPON) {
         return WeaponEval.score(stack, rule.weaponCategory, rule.weaponVariant);
      }
      if (rule.kind != ItemRule.Kind.SPECIFIC || specific == null || !stack.is(specific)) {
         return Double.NEGATIVE_INFINITY;
      }
      ItemEnchantments ench = stack.getEnchantments();
      if (rule.mustBeEnchanted && (ench == null || ench.isEmpty())) {
         return Double.NEGATIVE_INFINITY;
      }
      return rule.requiredEnchants == null || meetsEnchantRequirements(stack, rule.requiredEnchants) ? 0 : Double.NEGATIVE_INFINITY;
   }

   private static boolean meetsEnchantRequirements(ItemStack s, Map<String, Integer> required) {
      for (Entry<String, Integer> e : required.entrySet()) {
         Identifier id;
         try {
            id = Identifier.parse(e.getKey());
         } catch (Exception ex) {
            return false;
         }

         ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, id);
         int level = WeaponEval.enchLevel(s, key);
         if (level < e.getValue()) {
            return false;
         }
      }

      return true;
   }

   public static Item parseItem(String id) {
      if (id != null && !id.isBlank()) {
         try {
            Identifier ident = id.contains(":") ? Identifier.parse(id) : Identifier.fromNamespaceAndPath("minecraft", id);
            Item it = (Item)BuiltInRegistries.ITEM.getValue(ident);
            return it == Items.AIR && !ident.getPath().equals("air") ? null : it;
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }
}
