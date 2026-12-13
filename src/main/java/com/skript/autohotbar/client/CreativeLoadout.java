package com.skript.autohotbar.client;

import com.skript.autohotbar.client.rule.ItemRule;
import com.skript.autohotbar.client.rule.RuleMatcher;
import com.skript.autohotbar.client.rule.WeaponEval;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

final class CreativeLoadout {
   private CreativeLoadout() {}

   static List<ItemStack> candidates(List<Config.SlotConfig> slots, ClientLevel level) {
      RegistryLookup<Enchantment> registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      List<ItemStack> result = new ArrayList<>();
      for (Config.SlotConfig slot : slots) {
         for (ItemRule rule : slot.rules) {
            if (rule != null && (rule.kind == ItemRule.Kind.SPECIFIC || rule.kind == ItemRule.Kind.WEAPON)) {
               ItemStack stack = generate(rule, registry, level);
               if (!stack.isEmpty()) {
                  result.add(stack);
               }
            }
         }
      }
      return result;
   }

   private static ItemStack generate(ItemRule rule, RegistryLookup<Enchantment> registry, ClientLevel level) {
      if (rule.kind == ItemRule.Kind.SPECIFIC) {
         Item item = RuleMatcher.parseItem(rule.itemId);
         if (item == null) {
            return ItemStack.EMPTY;
         }
         return makeStack(item, rule, registry, level);
      }

      ItemStack best = ItemStack.EMPTY;
      double bestScore = Double.NEGATIVE_INFINITY;
      for (Item item : BuiltInRegistries.ITEM) {
         if (!WeaponEval.matchesCategory(item.getDefaultInstance(), rule.weaponCategory)) {
            continue;
         }
         ItemStack candidate = makeStack(item, rule, registry, level);
         double score = RuleMatcher.score(rule, candidate);
         if (score > bestScore) {
            bestScore = score;
            best = candidate;
         }
      }
      return best;
   }

   private static ItemStack makeStack(Item item, ItemRule rule, RegistryLookup<Enchantment> registry, ClientLevel level) {
      if (item == Items.AIR || !item.requiredFeatures().isSubsetOf(level.enabledFeatures())) {
         return ItemStack.EMPTY;
      }
      ItemStack stack = item.getDefaultInstance();
      Map<ResourceKey<Enchantment>, Integer> required = new LinkedHashMap<>();
      if (rule.kind == ItemRule.Kind.SPECIFIC) {
         for (var entry : rule.requiredEnchants.entrySet()) {
            Identifier id = Identifier.tryParse(entry.getKey());
            if (id == null || entry.getValue() == null) {
               return ItemStack.EMPTY;
            }
            required.put(ResourceKey.create(Registries.ENCHANTMENT, id), entry.getValue());
         }
      } else {
         ResourceKey<Enchantment> key = featuredEnchantment(rule);
         if (key != null) {
            required.put(key, Integer.MAX_VALUE);
         }
      }

      boolean densityMace = stack.is(Items.MACE) && required.containsKey(Enchantments.DENSITY);
      if (densityMace) {
         if (required.getOrDefault(Enchantments.WIND_BURST, 1) > 1) {
            return ItemStack.EMPTY;
         }
         required.put(Enchantments.WIND_BURST, 1);
      } else if (stack.is(Items.MACE) && required.containsKey(Enchantments.BREACH)
         && required.containsKey(Enchantments.WIND_BURST)) {
         return ItemStack.EMPTY;
      }

      List<Holder<Enchantment>> applied = new ArrayList<>();
      for (var entry : required.entrySet()) {
         Holder<Enchantment> holder = registry.get(entry.getKey()).orElse(null);
         if (!survivalCompatible(stack, applied, holder)) {
            return ItemStack.EMPTY;
         }
         int max = holder.value().getMaxLevel();
         int requested = entry.getValue();
         if (requested < 1 || requested != Integer.MAX_VALUE && requested > max) {
            return ItemStack.EMPTY;
         }
         stack.enchant(holder, densityMace && entry.getKey().equals(Enchantments.WIND_BURST) ? 1 : max);
         applied.add(holder);
      }

      if (rule.kind == ItemRule.Kind.WEAPON) {
         for (ResourceKey<Enchantment> key : bonusEnchantments(rule)) {
            addIfCompatible(stack, applied, registry, key);
         }
      } else if (rule.mustBeEnchanted && applied.isEmpty() && stack.getEnchantments().isEmpty()) {
         for (ResourceKey<Enchantment> key : List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.PROTECTION,
            Enchantments.SHARPNESS, Enchantments.EFFICIENCY, Enchantments.POWER, Enchantments.LURE)) {
            if (addIfCompatible(stack, applied, registry, key)) {
               break;
            }
         }
         if (applied.isEmpty()) {
            return ItemStack.EMPTY;
         }
      }
      stack.setCount(stack.getMaxStackSize());
      return stack;
   }

   private static ResourceKey<Enchantment> featuredEnchantment(ItemRule rule) {
      return switch (rule.weaponVariant) {
         case BREACH -> Enchantments.BREACH;
         case DENSITY -> Enchantments.DENSITY;
         case LUNGE -> Enchantments.LUNGE;
         case RIPTIDE -> Enchantments.RIPTIDE;
         case LOYALTY -> Enchantments.LOYALTY;
         case CHANNELING -> Enchantments.CHANNELING;
         case IMPALING -> Enchantments.IMPALING;
         case FASTEST -> Enchantments.EFFICIENCY;
         case BEST -> switch (rule.weaponCategory) {
            case SWORD, AXE -> Enchantments.SHARPNESS;
            case BOW -> Enchantments.POWER;
            case CROSSBOW -> Enchantments.QUICK_CHARGE;
            case MACE -> Enchantments.DENSITY;
            case TRIDENT -> Enchantments.IMPALING;
            case SPEAR -> Enchantments.LUNGE;
            default -> null;
         };
         default -> null;
      };
   }

   private static List<ResourceKey<Enchantment>> bonusEnchantments(ItemRule rule) {
      return switch (rule.weaponCategory) {
         case SWORD -> List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.LOOTING, Enchantments.SWEEPING_EDGE);
         case BOW -> List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.FLAME, Enchantments.PUNCH);
         case CROSSBOW -> List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.PIERCING);
         case TRIDENT -> List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.IMPALING, Enchantments.LOYALTY, Enchantments.CHANNELING);
         case AXE, PICKAXE, SHOVEL, HOE -> List.of(Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.EFFICIENCY);
         case MACE, SPEAR -> List.of(Enchantments.UNBREAKING, Enchantments.MENDING);
         default -> List.of();
      };
   }

   private static boolean addIfCompatible(ItemStack stack, List<Holder<Enchantment>> applied, RegistryLookup<Enchantment> registry, ResourceKey<Enchantment> key) {
      Holder<Enchantment> holder = registry.get(key).orElse(null);
      if (!survivalCompatible(stack, applied, holder)) {
         return false;
      }
      stack.enchant(holder, holder.value().getMaxLevel());
      applied.add(holder);
      return true;
   }

   private static boolean survivalCompatible(ItemStack stack, List<Holder<Enchantment>> applied, Holder<Enchantment> holder) {
      return holder != null && holder.unwrapKey().map(key -> key.identifier().getNamespace().equals("minecraft")).orElse(false)
         && holder.value().canEnchant(stack)
         && applied.stream().allMatch(other -> Enchantment.areCompatible(other, holder));
   }

}
