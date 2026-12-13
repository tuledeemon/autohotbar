package com.skript.autohotbar.client;

import com.skript.autohotbar.client.rule.ItemRule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class LayoutMerge {
   public static final int KIT_LIMIT = 9;
   public static final int RESERVED_RULES = KIT_LIMIT * 2;

   private LayoutMerge() {}

   public static List<Integer> kitIndexes(List<Layout> layouts) {
      List<Integer> kits = new ArrayList<>();
      for (int kit = 0; kit < Math.min(layouts.size(), KIT_LIMIT); kit++) {
         Layout layout = layouts.get(kit);
         if (layout != null && layout.slots.stream().flatMap(slot -> slot.rules.stream()).anyMatch(rule -> rule != null)) {
            kits.add(kit);
         }
      }
      return kits;
   }

   public static List<CoreRule> coreChoices(Layout layout) {
      List<CoreRule> choices = new ArrayList<>();
      for (int slot = 0; slot < layout.slots.size(); slot++) {
         List<ItemRule> rules = layout.slots.get(slot).rules;
         for (int index = 0; index < rules.size(); index++) {
            ItemRule rule = rules.get(index);
            if (rule != null && (rule.kind == ItemRule.Kind.SPECIFIC || rule.kind == ItemRule.Kind.WEAPON)) {
               choices.add(new CoreRule(slot, index));
            }
         }
      }
      return choices;
   }

   public static List<Config.SlotConfig> merge(List<Layout> layouts, Map<Integer, CoreRule> cores) {
      List<Integer> kits = kitIndexes(layouts);
      if (kits.isEmpty()) {
         throw new IllegalArgumentException("Create at least one layout with rules first.");
      }
      List<Config.SlotConfig> merged = new Config().slots;
      for (Config.SlotConfig slot : merged) {
         for (int i = 0; i < RESERVED_RULES; i++) {
            slot.rules.add(null);
         }
      }

      for (int kit : kits) {
         Layout layout = layouts.get(kit);
         CoreRule core = cores.get(kit);
         if (!coreChoices(layout).contains(core)) {
            throw new IllegalArgumentException("Choose a core item rule for " + layout.name + ".");
         }
         mergeKit(merged, layout, kit, core);
      }
      return merged;
   }

   private static void mergeKit(List<Config.SlotConfig> merged, Layout layout, int kit, CoreRule anchor) {
      List<int[]> indexes = new ArrayList<>(LoadoutSlots.TARGET_COUNT);
      for (int slot = 0; slot < LoadoutSlots.TARGET_COUNT; slot++) {
         List<ItemRule> original = layout.slots.get(slot).rules;
         List<ItemRule> output = merged.get(slot).rules;
         int[] map = new int[original.size()];
         Arrays.fill(map, -1);
         int first = -1;
         for (int index = 0; index < original.size(); index++) {
            ItemRule rule = original.get(index);
            if (rule == null) {
               continue;
            }
            boolean core = slot == anchor.slot && index == anchor.rule;
            int destination;
            if (core) {
               destination = kit;
            } else if (first < 0 && slot != anchor.slot) {
               destination = KIT_LIMIT + kit;
            } else {
               destination = output.size();
               output.add(null);
            }
            ItemRule copy = rule.copy();
            copy.kitCore = core;
            copy.linkedOnly = !core;
            copy.mergedKit = kit;
            copy.nextRule = -1;
            output.set(destination, copy);
            if (first >= 0) {
               output.get(first).nextRule = destination;
            }
            first = destination;
            map[index] = destination;
         }
         indexes.add(map);

         if (slot != anchor.slot) {
            ItemRule dispatch = ItemRule.conditional();
            dispatch.mergedKit = kit;
            dispatch.condSlot = anchor.slot;
            dispatch.condRule = kit;
            dispatch.thenSlot = slot;
            dispatch.thenRule = KIT_LIMIT + kit;
            dispatch.thenAction = first < 0 ? ItemRule.Action.STOP : ItemRule.Action.USE_RULE;
            dispatch.elseAction = ItemRule.Action.PROCEED;
            output.set(kit, dispatch);
         }
      }

      for (int slot = 0; slot < indexes.size(); slot++) {
         for (int destination : indexes.get(slot)) {
            if (destination < 0) {
               continue;
            }
            ItemRule rule = merged.get(slot).rules.get(destination);
            if (rule.kind == ItemRule.Kind.CONDITIONAL) {
               rule.condRule = remap(indexes, rule.condSlot, rule.condRule);
               rule.thenRule = remap(indexes, rule.thenSlot, rule.thenRule);
               rule.elseRule = remap(indexes, rule.elseSlot, rule.elseRule);
            }
         }
      }
   }

   private static int remap(List<int[]> indexes, int slot, int rule) {
      if (slot < 0 || slot >= indexes.size()) {
         return ItemRule.MISSING_REFERENCE;
      }
      int[] map = indexes.get(slot);
      return rule >= 0 && rule < map.length && map[rule] >= 0 ? map[rule] : ItemRule.MISSING_REFERENCE;
   }

   public record CoreRule(int slot, int rule) {}
}
