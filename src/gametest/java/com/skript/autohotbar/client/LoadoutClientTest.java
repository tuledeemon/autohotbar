package com.skript.autohotbar.client;

import com.skript.autohotbar.client.rule.ItemRule;
import com.skript.autohotbar.client.rule.WeaponCategory;
import com.skript.autohotbar.client.rule.WeaponEval;
import com.skript.autohotbar.client.rule.WeaponVariant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;

public final class LoadoutClientTest implements FabricClientGameTest {
   @Override
   public void runTest(ClientGameTestContext context) {
      try (var world = context.worldBuilder().create()) {
         var connection = world.getConnection();
         var server = world.getServer();
         connection.waitForChunksDownload();

         context.runOnClient(LoadoutClientTest::checkMergeAndCapture);
         Config config = new Config();
         config.complexity = Config.Complexity.SIMPLE;
         Layout layout = config.layouts.getFirst();
         layout.slots.get(0).rules.add(ItemRule.weapon(WeaponCategory.SWORD, WeaponVariant.BEST));
         layout.slots.get(1).rules.add(ItemRule.specific("minecraft:golden_apple", false));
         layout.slots.get(2).rules.add(ItemRule.weapon(WeaponCategory.RAIL, WeaponVariant.ANY_RAIL));
         layout.slots.get(3).rules.add(ItemRule.specific("minecraft:command_block", false));
         layout.slots.get(4).rules.add(ItemRule.weapon(WeaponCategory.MACE, WeaponVariant.BREACH));
         layout.slots.get(5).rules.add(ItemRule.specific("minecraft:elytra", false));
         ItemRule excessiveSharpness = ItemRule.specific("minecraft:diamond_sword", true);
         excessiveSharpness.requiredEnchants.put("minecraft:sharpness", 6);
         layout.slots.get(6).rules.add(excessiveSharpness);
         layout.slots.get(6).rules.add(ItemRule.specific("minecraft:bread", false));
         layout.slots.get(7).rules.add(ItemRule.weapon(WeaponCategory.MACE, WeaponVariant.DENSITY));
         layout.slots.get(LoadoutSlots.OFFHAND).rules.add(ItemRule.specific("minecraft:shield", false));
         context.runOnClient(client -> ConfigManager.apply(config));

         server.runCommand("gamemode creative @a");
         server.runCommand("clear @a");
         server.runCommand("item replace entity @a inventory.0 with minecraft:golden_apple 3");
         connection.waitForClientboundPackets();
         context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.CREATIVE
            && client.player.getInventory().getItem(9).is(Items.GOLDEN_APPLE), 200);
         context.runOnClient(HotbarRearranger::rearrange);
         context.waitTicks(8);
         server.runOnServer(game -> {
            Inventory inventory = game.getPlayerList().getPlayers().getFirst().getInventory();
            require(inventory.getItem(1).is(Items.GOLDEN_APPLE) && inventory.getItem(1).getCount() == 3, "Existing apple should move");
            require(inventory.getItem(0).isEmpty() && inventory.getItem(2).isEmpty(), "One match should prevent generation");
            require(inventory.getItem(5).isEmpty(), "One match should also prevent Elytra creation");
            require(inventory.getItem(Inventory.SLOT_OFFHAND).isEmpty(), "One match should prevent offhand generation");
         });

         server.runCommand("clear @a");
         connection.waitForClientboundPackets();
         context.waitFor(client -> client.player.getInventory().getItem(1).isEmpty(), 200);
         // Exercise the regular R-wheel entry point as well as its numeric selection.
         context.getInput().pressKey(GLFW.GLFW_KEY_R);
         context.waitFor(client -> client.gui.screen() != null && client.gui.screen().getClass().getSimpleName().equals("WheelScreen"), 100);
         context.getInput().pressKey(GLFW.GLFW_KEY_1);
         context.waitFor(client -> client.player.getInventory().getItem(0).is(Items.NETHERITE_SWORD), 200);
         context.waitTicks(8);
         server.runOnServer(game -> {
            Inventory inventory = game.getPlayerList().getPlayers().getFirst().getInventory();
            ItemStack sword = inventory.getItem(0);
            require(WeaponEval.enchLevel(sword, Enchantments.SHARPNESS) == 5, "Best sword must have Sharpness V");
            require(WeaponEval.enchLevel(sword, Enchantments.MENDING) == 1, "Best sword must have Mending");
            require(inventory.getItem(1).getCount() == 64, "Generated apples should be a full stack");
            require(inventory.getItem(2).is(Items.POWERED_RAIL), "Generated rail should be powered");
            require(inventory.getItem(3).is(Items.COMMAND_BLOCK), "Creative can generate registered creative-only items");
            require(WeaponEval.enchLevel(inventory.getItem(4), Enchantments.BREACH) > 0, "Breach mace should be enchanted");
            require(WeaponEval.enchLevel(inventory.getItem(4), Enchantments.WIND_BURST) == 0, "Breach mace must not have Wind Burst");
            require(inventory.getItem(5).is(Items.ELYTRA) && inventory.getItem(5).getCount() == 1, "Creative generation should include Elytra");
            require(inventory.getItem(6).is(Items.BREAD), "An enchantment over the survival level must fall back");
            require(WeaponEval.enchLevel(inventory.getItem(7), Enchantments.DENSITY) > 0
               && WeaponEval.enchLevel(inventory.getItem(7), Enchantments.WIND_BURST) == 1, "Density mace should have Wind Burst I");
            require(inventory.getItem(Inventory.SLOT_OFFHAND).is(Items.SHIELD), "Generated shield should reach the server offhand");
         });

         server.runCommand("gamemode survival @a");
         server.runCommand("clear @a");
         server.runCommand("item replace entity @a inventory.2 with minecraft:shield");
         connection.waitForClientboundPackets();
         context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL
            && client.player.getInventory().getItem(11).is(Items.SHIELD), 200);
         context.runOnClient(HotbarRearranger::rearrange);
         context.waitTicks(8);
         server.runOnServer(game -> {
            Inventory inventory = game.getPlayerList().getPlayers().getFirst().getInventory();
            require(inventory.getItem(Inventory.SLOT_OFFHAND).is(Items.SHIELD), "Survival swap should equip the offhand");
            require(inventory.getItem(0).isEmpty(), "Survival must not create a sword");
         });

