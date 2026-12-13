package com.skript.autohotbar.client.rule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;

public final class WeaponEval {
   private WeaponEval() {
   }

   public static boolean matchesCategory(ItemStack stack, WeaponCategory cat) {
      if (stack.isEmpty()) {
         return false;
      }

      return switch (cat) {
         case SWORD -> stack.is(ItemTags.SWORDS);
         case AXE -> stack.is(ItemTags.AXES);
         case PICKAXE -> stack.is(ItemTags.PICKAXES);
         case SHOVEL -> stack.is(ItemTags.SHOVELS);
         case HOE -> stack.is(ItemTags.HOES);
         case BOW -> stack.is(Items.BOW);
         case CROSSBOW -> stack.is(Items.CROSSBOW);
         case MACE -> stack.is(Items.MACE);
         case TRIDENT -> stack.is(Items.TRIDENT);
         case SPEAR -> {
            Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            yield id != null && id.getPath().endsWith("_spear");
         }
         case BLOCK -> stack.getItem() instanceof BlockItem;
         case RAIL -> railRank(stack) > 0;
      };
   }

   public static double score(ItemStack stack, WeaponCategory cat, WeaponVariant variant) {
      if (!matchesCategory(stack, cat)) {
         return Double.NEGATIVE_INFINITY;
      }

      return switch (variant) {
         case BEST -> dps(stack, cat);
         case ANY_RAIL -> railRank(stack);
         case HIGHEST_DURABILITY -> remainingDurability(stack);
         case FASTEST -> miningSpeed(stack, cat);
         case BEST_MATERIAL -> materialRank(stack);
         case BREACH -> requireEnch(stack, Enchantments.BREACH);
         case DENSITY -> requireEnch(stack, Enchantments.DENSITY);
         case IMPALING -> requireEnch(stack, Enchantments.IMPALING);
         case LOYALTY -> requireEnch(stack, Enchantments.LOYALTY);
         case RIPTIDE -> requireEnch(stack, Enchantments.RIPTIDE);
         case CHANNELING -> requireEnch(stack, Enchantments.CHANNELING);
         case LUNGE -> requireEnch(stack, Enchantments.LUNGE);
         case HARDEST -> blockHardness(stack);
         case SOFTEST -> -blockHardness(stack);
         case MOST_AMOUNT -> stack.getCount();
         case BLAST_RESISTANT -> blockBlastResistance(stack);
         case LUMINOUS -> blockLuminance(stack);
      };
   }

   private static int railRank(ItemStack stack) {
      if (stack.is(Items.POWERED_RAIL)) return 4;
      if (stack.is(Items.ACTIVATOR_RAIL)) return 3;
      if (stack.is(Items.DETECTOR_RAIL)) return 2;
      return stack.is(Items.RAIL) ? 1 : 0;
   }

   private static double blockHardness(ItemStack stack) {
      if (stack.getItem() instanceof BlockItem bi) {
         Block var5 = bi.getBlock();

         try {
            return var5.defaultDestroyTime();
         } catch (Exception e) {
            return 0.0;
         }
      } else {
         return Double.NEGATIVE_INFINITY;
      }
   }

   private static double blockBlastResistance(ItemStack stack) {
      if (stack.getItem() instanceof BlockItem bi) {
         Block var5 = bi.getBlock();

         try {
            return var5.getExplosionResistance();
         } catch (Exception e) {
            return 0.0;
         }
      } else {
         return Double.NEGATIVE_INFINITY;
      }
   }

   private static double blockLuminance(ItemStack stack) {
      if (stack.getItem() instanceof BlockItem bi) {
         Block var5 = bi.getBlock();

         try {
            return var5.defaultBlockState().getLightEmission();
         } catch (Exception e) {
            return 0.0;
         }
      } else {
         return Double.NEGATIVE_INFINITY;
      }
   }

   private static double dps(ItemStack stack, WeaponCategory cat) {
      double base = baseDamage(stack, cat);
      double sharp = enchLevel(stack, Enchantments.SHARPNESS);
      double sharpBonus = sharp > 0.0 ? 0.5 + 0.5 * sharp : 0.0;
      switch (cat) {
         case BOW:
            double power = enchLevel(stack, Enchantments.POWER);
            double arrow = 5.0;
            double powerBonus = power > 0.0 ? arrow * (0.25 * power + 0.25) : 0.0;
            return arrow + powerBonus;
         case CROSSBOW:
            double quickCharge = enchLevel(stack, Enchantments.QUICK_CHARGE);
            double piercing = enchLevel(stack, Enchantments.PIERCING);
            return 9.0 + 0.5 * quickCharge + 0.25 * piercing;
         case MACE:
            double density = enchLevel(stack, Enchantments.DENSITY);
            double breach = enchLevel(stack, Enchantments.BREACH);
            return base + sharpBonus + 0.5 * density + 0.5 * breach;
         case TRIDENT:
            double impaling = enchLevel(stack, Enchantments.IMPALING);
            return base + sharpBonus + 0.625 * impaling;
         case SPEAR:
            double lunge = enchLevel(stack, Enchantments.LUNGE);
            return base + sharpBonus + 0.25 * lunge;
         default:
            return (base + sharpBonus) * attackSpeed(stack, cat);
      }
   }

