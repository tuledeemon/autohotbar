package com.skript.autohotbar.client.modmenu;

import com.skript.autohotbar.client.LoadoutSlots;
import com.skript.autohotbar.client.rule.ItemRule;
import com.skript.autohotbar.client.rule.WeaponCategory;
import com.skript.autohotbar.client.rule.WeaponVariant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class RuleEditScreen extends Screen {
   private final int ruleIndexCap;
   private final Screen parent;
   private final BiConsumer<Integer, ItemRule> onSave;
   private final ItemRule rule;
   private final boolean glass;
   private int priority;
   private final int originalPriority;
   private Button priorityBtn;
   private int panelW = 480;
   private int panelH = 340;
   private int panelX;
   private int panelY;
   private int contentX;
   private int contentY;
   private int contentW;
   private int contentH;
   private int activeTab = 0;
   private static final String[] TAB_LABELS = new String[]{"Specific", "Type", "Conditional", "Empty"};
   private Button pickItemBtn;
   private Button addEnchBtn;
   private Button catBtn;
   private Button variantBtn;
   private Button condSlotBtn;
   private Button condRuleBtn;
   private Button thenActionBtn;
   private Button thenSlotBtn;
   private Button thenRuleBtn;
   private Button elseActionBtn;
   private Button elseSlotBtn;
   private Button elseRuleBtn;
   private Button saveBtn;
   private double enchScroll = 0.0;
   private double enchMaxScroll = 0.0;

   public RuleEditScreen(Screen parent, ItemRule existing, boolean glass, int initialPriority, int ruleIndexCap, BiConsumer<Integer, ItemRule> onSave) {
      super(Component.literal(existing == null ? "Add rule" : "Edit rule"));
      this.parent = parent;
      this.onSave = onSave;
      this.glass = glass;
      this.rule = existing == null ? new ItemRule() : existing.copy();
      this.rule.normalize();
      this.ruleIndexCap = ruleIndexCap;
      this.priority = Math.max(0, Math.min(ruleIndexCap - 1, initialPriority));
      this.originalPriority = initialPriority;

      this.activeTab = switch (this.rule.kind) {
         case SPECIFIC -> 0;
         case WEAPON -> 1;
         case CONDITIONAL -> 2;
         case EMPTY -> 3;
      };
   }

   private Provider lookup() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level == null ? null : mc.level.registryAccess();
   }

   protected void init() {
      this.panelX = (this.width - this.panelW) / 2;
      this.panelY = (this.height - this.panelH) / 2;
      this.contentX = this.panelX + 16;
      this.contentY = this.panelY + 70;
      this.contentW = this.panelW - 32;
      this.contentH = this.panelH - 70 - 40;
      this.pickItemBtn = Button.builder(Component.literal("Pick item…"), b -> this.openItemPicker())
         .bounds(this.contentX + 48, this.contentY + 8, 120, 20)
         .build();
      this.addRenderableWidget(this.pickItemBtn);
      this.addEnchBtn = Button.builder(Component.literal("+ Add required enchant"), b -> this.openEnchantPicker())
         .bounds(this.contentX, this.contentY + this.contentH - 24, this.contentW, 20)
         .build();
      this.addRenderableWidget(this.addEnchBtn);
      this.catBtn = Button.builder(this.catLabel(), b -> this.cycleCategory()).bounds(this.contentX + 8, this.contentY + 8, this.contentW / 2 - 12, 20).build();
      this.addRenderableWidget(this.catBtn);
      this.variantBtn = Button.builder(this.variantLabel(), b -> this.cycleVariant())
         .bounds(this.contentX + this.contentW / 2 + 4, this.contentY + 8, this.contentW / 2 - 12, 20)
         .build();
      this.addRenderableWidget(this.variantBtn);
      int rowH = 20;
      int row1Y = this.contentY + 22;
      int row2Y = this.contentY + 64;
      int row3Y = this.contentY + 108;
      int halfW = (this.contentW - 4) / 2;
      int thirdW = (this.contentW - 8) / 3;
      this.condSlotBtn = Button.builder(this.condSlotLabel(), b -> {
         this.rule.condSlot = (this.rule.condSlot + 1) % LoadoutSlots.TARGET_COUNT;
         b.setMessage(this.condSlotLabel());
      }).bounds(this.contentX, row1Y, halfW, rowH).build();
      this.addRenderableWidget(this.condSlotBtn);
      this.condRuleBtn = Button.builder(this.condRuleLabel(), b -> {
         this.rule.condRule = (this.rule.condRule + 1) % this.ruleIndexCap;
         b.setMessage(this.condRuleLabel());
      }).bounds(this.contentX + halfW + 4, row1Y, halfW, rowH).build();
      this.addRenderableWidget(this.condRuleBtn);
      this.thenActionBtn = Button.builder(this.actionLabel(true), b -> this.cycleThenAction(b)).bounds(this.contentX, row2Y, thirdW, rowH).build();
      this.addRenderableWidget(this.thenActionBtn);
      this.thenSlotBtn = Button.builder(this.slotLabel(this.rule.thenSlot), b -> {
         this.rule.thenSlot = (this.rule.thenSlot + 1) % LoadoutSlots.TARGET_COUNT;
         b.setMessage(this.slotLabel(this.rule.thenSlot));
      }).bounds(this.contentX + thirdW + 4, row2Y, thirdW, rowH).build();
      this.addRenderableWidget(this.thenSlotBtn);
      this.thenRuleBtn = Button.builder(this.ruleLabel(this.rule.thenRule), b -> {
         this.rule.thenRule = (this.rule.thenRule + 1) % this.ruleIndexCap;
         b.setMessage(this.ruleLabel(this.rule.thenRule));
      }).bounds(this.contentX + 2 * (thirdW + 4), row2Y, thirdW, rowH).build();
      this.addRenderableWidget(this.thenRuleBtn);
      this.elseActionBtn = Button.builder(this.actionLabel(false), b -> this.cycleElseAction(b)).bounds(this.contentX, row3Y, thirdW, rowH).build();
      this.addRenderableWidget(this.elseActionBtn);
      this.elseSlotBtn = Button.builder(this.slotLabel(this.rule.elseSlot), b -> {
         this.rule.elseSlot = (this.rule.elseSlot + 1) % LoadoutSlots.TARGET_COUNT;
         b.setMessage(this.slotLabel(this.rule.elseSlot));
      }).bounds(this.contentX + thirdW + 4, row3Y, thirdW, rowH).build();
      this.addRenderableWidget(this.elseSlotBtn);
      this.elseRuleBtn = Button.builder(this.ruleLabel(this.rule.elseRule), b -> {
         this.rule.elseRule = (this.rule.elseRule + 1) % this.ruleIndexCap;
         b.setMessage(this.ruleLabel(this.rule.elseRule));
      }).bounds(this.contentX + 2 * (thirdW + 4), row3Y, thirdW, rowH).build();
      this.addRenderableWidget(this.elseRuleBtn);
      this.priorityBtn = Button.builder(this.priorityLabel(), b -> {
         this.priority = (this.priority + 1) % this.ruleIndexCap;
         b.setMessage(this.priorityLabel());
      }).bounds(this.panelX + this.panelW - 100, this.panelY + 10, 84, 18).build();
      this.addRenderableWidget(this.priorityBtn);
      int btnW = 80;
      int btnH = 20;
      int by = this.panelY + this.panelH - 28;
      this.addRenderableWidget(
         Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(this.panelX + this.panelW - btnW * 2 - 16, by, btnW, btnH).build()
      );
      this.saveBtn = Button.builder(Component.literal("Save"), b -> this.save()).bounds(this.panelX + this.panelW - btnW - 8, by, btnW, btnH).build();
      this.addRenderableWidget(this.saveBtn);
      this.applyTabVisibility();
      if (this.activeTab == 2) {
         this.updateConditionalEnable();
      }
   }

   private Component priorityLabel() {
      return Component.literal("Priority: " + (this.priority + 1));
   }

   private void applyTabVisibility() {
      boolean spec = this.activeTab == 0;
      boolean wpn = this.activeTab == 1;
      boolean cnd = this.activeTab == 2;

      this.rule.kind = switch (this.activeTab) {
         case 1 -> ItemRule.Kind.WEAPON;
         case 2 -> ItemRule.Kind.CONDITIONAL;
         case 3 -> ItemRule.Kind.EMPTY;
         default -> ItemRule.Kind.SPECIFIC;
      };
      setBatch(spec, this.pickItemBtn, this.addEnchBtn);
      setBatch(wpn, this.catBtn, this.variantBtn);
      setBatch(
         cnd,
         this.condSlotBtn,
         this.condRuleBtn,
         this.thenActionBtn,
         this.thenSlotBtn,
         this.thenRuleBtn,
         this.elseActionBtn,
         this.elseSlotBtn,
         this.elseRuleBtn
      );
   }

   private static void setBatch(boolean on, Button... ws) {
      for (Button w : ws) {
         w.visible = on;
         w.active = on;
      }
   }

   private void openItemPicker() {
      Minecraft.getInstance().gui.setScreen(new ItemPickerScreen(this, this.glass, id -> this.rule.itemId = id));
   }

   private void openEnchantPicker() {
      Minecraft.getInstance().gui.setScreen(new EnchantPickerScreen(this, this.glass, (id, level) -> {
         if (this.rule.requiredEnchants == null) {
            this.rule.requiredEnchants = new LinkedHashMap<>();
         }

         this.rule.requiredEnchants.put(id, level);
      }));
   }

   private void cycleCategory() {
      WeaponCategory[] cats = WeaponCategory.values();
      this.rule.weaponCategory = cats[(this.rule.weaponCategory.ordinal() + 1) % cats.length];
      List<WeaponVariant> v = new ArrayList<>(this.rule.weaponCategory.variants());
      if (!v.contains(this.rule.weaponVariant)) {
         this.rule.weaponVariant = v.get(0);
      }

      this.catBtn.setMessage(this.catLabel());
      this.variantBtn.setMessage(this.variantLabel());
   }

   private void cycleVariant() {
      List<WeaponVariant> v = new ArrayList<>(this.rule.weaponCategory.variants());
      int idx = v.indexOf(this.rule.weaponVariant);
      this.rule.weaponVariant = v.get((idx + 1) % v.size());
      this.variantBtn.setMessage(this.variantLabel());
   }

   private Component catLabel() {
      return Component.literal("Category: " + capitalize(this.rule.weaponCategory.name().toLowerCase(Locale.ROOT)));
   }

   private Component variantLabel() {
      return Component.literal("Variant: " + this.rule.weaponVariant.label());
   }

   private Component condSlotLabel() {
      return Component.literal("IF " + LoadoutSlots.label(this.rule.condSlot));
   }

   private Component condRuleLabel() {
      return this.ruleLabel(this.rule.condRule);
   }

   private Component actionLabel(boolean thenSide) {
      ItemRule.Action a = thenSide ? this.rule.thenAction : this.rule.elseAction;
      String prefix = thenSide ? "THEN " : "ELSE ";

      return Component.literal(prefix + switch (a) {
         case USE_RULE -> "use rule";
         case PROCEED -> "next rule";
         case STOP -> "stop";
      });
   }

   private Component slotLabel(int s) {
      return Component.literal(LoadoutSlots.label(s));
   }

   private Component ruleLabel(int r) {
      return Component.literal(r < 0 ? "Missing rule" : "rule " + (r + 1));
   }

   private void cycleThenAction(Button b) {
      ItemRule.Action[] vals = ItemRule.Action.values();
      this.rule.thenAction = vals[(this.rule.thenAction.ordinal() + 1) % vals.length];
      b.setMessage(this.actionLabel(true));
      this.updateConditionalEnable();
   }

   private void cycleElseAction(Button b) {
      ItemRule.Action[] vals = ItemRule.Action.values();
      this.rule.elseAction = vals[(this.rule.elseAction.ordinal() + 1) % vals.length];
      b.setMessage(this.actionLabel(false));
      this.updateConditionalEnable();
   }

   private void updateConditionalEnable() {
      boolean thenUse = this.activeTab == 2 && this.rule.thenAction == ItemRule.Action.USE_RULE;
      boolean elseUse = this.activeTab == 2 && this.rule.elseAction == ItemRule.Action.USE_RULE;
      this.thenSlotBtn.active = thenUse;
      this.thenRuleBtn.active = thenUse;
      this.elseSlotBtn.active = elseUse;
      this.elseRuleBtn.active = elseUse;
   }

   private static String capitalize(String s) {
      return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
   }

   private void save() {
      this.rule.normalize();
      if (this.rule.kind != ItemRule.Kind.SPECIFIC || UiTheme.parseItem(this.rule.itemId) != null) {
         this.onSave.accept(this.priority, this.rule);
         this.onClose();
      }
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      int ty = this.panelY + 30;
      int twW = (this.panelW - 32 - 12) / 4;
      int th = 22;

      for (int i = 0; i < TAB_LABELS.length; i++) {
         int tx = this.panelX + 16 + i * (twW + 4);
         if (mx >= tx && mx <= tx + twW && my >= ty && my <= ty + th) {
            if (this.activeTab != i) {
               this.activeTab = i;
               this.applyTabVisibility();
               if (this.activeTab == 2) {
                  this.updateConditionalEnable();
               }
            }

            return true;
         }
      }

      if (this.activeTab == 0) {
         int tgX = this.contentX + this.contentW - 36 - 4;
         int tgY = this.contentY + 36;
         if (mx >= tgX && mx <= tgX + 36 && my >= tgY && my <= tgY + 18) {
            this.rule.mustBeEnchanted = !this.rule.mustBeEnchanted;
            return true;
         }
      }

      if (this.activeTab == 0 && this.rule.requiredEnchants != null && !this.rule.requiredEnchants.isEmpty()) {
         int listX = this.contentX;
         int listY = this.contentY + 66;
         int listW = this.contentW;
         int listH = this.contentH - 66 - 28;
         if (mx >= listX && mx <= listX + listW && my >= listY && my <= listY + listH) {
            List<String> keys = new ArrayList<>(this.rule.requiredEnchants.keySet());

            for (int i = 0; i < keys.size(); i++) {
               int rowY = listY + 4 + i * 18 - (int)this.enchScroll;
               if (!(my < rowY) && !(my > rowY + 16)) {
                  int xDel = listX + listW - 18;
                  int xUp = xDel - 20;
                  int xDown = xUp - 20;
                  if (mx >= xDel && mx <= xDel + 16) {
                     this.rule.requiredEnchants.remove(keys.get(i));
                     return true;
                  }

                  if (mx >= xUp && mx <= xUp + 16) {
                     int cur = this.rule.requiredEnchants.get(keys.get(i));
                     this.rule.requiredEnchants.put(keys.get(i), Math.min(cur + 1, 10));
                     return true;
                  }

                  if (mx >= xDown && mx <= xDown + 16) {
                     int cur = this.rule.requiredEnchants.get(keys.get(i));
                     if (cur > 1) {
                        this.rule.requiredEnchants.put(keys.get(i), cur - 1);
                     }

                     return true;
                  }
               }
            }
         }
      }

      return super.mouseClicked(click, doubled);
   }

   public boolean mouseScrolled(double mx, double my, double hAmt, double vAmt) {
      if (this.activeTab == 0) {
         int listX = this.contentX;
         int listY = this.contentY + 66;
         int listW = this.contentW;
         int listH = this.contentH - 66 - 28;
         if (mx >= listX && mx <= listX + listW && my >= listY && my <= listY + listH) {
            this.enchScroll -= vAmt * 18.0;
            if (this.enchScroll < 0.0) {
               this.enchScroll = 0.0;
            }

            if (this.enchScroll > this.enchMaxScroll) {
               this.enchScroll = this.enchMaxScroll;
            }

            return true;
         }
      }

      return super.mouseScrolled(mx, my, hAmt, vAmt);
   }

   public void extractBackground(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractBackground(ctx, mx, my, delta);
      ctx.fill(0, 0, this.width, this.height, this.glass ? 1140850688 : -1442840576);
      UiTheme.drawPanel(ctx, this.panelX, this.panelY, this.panelW, this.panelH, this.glass);
      ctx.text(this.font, this.title.getString(), this.panelX + 16, this.panelY + 14, -1, false);
      int ty = this.panelY + 30;
      int twW = (this.panelW - 32 - 12) / 4;
      int th = 22;

      for (int i = 0; i < TAB_LABELS.length; i++) {
         int tx = this.panelX + 16 + i * (twW + 4);
         this.drawTab(ctx, tx, ty, twW, th, TAB_LABELS[i], this.activeTab == i, mx, my);
      }

      UiTheme.drawCard(ctx, this.panelX + 12, this.contentY - 6, this.panelW - 24, this.contentH + 12, this.glass);
      switch (this.activeTab) {
         case 0:
            this.drawSpecificTab(ctx, mx, my);
            break;
         case 1:
            this.drawWeaponTab(ctx);
            break;
         case 2:
            this.drawConditionalTab(ctx);
            break;
         case 3:
            this.drawEmptyTab(ctx);
      }
   }

   private void drawTab(GuiGraphicsExtractor ctx, int x, int y, int w, int h, String label, boolean selected, int mx, int my) {
      boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
      int bg = selected ? -12961220 : (hover ? 1442840575 : 872415231);
      UiTheme.drawRoundRect(ctx, x, y, x + w, y + h, 6, bg);
      if (selected) {
         UiTheme.drawRoundRect(ctx, x + 4, y + h - 3, x + w - 4, y + h - 1, 1, -13577896);
      }

      int tw = this.font.width(label);
      ctx.text(this.font, label, x + (w - tw) / 2, y + (h - 8) / 2, -855310, false);
   }

   private void drawSpecificTab(GuiGraphicsExtractor ctx, int mx, int my) {
      int ix = this.contentX + 8;
      int iy = this.contentY + 8;
      UiTheme.drawSlot(ctx, ix, iy, false, false, this.glass);
      ItemStack preview = UiTheme.previewStack(this.rule, this.lookup());
      UiTheme.drawItemInSlot(ctx, preview, ix, iy);
      String name = this.rule.itemId == null ? "" : UiTheme.prettifyId(this.safeId(this.rule.itemId));
      ctx.text(this.font, name, this.contentX + 48 + 124, this.contentY + 14, -1381654, false);
      ctx.text(this.font, "Must be enchanted", this.contentX + 8, this.contentY + 41, -1381654, false);
      int tgX = this.contentX + this.contentW - 36 - 4;
      int tgY = this.contentY + 36;
      UiTheme.drawToggle(ctx, tgX, tgY, this.rule.mustBeEnchanted);
      int listX = this.contentX;
      int listY = this.contentY + 66;
      int listW = this.contentW;
      int listH = this.contentH - 66 - 28;
      ctx.text(this.font, "Required enchants", listX + 2, listY - 10, -1381654, false);
      UiTheme.drawRoundRect(ctx, listX, listY, listX + listW, listY + listH, 4, -14935010);
      if (this.rule.requiredEnchants != null && !this.rule.requiredEnchants.isEmpty()) {
         ctx.enableScissor(listX + 1, listY + 1, listX + listW - 1, listY + listH - 1);
         List<Entry<String, Integer>> entries = new ArrayList<>(this.rule.requiredEnchants.entrySet());
         this.enchMaxScroll = Math.max(0, entries.size() * 18 + 4 - listH);
         if (this.enchScroll > this.enchMaxScroll) {
            this.enchScroll = this.enchMaxScroll;
         }

         for (int i = 0; i < entries.size(); i++) {
            int rowY = listY + 4 + i * 18 - (int)this.enchScroll;
            this.drawEnchantRow(ctx, entries.get(i), listX, rowY, listW, mx, my);
         }

         ctx.disableScissor();
      } else {
         String msg = "Click + Add to require enchants";
         int tw = this.font.width(msg);
         ctx.text(this.font, msg, listX + (listW - tw) / 2, listY + (listH - 8) / 2, -7434605, false);
      }
   }

   private void drawEnchantRow(GuiGraphicsExtractor ctx, Entry<String, Integer> entry, int lx, int ry, int lw, int mx, int my) {
      String id = entry.getKey();
      int level = entry.getValue();
      String name = UiTheme.prettifyId(this.safeId(id));
      ctx.text(this.font, name + " " + romanLevel(level), lx + 8, ry + 4, -855310, false);
      int xDel = lx + lw - 18;
      int xUp = xDel - 20;
      int xDown = xUp - 20;
      this.drawGlyphSmall(ctx, xDown, ry, "-", mx, my, -855310);
      this.drawGlyphSmall(ctx, xUp, ry, "+", mx, my, -855310);
      this.drawGlyphSmall(ctx, xDel, ry, "✕", mx, my, -47814);
   }

   private void drawGlyphSmall(GuiGraphicsExtractor ctx, int x, int y, String g, int mx, int my, int color) {
      boolean hover = mx >= x && mx <= x + 16 && my >= y && my <= y + 16;
      UiTheme.drawGlassButton(ctx, x, y, 16, 16, hover);
      int tw = this.font.width(g);
      ctx.text(this.font, g, x + (16 - tw) / 2, y + 4, color, false);
   }

   private void drawWeaponTab(GuiGraphicsExtractor ctx) {
      ctx.text(this.font, "Pick a category and the variant rule.", this.contentX + 8, this.contentY + 38, -1381654, false);
      ctx.text(this.font, this.describeVariant(this.rule.weaponCategory, this.rule.weaponVariant), this.contentX + 8, this.contentY + 56, -7434605, false);
   }

   private String describeVariant(WeaponCategory c, WeaponVariant v) {
      return switch (v) {
         case ANY_RAIL -> "Powered, activator, detector, then regular rail.";
         case BEST -> "Highest expected damage / DPS in this category.";
         case HIGHEST_DURABILITY -> "Most remaining durability.";
         case FASTEST -> "Highest mining speed (factors in Efficiency).";
         case BEST_MATERIAL -> "Material rank: Netherite > Diamond > Iron > Stone > Gold > Wood.";
         case BREACH -> "Highest Breach enchant level.";
         case DENSITY -> "Highest Density enchant level.";
         case HARDEST -> "Block with the highest hardness value.";
         case SOFTEST -> "Block with the lowest hardness value.";
         case MOST_AMOUNT -> "Block stack with the highest item count.";
         case BLAST_RESISTANT -> "Block with the highest blast resistance.";
         case LUMINOUS -> "Block emitting the most light.";
         case IMPALING -> "Highest Impaling enchant level.";
         case LOYALTY -> "Highest Loyalty enchant level.";
         case RIPTIDE -> "Highest Riptide enchant level.";
         case CHANNELING -> "Highest Channeling enchant level.";
         case LUNGE -> "Highest Lunge enchant level (1.21.11 spear).";
      };
   }

   private void drawConditionalTab(GuiGraphicsExtractor ctx) {
      ctx.text(this.font, "Branch on whether another rule found an item:", this.contentX, this.contentY + 8, -1381654, false);
      ctx.text(this.font, "THEN —", this.contentX, this.contentY + 52, -1381654, false);
      ctx.text(this.font, "ELSE —", this.contentX, this.contentY + 96, -1381654, false);
      ctx.text(
         this.font, "USE = pull that rule into this slot. NEXT = fall to next rule. STOP = leave empty.", this.contentX, this.contentY + 134, -7434605, false
      );
   }

   private void drawEmptyTab(GuiGraphicsExtractor ctx) {
      ctx.text(this.font, "Stop rule", this.contentX + 8, this.contentY + 14, -1, false);
      ctx.text(this.font, "Keep the current stack and skip later rules for this slot.", this.contentX + 8, this.contentY + 32, -1381654, false);
      ctx.text(this.font, "Place this rule below specific/type rules to short-circuit.", this.contentX + 8, this.contentY + 46, -7434605, false);
   }

   public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractRenderState(ctx, mx, my, delta);
      if (this.activeTab == 0) {
         int ix = this.contentX + 8;
         int iy = this.contentY + 8;
         if (mx >= ix && mx <= ix + 22 && my >= iy && my <= iy + 22) {
            ItemStack preview = UiTheme.previewStack(this.rule, this.lookup());
            if (!preview.isEmpty()) {
               ctx.setTooltipForNextFrame(this.font, preview, mx, my);
            }
         }
      }
   }

   private Identifier safeId(String s) {
      try {
         return s.contains(":") ? Identifier.parse(s) : Identifier.fromNamespaceAndPath("minecraft", s);
      } catch (Exception e) {
         return null;
      }
   }

   private static String romanLevel(int n) {
      return switch (n) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         case 7 -> "VII";
         case 8 -> "VIII";
         case 9 -> "IX";
         case 10 -> "X";
         default -> String.valueOf(n);
      };
   }

   public void onClose() {
      Minecraft.getInstance().gui.setScreen(this.parent);
   }
}
