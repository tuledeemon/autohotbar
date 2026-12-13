package com.skript.autohotbar.client;

import com.skript.autohotbar.client.rule.ItemRule;
import com.skript.autohotbar.client.rule.RuleMatcher;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class HotbarRearranger {
   private HotbarRearranger() {}

   public static List<ItemStack> snapshot(Inventory inventory) {
      List<ItemStack> result = new ArrayList<>(LoadoutSlots.SOURCE_COUNT);
      for (int i = 0; i < LoadoutSlots.SOURCE_COUNT; i++) {
         result.add(inventory.getItem(LoadoutSlots.inventoryIndex(i)).copy());
      }
      return result;
   }

   public static Plan plan(Config config, List<ItemStack> inventory) {
      return new Planner(config.activeSlots(), inventory, false).plan();
   }

   public static void rearrange(Minecraft mc) {
      if (mc == null || mc.player == null || mc.gameMode == null) {
         return;
      }
      Config cfg = ConfigManager.get();
      if (!cfg.enabled) {
         actionBar(mc, "AutoHotbar disabled");
         return;
      }

      LocalPlayer player = mc.player;
      if (player.isSpectator() || player.containerMenu != player.inventoryMenu) {
         return;
      }

      Inventory inventory = player.getInventory();
      List<ItemStack> snapshot = snapshot(inventory);
      Plan plan = plan(cfg, snapshot);
      if (!plan.anyInventoryMatch && cfg.complexity == Config.Complexity.SIMPLE && cfg.mode == Config.Mode.AUTO
         && mc.gameMode.getPlayerMode() == GameType.CREATIVE && mc.level != null) {
         List<ItemStack> candidates = CreativeLoadout.candidates(cfg.activeSlots(), mc.level);
         Plan creativePlan = new Planner(cfg.activeSlots(), candidates, true).plan();
         int generated = 0;
         for (int target = 0; target < creativePlan.desired.length; target++) {
            int match = creativePlan.desired[target];
            if (match >= 0) {
               int destination = LoadoutSlots.destination(target);
               ItemStack stack = candidates.get(match).copy();
               inventory.setItem(LoadoutSlots.inventoryIndex(destination), stack);
               mc.gameMode.handleCreativeModeItemAdd(stack, LoadoutSlots.menuIndex(destination));
               generated++;
            }
         }
         actionBar(mc, generated == 0 ? "No items could be generated for this layout" : "Created " + generated + " loadout stacks");
         return;
      }

      int[] originAt = new int[LoadoutSlots.SOURCE_COUNT];
      int[] currentOf = new int[originAt.length];
      for (int i = 0; i < originAt.length; i++) {
         originAt[i] = currentOf[i] = i;
      }
      int swaps = 0;
      for (int target = 0; target < plan.desired.length; target++) {
         int origin = plan.desired[target];
         if (origin < 0) {
            continue;
         }
         int destination = LoadoutSlots.destination(target);
         int current = currentOf[origin];
         if (current == destination) {
            continue;
         }

         int button = target == LoadoutSlots.OFFHAND ? Inventory.SLOT_OFFHAND : target;
         mc.gameMode.handleContainerInput(player.inventoryMenu.containerId, LoadoutSlots.menuIndex(current), button, ContainerInput.SWAP, player);
         int displaced = originAt[destination];
         originAt[current] = displaced;
         originAt[destination] = origin;
         currentOf[displaced] = current;
         currentOf[origin] = destination;
         swaps++;
      }

      actionBar(mc, swaps == 0 ? "No hotbar changes" : "Loadout applied (" + swaps + (swaps == 1 ? " swap)" : " swaps)"));
   }

   private static void actionBar(Minecraft mc, String text) {
      mc.gui.hud.setOverlayMessage(Component.literal(text), false);
   }

   public static final class Plan {
      public final int[] desired;
      public final boolean anyInventoryMatch;

      private Plan(int[] desired, boolean anyInventoryMatch) {
         this.desired = desired;
         this.anyInventoryMatch = anyInventoryMatch;
      }
   }

   private static final class Planner {
      private final List<Config.SlotConfig> slots;
      private final List<ItemStack> items;
      private final boolean creative;
      private final boolean[] used;
      private final boolean[] filled = new boolean[LoadoutSlots.TARGET_COUNT];
      private final int[] desired = new int[LoadoutSlots.TARGET_COUNT];
      private final boolean[][] matches = new boolean[LoadoutSlots.TARGET_COUNT][];
      private int activeKit = -1;
      private int ruleCount;

      private Planner(List<Config.SlotConfig> slots, List<ItemStack> items, boolean creative) {
         this.slots = slots;
         this.items = items;
         this.creative = creative;
         this.used = new boolean[items.size()];
         Arrays.fill(this.desired, -1);
      }

      private Plan plan() {
         boolean anyMatch = false;
         for (int slot = 0; slot < slots.size(); slot++) {
            List<ItemRule> rules = slots.get(slot).rules;
            matches[slot] = new boolean[rules.size()];
            ruleCount = Math.max(ruleCount, rules.size());
            for (int i = 0; i < rules.size(); i++) {
               ItemRule rule = rules.get(i);
               if (rule == null || rule.kind != ItemRule.Kind.SPECIFIC && rule.kind != ItemRule.Kind.WEAPON) {
                  continue;
               }
               if (RuleMatcher.findBestSlot(rule, items, used, Set.of()) >= 0) {
                  matches[slot][i] = true;
                  anyMatch = true;
                  if (rule.kitCore && rule.mergedKit >= 0 && (activeKit < 0 || rule.mergedKit < activeKit)) {
                     activeKit = rule.mergedKit;
                  }
               }
            }
         }

         for (int pass = 0; pass < 16; pass++) {
            boolean changed = false;
            for (int slot = 0; slot < slots.size(); slot++) {
               List<ItemRule> rules = slots.get(slot).rules;
               for (int i = 0; i < rules.size(); i++) {
                  ItemRule rule = rules.get(i);
                  if (rule == null || rule.kind != ItemRule.Kind.CONDITIONAL) {
                     continue;
                  }
                  boolean value = conditionalMatched(rule, 0);
                  changed |= value != matches[slot][i];
                  matches[slot][i] = value;
               }
            }
            if (!changed) {
               break;
            }
         }

         for (int priority = 0; priority < ruleCount; priority++) {
            // Assign the winning core before other slots compete for the same physical stack.
            if (priority == activeKit) {
               for (int target = 0; target < slots.size(); target++) {
                  ItemRule rule = ruleAt(target, priority);
                  if (!filled[target] && rule != null && rule.kitCore && rule.mergedKit == activeKit) {
                     resolve(rule, target, priority, 0);
                  }
               }
            }
            for (int target = 0; target < slots.size(); target++) {
               ItemRule rule = ruleAt(target, priority);
               if (filled[target] || rule == null || rule.linkedOnly || rule.mergedKit >= 0 && rule.mergedKit != activeKit) {
                  continue;
               }
               resolve(rule, target, priority, 0);
               if (rule.mergedKit >= 0) {
                  filled[target] = true;
               }
            }
         }
         return new Plan(desired, anyMatch);
      }

      private boolean conditionalMatched(ItemRule rule, int depth) {
         if (depth > 8) {
            return false;
         }
         boolean condition = matched(rule.condSlot, rule.condRule);
         ItemRule.Action action = condition ? rule.thenAction : rule.elseAction;
         if (action != ItemRule.Action.USE_RULE) {
            return false;
         }
         int slot = condition ? rule.thenSlot : rule.elseSlot;
         int index = condition ? rule.thenRule : rule.elseRule;
         ItemRule referenced = ruleAt(slot, index);
         if (referenced == null) {
            return false;
         }
         return referenced.kind == ItemRule.Kind.CONDITIONAL
            ? conditionalMatched(referenced, depth + 1)
            : matched(slot, index);
      }

      private void resolve(ItemRule rule, int target, int priority, int depth) {
         if (rule == null || depth > 8) {
            return;
         }
         switch (rule.kind) {
            case SPECIFIC, WEAPON -> {
               // Identical items may fill several slots: `used` already stops one physical stack
               // from being placed twice, so a duplicate only lands when another stack exists.
               int preferred = creative ? -1 : LoadoutSlots.destination(target);
               int match = RuleMatcher.findBestSlot(rule, items, used, Set.of(), preferred, true);
               if (match >= 0) {
                  desired[target] = match;
                  used[match] = true;
                  matches[target][priority] = true;
                  filled[target] = true;
               }
            }
            case EMPTY -> filled[target] = true;
            case CONDITIONAL -> {
               boolean condition = matched(rule.condSlot, rule.condRule);
               ItemRule.Action action = condition ? rule.thenAction : rule.elseAction;
               if (action == ItemRule.Action.STOP) {
                  filled[target] = true;
               } else if (action == ItemRule.Action.USE_RULE) {
                  int slot = condition ? rule.thenSlot : rule.elseSlot;
                  int index = condition ? rule.thenRule : rule.elseRule;
                  ItemRule linked = ruleAt(slot, index);
                  resolve(linked, target, priority, depth + 1);
                  if (rule.mergedKit >= 0 && !rule.linkedOnly) {
                     int remaining = slots.get(slot).rules.size();
                     while (!filled[target] && linked != null && linked.nextRule >= 0 && remaining-- > 0) {
                        linked = ruleAt(slot, linked.nextRule);
                        resolve(linked, target, priority, depth + 1);
                     }
                  }
               }
            }
         }
      }

      private ItemRule ruleAt(int slot, int index) {
         if (slot < 0 || slot >= slots.size() || index < 0) {
            return null;
         }
         List<ItemRule> rules = slots.get(slot).rules;
         return index < rules.size() ? rules.get(index) : null;
      }

      private boolean matched(int slot, int index) {
         return slot >= 0 && slot < matches.length && index >= 0 && index < matches[slot].length && matches[slot][index];
      }
   }
}