   private static double baseDamage(ItemStack stack, WeaponCategory cat) {
      int matBonus = switch (materialRank(stack)) {
         case 0 -> 0;
         case 1 -> 0;
         case 2 -> 1;
         case 3 -> 1;
         case 4 -> 2;
         case 5 -> 3;
         case 6 -> 4;
         default -> 0;
      };

      return switch (cat) {
         case SWORD -> 4 + matBonus;
         case AXE -> 5 + matBonus + (matBonus > 0 ? 1 : 0);
         case PICKAXE -> 1 + matBonus;
         case SHOVEL -> 1.5 + matBonus;
         case HOE -> 0 + matBonus;
         case BOW, CROSSBOW -> 0.0;
         case MACE -> 6.0;
         case TRIDENT -> 8.0;
         case SPEAR -> 5 + matBonus;
         case BLOCK, RAIL -> 0.0;
      };
   }

   private static double attackSpeed(ItemStack stack, WeaponCategory cat) {
      int rank = materialRank(stack);

      return switch (cat) {
         case SWORD -> 1.6;
         case AXE -> rank >= 3 ? 1.0 : 0.8;
         case PICKAXE -> 1.2;
         case SHOVEL -> 1.0;
         case HOE -> {
            switch (rank) {
               case 2:
                  yield 2.0;
               case 3:
               case 4:
                  yield 3.0;
               case 5:
               case 6:
                  yield 4.0;
               default:
                  yield 1.0;
            }
         }
         case BOW, CROSSBOW -> 1.0;
         case MACE -> 0.9;
         case TRIDENT -> 1.1;
         case SPEAR -> 1.0;
         case BLOCK, RAIL -> 1.0;
      };
   }

   private static double miningSpeed(ItemStack stack, WeaponCategory cat) {
      double base = switch (materialRank(stack)) {
         case 0 -> 2.0;
         case 1 -> 12.0;
         case 2 -> 4.0;
         case 3 -> 5.0;
         case 4 -> 6.0;
         case 5 -> 8.0;
         case 6 -> 9.0;
         default -> 1.0;
      };
      int eff = enchLevel(stack, Enchantments.EFFICIENCY);
      double effBonus = eff > 0 ? eff * eff + 1 : 0.0;
      return base + effBonus;
   }

   public static int materialRank(ItemStack stack) {
      Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
      String s = id == null ? "" : id.getPath();
      if (s.startsWith("netherite_")) {
         return 6;
      } else if (s.startsWith("diamond_")) {
         return 5;
      } else if (s.startsWith("iron_")) {
         return 4;
      } else if (s.startsWith("copper_")) {
         return 3;
      } else if (s.startsWith("stone_")) {
         return 2;
      } else if (s.startsWith("golden_")) {
         return 1;
      } else {
         return s.startsWith("wooden_") ? 0 : -1;
      }
   }

   private static double remainingDurability(ItemStack stack) {
      int max = stack.getMaxDamage();
      return max <= 0 ? 0.0 : max - stack.getDamageValue();
   }

   public static String stackSignature(ItemStack stack) {
      Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
      StringBuilder sb = new StringBuilder();
      sb.append(id == null ? "?" : id.toString());
      sb.append('|');
      ItemEnchantments comp = stack.getEnchantments();
      if (comp != null && !comp.isEmpty()) {
         List<String> parts = new ArrayList<>();

         for (Holder<Enchantment> e : comp.keySet()) {
            Identifier eid = e.unwrapKey().<Identifier>map(ResourceKey::identifier).orElse(null);
            parts.add((eid == null ? "?" : eid.toString()) + ":" + comp.getLevel(e));
         }

         Collections.sort(parts);
         sb.append(String.join(",", parts));
      }

      return sb.toString();
   }

   public static double requireEnch(ItemStack stack, ResourceKey<Enchantment> key) {
      int lvl = enchLevel(stack, key);
      return lvl > 0 ? lvl : Double.NEGATIVE_INFINITY;
   }

   public static int enchLevel(ItemStack stack, ResourceKey<Enchantment> key) {
      ItemEnchantments comp = stack.getEnchantments();
      if (comp != null && !comp.isEmpty() && key != null) {
         Identifier wantId = key.identifier();

         for (Holder<Enchantment> entry : comp.keySet()) {
            Identifier id = entry.unwrapKey().<Identifier>map(ResourceKey::identifier).orElse(null);
            if (wantId.equals(id)) {
               return comp.getLevel(entry);
            }
         }

         return 0;
      } else {
         return 0;
      }
   }
}
