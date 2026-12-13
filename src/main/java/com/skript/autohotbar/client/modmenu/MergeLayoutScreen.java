package com.skript.autohotbar.client.modmenu;

import com.skript.autohotbar.client.Config;
import com.skript.autohotbar.client.Layout;
import com.skript.autohotbar.client.LayoutMerge;
import com.skript.autohotbar.client.LayoutMerge.CoreRule;
import com.skript.autohotbar.client.LoadoutSlots;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class MergeLayoutScreen extends Screen {
   private static final int SLOT_SPACING = UiTheme.SLOT_SIZE + 2;
   private static final int STRIP_TOP = 61;

   private final Screen parent;
   private final List<Layout> layouts;
   private final List<Integer> kits;
   private final List<List<CoreRule>> choicesByKit;
   private final Consumer<List<Config.SlotConfig>> onMerge;
   private final boolean glass;
   private final boolean replacing;
   private final Map<Integer, CoreRule> selected = new HashMap<>();
   private int step;
   private int expandedSlot = -1;
   private boolean confirming;
   private int panelX;
   private int panelY;
   private int panelWidth;
   private int panelHeight;

   MergeLayoutScreen(Screen parent, List<Layout> layouts, boolean glass, boolean replacing, Consumer<List<Config.SlotConfig>> onMerge) {
      super(Component.literal("Choose Core Items"));
      this.parent = parent;
      this.layouts = layouts;
      this.kits = LayoutMerge.kitIndexes(layouts);
      this.choicesByKit = this.kits.stream().map(index -> LayoutMerge.coreChoices(layouts.get(index))).toList();
      this.glass = glass;
      this.replacing = replacing;
      this.onMerge = onMerge;
   }

   @Override
   protected void init() {
      panelWidth = Math.min(356, width - 20);
      panelHeight = confirming || kits.isEmpty() ? 125 : 146;
      panelX = (width - panelWidth) / 2;
      panelY = (height - panelHeight) / 2;
      int x = panelX + 16;
      int buttonWidth = Math.min(104, (panelWidth - 40) / 2);
      int footerY = panelY + panelHeight - 29;
      int primaryX = panelX + panelWidth - 16 - buttonWidth;

      if (confirming) {
         addRenderableWidget(new ThemeButton(font, x, footerY, buttonWidth, 20, "Back", false, button -> showConfirmation(false)));
         addRenderableWidget(new ThemeButton(font, primaryX, footerY, buttonWidth, 20, "Replace", true, button -> merge()));
         return;
      }

      addRenderableWidget(new ThemeButton(font, x, footerY, buttonWidth, 20,
         step == 0 && expandedSlot < 0 ? "Cancel" : "Back", false, button -> back()));
      if (kits.isEmpty()) {
         return;
      }

      int kit = kits.get(step);
      boolean lastKit = step + 1 == kits.size();
      ThemeButton advance = new ThemeButton(font, primaryX, footerY, buttonWidth, 20, lastKit ? "Merge" : "Next Kit", true, button -> {
         if (!lastKit) {
            changeStep(1);
         } else if (replacing) {
            showConfirmation(true);
         } else {
            merge();
         }
      });
      advance.active = expandedSlot < 0 && selected.containsKey(kit);
      addRenderableWidget(advance);
      addSlotStrip(kit);
   }

   private void addSlotStrip(int kit) {
      Layout layout = layouts.get(kit);
      var client = Minecraft.getInstance();
      Provider lookup = client.level == null ? null : client.level.registryAccess();
      List<CoreRule> choices = choicesByKit.get(step);
      CoreRule picked = selected.get(kit);
      int y = panelY + STRIP_TOP;

      if (expandedSlot >= 0) {
         var slotChoices = choices.stream().filter(core -> core.slot() == expandedSlot).toList();
         for (int i = 0; i < slotChoices.size(); i++) {
            CoreRule choice = slotChoices.get(i);
            String number = Integer.toString(choice.rule() + 1);
            addRuleSlot(stripX(i, slotChoices.size()), y, number, kit, choice, false, picked, lookup);
         }
         return;
      }

      for (int slot = 0; slot < LoadoutSlots.TARGET_COUNT; slot++) {
         int target = slot;
         String number = slot == LoadoutSlots.OFFHAND ? "Off" : Integer.toString(slot + 1);
         int x = stripX(slot, LoadoutSlots.TARGET_COUNT);
         var slotChoices = choices.stream().filter(core -> core.slot() == target).toList();
         if (slotChoices.isEmpty()) {
            addRenderableWidget(new CoreSlotButton(x, y, number, LoadoutSlots.label(slot), "", ItemStack.EMPTY, false, false, button -> {}));
         } else {
            CoreRule preview = picked != null && picked.slot() == slot ? picked : slotChoices.getFirst();
            addRuleSlot(x, y, number, kit, preview, slotChoices.size() > 1, picked, lookup);
         }
      }
   }

   private int stripX(int index, int count) {
      int left = (width - (count * SLOT_SPACING - (SLOT_SPACING - UiTheme.SLOT_SIZE))) / 2;
      return left + index * SLOT_SPACING;
   }

   private void addRuleSlot(int x, int y, String number, int kit, CoreRule rule, boolean multiple, CoreRule picked, Provider lookup) {
      var itemRule = layouts.get(kit).slots.get(rule.slot()).rules.get(rule.rule());
      String slot = LoadoutSlots.label(rule.slot());
      String rulePosition = slot + " · Rule " + (rule.rule() + 1);
      String label = itemRule.shortLabel();
      String accessible = multiple ? slot : rulePosition + " · " + label;
      String detail = multiple ? label + " · " + slot : label + " · " + rulePosition;
      addRenderableWidget(new CoreSlotButton(x, y, number, accessible, detail, UiTheme.previewStack(itemRule, lookup), rule.equals(picked),
         true, button -> {
            if (multiple) {
               expandedSlot = rule.slot();
            } else {
               selected.put(kit, rule);
               expandedSlot = -1;
            }
            rebuildWidgets();
         }));
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      super.extractBackground(graphics, mouseX, mouseY, delta);
      UiTheme.drawDialog(graphics, width, height, panelX, panelY, panelWidth, panelHeight, glass);
      int x = panelX + 16;
      if (confirming) {
         graphics.text(font, "Replace Complex rules?", x, panelY + 14, UiTheme.C_TITLE, false);
         graphics.text(font, "Your Simple layouts will still be available.", x, panelY + 42, UiTheme.C_LABEL, false);
         return;
      }

      graphics.text(font, title, x, panelY + 14, UiTheme.C_TITLE, false);
      if (kits.isEmpty()) {
         graphics.text(font, "Create a layout with item rules first.", x, panelY + 43, UiTheme.C_DIM, false);
         return;
      }

      String progress = (step + 1) + " / " + kits.size();
      graphics.text(font, progress, panelX + panelWidth - 16 - font.width(progress), panelY + 14, UiTheme.C_DIM, false);
      int kit = kits.get(step);
      Layout layout = layouts.get(kit);
      int iconY = panelY + 31;
      var item = UiTheme.parseItem(layout.iconItemId);
      UiTheme.drawSlot(graphics, x, iconY, false, false, glass);
      UiTheme.drawItemInSlot(graphics, new ItemStack(item == null ? Items.STONE : item), x, iconY);
      String kitLabel = font.plainSubstrByWidth("Kit " + (kit + 1) + " · " + layout.name, panelWidth - 64);
      graphics.text(font, kitLabel, x + 30, iconY + 2, UiTheme.C_TEXT, false);
      boolean noChoices = choicesByKit.get(step).isEmpty();
      String hint = noChoices ? "Add an item or weapon rule to this layout first."
         : expandedSlot >= 0 ? "Pick a rule for " + LoadoutSlots.label(expandedSlot) + "." : "Pick the slot that identifies this kit.";
      graphics.text(font, font.plainSubstrByWidth(hint, panelWidth - 64), x + 30, iconY + 13, noChoices ? UiTheme.C_RED : UiTheme.C_DIM, false);

      CoreSlotButton detail = null;
      for (var child : children()) {
         if (child instanceof CoreSlotButton slot && slot.active) {
            if (slot.isMouseOver(mouseX, mouseY) || slot.isFocused()) {
               detail = slot;
               break;
            }
            if (slot.chosen) {
               detail = slot;
            }
         }
      }
      if (detail != null) {
         String label = font.plainSubstrByWidth(detail.detail, panelWidth - 32);
         graphics.text(font, label, (width - font.width(label)) / 2, panelY + 99, UiTheme.C_TEXT, false);
      }
   }

   private void back() {
      if (expandedSlot >= 0) {
         expandedSlot = -1;
         rebuildWidgets();
      } else if (step == 0) {
         onClose();
      } else {
         changeStep(-1);
      }
   }

   private void merge() {
      onMerge.accept(LayoutMerge.merge(layouts, selected));
   }

   private void showConfirmation(boolean show) {
      confirming = show;
      rebuildWidgets();
   }

   private void changeStep(int direction) {
      step += direction;
      expandedSlot = -1;
      rebuildWidgets();
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().gui.setScreen(parent);
   }

   private final class CoreSlotButton extends Button {
      private final String number;
      private final String detail;
      private final ItemStack item;
      private final boolean chosen;

      private CoreSlotButton(int x, int y, String number, String caption, String detail, ItemStack item,
         boolean chosen, boolean available, OnPress action) {
         super(x, y, UiTheme.SLOT_SIZE, UiTheme.SLOT_SIZE, Component.literal(caption), action, DEFAULT_NARRATION);
         this.number = number;
         this.detail = detail;
         this.item = item;
         this.chosen = chosen;
         this.active = available;
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
         UiTheme.drawNumberedSlot(graphics, font, getX(), getY(), item, number, active && isHoveredOrFocused(), chosen, glass);
      }
   }
}