         checkEditor(context);
         AutoHotbarClient.LOGGER.info("AutoHotbar 26.2 loadout checks passed");
      }
   }

   private static void checkEditor(ClientGameTestContext context) {
      context.runOnClient(client -> {
         client.options.guiScale().set(1);
         client.resizeGui();
         Config empty = new Config();
         empty.complexity = Config.Complexity.SIMPLE;
         empty.slots.removeLast();
         empty.layouts.getFirst().slots.removeLast();
         empty.normalize();
         require(empty.slots.size() == 10 && empty.layouts.getFirst().slots.size() == 10, "Migrate nine-slot configs");
         List<ItemRule> maceRules = empty.layouts.getFirst().slots.get(1).rules;
         maceRules.add(ItemRule.weapon(WeaponCategory.MACE, WeaponVariant.DENSITY));
         for (String item : List.of("apple", "arrow", "book", "bow", "cod", "stick")) {
            maceRules.add(ItemRule.specific("minecraft:" + item, false));
         }
         for (String item : List.of("stone", "dirt", "gravel", "oak_planks")) {
            empty.layouts.getFirst().slots.get(2).rules.add(ItemRule.specific("minecraft:" + item, false));
         }
         empty.slots.getFirst().rules.add(ItemRule.specific("minecraft:stick", false));
         ConfigManager.apply(empty);
         var inventory = client.player.getInventory();
         var hotbar = List.of(Items.DIAMOND_SWORD, Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.END_CRYSTAL,
            Items.GLOWSTONE, Items.OBSIDIAN, Items.RESPAWN_ANCHOR, Items.CROSSBOW);
         for (int slot = 0; slot < hotbar.size(); slot++) {
            inventory.setItem(slot, new ItemStack(hotbar.get(slot)));
         }
         inventory.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
      });
      context.getInput().pressKey(GLFW.GLFW_KEY_H);
      context.waitFor(client -> client.gui.screen() != null && client.gui.screen().getClass().getSimpleName().equals("ConfigScreen"), 100);
      context.runOnClient(client -> click(client, "+ New layout"));
      context.waitTicks(2);
      AutoHotbarClient.LOGGER.info("New layout preview: {}", context.takeScreenshot("autohotbar-new-layout"));
      context.runOnClient(client -> click(client, "Use Current Hotbar & Offhand"));
      context.waitTicks(2);
      context.runOnClient(client -> click(client, "< Back"));
      context.runOnClient(client -> {
         moveSimpleLayout(client, 1, false);
         moveSimpleLayout(client, 2, true);
         moveSimpleLayout(client, 1, true);
      });
      context.runOnClient(client -> click(client, "Merge into Complex"));
      context.waitTicks(2);
      context.runOnClient(client -> {
         Button first = findButton(client, "Slot 1 · Rule 1 · sword — Best");
         Button ninth = findButton(client, "Slot 9 · Rule 1 · crossbow — Best");
         Button offhand = findButton(client, "Offhand");
         require(first != null && ninth != null && offhand != null && !offhand.active
            && first.getY() == offhand.getY() && first.getY() == ninth.getY() && offhand.getX() - first.getX() == 9 * 24,
            "The core picker must show nine numbered slots and an empty offhand in one row");
         click(client, "Slot 1 · Rule 1 · sword — Best");
      });
      context.waitTicks(2);
      AutoHotbarClient.LOGGER.info("Core picker preview: {}", context.takeScreenshot("autohotbar-hotbar-core-picker"));
      context.runOnClient(client -> click(client, "Slot 5 · Rule 1 · end crystal"));
      context.waitTicks(2);
      context.runOnClient(client -> click(client, "Next Kit"));
      context.runOnClient(client -> click(client, "Back"));
      context.runOnClient(client -> click(client, "Next Kit"));
      context.runOnClient(client -> {
         require(findButton(client, "Next") == null && findButton(client, "Previous") == null, "The hotbar needs no page buttons");
         require(findButton(client, "Slot 2 · Rule 7 · stick") == null, "Normally the picker shows one choice per hotbar slot");
         click(client, "Slot 2");
         Button first = findButton(client, "Slot 2 · Rule 1 · mace — Density");
         Button seventh = findButton(client, "Slot 2 · Rule 7 · stick");
         require(first != null && seventh != null && seventh.getY() == first.getY() && seventh.getX() > first.getX(),
            "Selecting a slot with multiple rules should show those rules together in one strip");
         require(findButton(client, "Slot 3 · Rule 4 · oak planks") == null, "The rule strip only shows the chosen slot");
      });
      context.runOnClient(client -> click(client, "Slot 2 · Rule 1 · mace — Density"));
      context.runOnClient(client -> click(client, "Merge"));
      context.waitTicks(2);
      AutoHotbarClient.LOGGER.info("Merge confirmation preview: {}", context.takeScreenshot("autohotbar-merge-confirmation"));
      context.runOnClient(client -> click(client, "Back"));
      context.runOnClient(client -> click(client, "Merge"));
      context.runOnClient(client -> click(client, "Replace"));
      context.waitTicks(2);
      context.runOnClient(client -> click(client, "Save"));
      context.runOnClient(client -> {
         ConfigManager.load();
         Config saved = ConfigManager.get();
         require(saved.complexity == Config.Complexity.COMPLEX, "Merge editor saves Complex mode");
         require(saved.layouts.getFirst().slots.get(4).rules.getFirst().itemId.equals("minecraft:end_crystal"),
            "The captured layout moves up and stays first after saving");
         require(saved.layouts.get(2) == null && saved.activeLayout == 1,
            "Vacant positions remain blank and the active layout follows its kit");
         require(saved.slots.get(4).rules.get(0).kitCore && saved.slots.get(1).rules.get(1).kitCore,
            "The picker generates a core rule for each kit in the new order");
         require(saved.slots.get(LoadoutSlots.OFFHAND).rules.get(0).thenRule == 9,
            "The reordered first kit links the offhand to rule 10");
      });
   }

   private static void moveSimpleLayout(Minecraft client, int row, boolean up) {
      var screen = client.gui.screen();
      int panelWidth = Math.min(620, screen.width - 30);
      int panelHeight = Math.min(460, screen.height - 30);
      int panelRight = (screen.width - panelWidth) / 2 + panelWidth;
      int panelTop = (screen.height - panelHeight) / 2;
      int x = panelRight - 22 - (up ? 144 : 122) + 8;
      int y = panelTop + 111 + 6 + row * 30 + 6 + 8;
      require(screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0)), false),
         "Click should reach layout arrow for row " + (row + 1) + " at " + screen.width + "x" + screen.height);
   }

   private static void click(Minecraft client, String caption) {
      Button button = findButton(client, caption);
      require(button != null, "Missing button " + caption);
      require(client.gui.screen().mouseClicked(new MouseButtonEvent(button.getX() + 4, button.getY() + 4, new MouseButtonInfo(0, 0)), false),
         "Click should reach " + caption);
   }

   private static Button findButton(Minecraft client, String caption) {
      return client.gui.screen().children().stream()
         .filter(child -> child instanceof Button candidate && candidate.visible && candidate.getMessage().getString().equals(caption))
         .map(child -> (Button) child).findFirst().orElse(null);
   }

   private static void checkMergeAndCapture(Minecraft client) {
      var current = client.player.getInventory();
      ItemStack density = new ItemStack(Items.MACE);
      density.enchant(client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.DENSITY), 4);
      current.setItem(4, new ItemStack(Items.END_CRYSTAL));
      current.setItem(1, new ItemStack(Items.OBSIDIAN));
      current.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.DETECTOR_RAIL));
      Layout captured = LayoutCapture.capture("Crystal", current);
      require(captured.slots.get(4).rules.getFirst().itemId.equals("minecraft:end_crystal"), "Capture exact item");
      require(captured.slots.get(LoadoutSlots.OFFHAND).rules.getFirst().weaponVariant == WeaponVariant.ANY_RAIL, "Capture offhand rail rule");
      require(LayoutCapture.ruleFor(density).weaponVariant == WeaponVariant.DENSITY, "Capture density variant");
      require(LayoutCapture.ruleFor(new ItemStack(Items.MACE)).weaponVariant == WeaponVariant.BEST, "Capture plain mace as best");

      Layout mace = new Layout("Mace", "minecraft:mace");
      mace.slots.get(1).rules.add(ItemRule.weapon(WeaponCategory.MACE, WeaponVariant.DENSITY));
      mace.slots.get(4).rules.add(ItemRule.specific("minecraft:obsidian", false));
      Layout ninth = new Layout("Ninth", "minecraft:shield");
      ninth.slots.get(LoadoutSlots.OFFHAND).rules.add(ItemRule.specific("minecraft:shield", false));
      ninth.slots.get(4).rules.add(ItemRule.specific("minecraft:bread", false));
      List<Layout> layouts = new ArrayList<>(Collections.nCopies(9, null));
      layouts.set(0, captured);
      layouts.set(1, mace);
      layouts.set(8, ninth);
      Config merged = new Config();
      merged.slots = LayoutMerge.merge(layouts, Map.of(
         0, new LayoutMerge.CoreRule(4, 0),
         1, new LayoutMerge.CoreRule(1, 0),
         8, new LayoutMerge.CoreRule(LoadoutSlots.OFFHAND, 0)));
      require(merged.slots.get(4).rules.get(0).kitCore, "Crystal core at slot 5 rule 1");
      ItemRule maceFromSlotFive = merged.slots.get(4).rules.get(1);
      require(maceFromSlotFive.condSlot == 1 && maceFromSlotFive.condRule == 1 && maceFromSlotFive.thenRule == 10,
         "Mace link must point to rule 11");
      require(merged.slots.get(1).rules.get(0).thenRule == 9 && merged.slots.get(1).rules.get(1).kitCore,
         "Slot 2 must route Crystal to rule 10 and have the Mace core at rule 2");
      require(merged.slots.get(4).rules.get(5) == null && merged.slots.get(4).rules.get(6) == null && merged.slots.get(4).rules.get(7) == null,
         "Missing kit checks must stay blank");
      require(merged.slots.get(4).rules.get(8).thenRule == 17, "Kit 9 must use rule 18");

      List<ItemStack> items = new ArrayList<>(Collections.nCopies(LoadoutSlots.SOURCE_COUNT, ItemStack.EMPTY));
      items.set(9, density);
      items.set(10, new ItemStack(Items.OBSIDIAN));
      HotbarRearranger.Plan plan = HotbarRearranger.plan(merged, items);
      require(plan.desired[1] == 9 && plan.desired[4] == 10, "Mace kit should route its own blocks");
      items.set(11, new ItemStack(Items.END_CRYSTAL));
      items.set(12, new ItemStack(Items.RAIL));
      items.set(13, new ItemStack(Items.DETECTOR_RAIL));
      items.set(14, new ItemStack(Items.ACTIVATOR_RAIL));
      items.set(15, new ItemStack(Items.POWERED_RAIL));
      plan = HotbarRearranger.plan(merged, items);
      require(plan.desired[1] == 10 && plan.desired[4] == 11 && plan.desired[LoadoutSlots.OFFHAND] == 15,
         "Crystal kit should win and route its own blocks, crystal and preferred rail");
      items.set(9, ItemStack.EMPTY);
      items.set(11, ItemStack.EMPTY);
      plan = HotbarRearranger.plan(merged, items);
      require(plan.desired[1] == -1 && plan.desired[4] == -1, "Linked rules must not run without a core");

      Config duplicates = new Config();
      duplicates.complexity = Config.Complexity.SIMPLE;
      Layout pearls = duplicates.layouts.getFirst();
      pearls.slots.get(0).rules.add(ItemRule.specific("minecraft:ender_pearl", false));
      pearls.slots.get(1).rules.add(ItemRule.specific("minecraft:ender_pearl", false));
      pearls.slots.get(2).rules.add(ItemRule.specific("minecraft:ender_pearl", false));
      pearls.slots.get(2).rules.add(ItemRule.specific("minecraft:bread", false));
      List<ItemStack> pearlItems = new ArrayList<>(Collections.nCopies(LoadoutSlots.SOURCE_COUNT, ItemStack.EMPTY));
      pearlItems.set(9, new ItemStack(Items.ENDER_PEARL, 16));
      pearlItems.set(10, new ItemStack(Items.ENDER_PEARL, 16));
      pearlItems.set(11, new ItemStack(Items.BREAD));
      plan = HotbarRearranger.plan(duplicates, pearlItems);
      require(plan.desired[0] == 9 && plan.desired[1] == 10, "Two pearl stacks should fill two pearl slots");
      require(plan.desired[2] == 11, "Third pearl slot should fall back when no pearl stack is left");

      current.setItem(4, ItemStack.EMPTY);
      current.setItem(1, ItemStack.EMPTY);
      current.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
   }

   private static void require(boolean condition, String message) {
      if (!condition) {
         throw new AssertionError(message);
      }
   }
}
