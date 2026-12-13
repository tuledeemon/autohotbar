package com.skript.autohotbar.client.modmenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public class ItemPickerScreen extends Screen {
   private final Screen parent;
   private final Consumer<String> onPick;
   private final boolean glass;
   private int panelW = 360;
   private int panelH = 280;
   private int panelX;
   private int panelY;
   private int gridX;
   private int gridY;
   private int gridW;
   private int gridH;
   private final int cols = 9;
   private final int rows = 7;
   private final List<Item> allItems = new ArrayList<>();
   private final List<Item> filtered = new ArrayList<>();
   private EditBox search;
   private double scrollY = 0.0;
   private double maxScroll = 0.0;
   private Item hovered = null;
   private static final int CELL = 22;

   public ItemPickerScreen(Screen parent, boolean glass, Consumer<String> onPick) {
      super(Component.literal("Pick an item"));
      this.parent = parent;
      this.glass = glass;
      this.onPick = onPick;

      for (Item it : BuiltInRegistries.ITEM) {
         if (it != Items.AIR) {
            this.allItems.add(it);
         }
      }

      this.filtered.addAll(this.allItems);
   }

   protected void init() {
      this.panelX = (this.width - this.panelW) / 2;
      this.panelY = (this.height - this.panelH) / 2;
      this.gridY = this.panelY + 60;
      this.gridW = 198;
      this.gridH = 154;
      this.gridX = this.panelX + (this.panelW - this.gridW) / 2;
      this.search = new EditBox(this.font, this.panelX + 16, this.panelY + 36, this.panelW - 32, 18, Component.literal("Search"));
      this.search.setMaxLength(64);
      this.search.setResponder(this::applyFilter);
      this.search.setTextColor(-1);
      this.addRenderableWidget(this.search);
      this.setInitialFocus(this.search);
      int btnW = 80;
      int btnH = 20;
      int by = this.panelY + this.panelH - 28;
      this.addRenderableWidget(
         Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(this.panelX + this.panelW - btnW - 12, by, btnW, btnH).build()
      );
   }

   private void applyFilter(String q) {
      this.filtered.clear();
      String needle = q == null ? "" : q.toLowerCase(Locale.ROOT).trim();
      if (needle.isEmpty()) {
         this.filtered.addAll(this.allItems);
      } else {
         for (Item it : this.allItems) {
            Identifier id = BuiltInRegistries.ITEM.getKey(it);
            if (id != null) {
               String idStr = id.toString().toLowerCase(Locale.ROOT);
               String path = id.getPath().toLowerCase(Locale.ROOT);
               String name = new ItemStack(it).getHoverName().getString().toLowerCase(Locale.ROOT);
               if (idStr.contains(needle) || path.contains(needle) || name.contains(needle)) {
                  this.filtered.add(it);
               }
            }
         }
      }

      this.scrollY = 0.0;
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (mx >= this.gridX && mx <= this.gridX + this.gridW && my >= this.gridY && my <= this.gridY + this.gridH) {
         int col = (int)((mx - this.gridX) / 22.0);
         int rowVisual = (int)((my - this.gridY) / 22.0);
         int rowAbs = rowVisual + (int)(this.scrollY / 22.0);
         int idx = rowAbs * 9 + col;
         if (idx >= 0 && idx < this.filtered.size()) {
            Identifier id = BuiltInRegistries.ITEM.getKey(this.filtered.get(idx));
            if (id != null) {
               this.onPick.accept(id.toString());
               this.onClose();
               return true;
            }
         }
      }

      return super.mouseClicked(click, doubled);
   }

   public boolean mouseScrolled(double mx, double my, double hAmt, double vAmt) {
      if (mx >= this.gridX && mx <= this.gridX + this.gridW && my >= this.gridY && my <= this.gridY + this.gridH) {
         this.scrollY -= vAmt * 22.0;
         if (this.scrollY < 0.0) {
            this.scrollY = 0.0;
         }

         if (this.scrollY > this.maxScroll) {
            this.scrollY = this.maxScroll;
         }

         return true;
      } else {
         return super.mouseScrolled(mx, my, hAmt, vAmt);
      }
   }

   public void extractBackground(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractBackground(ctx, mx, my, delta);
      ctx.fill(0, 0, this.width, this.height, this.glass ? 1140850688 : -1442840576);
      UiTheme.drawPanel(ctx, this.panelX, this.panelY, this.panelW, this.panelH, this.glass);
      ctx.text(this.font, "Pick an item", this.panelX + 16, this.panelY + 14, -1, false);
      String count = this.filtered.size() + " items";
      ctx.text(this.font, count, this.panelX + this.panelW - 16 - this.font.width(count), this.panelY + 14, -7434605, false);
      UiTheme.drawRoundRect(ctx, this.panelX + 15, this.panelY + 35, this.panelX + this.panelW - 15, this.panelY + 55, 3, -14935010);
      UiTheme.drawRoundRect(
         ctx, this.gridX - 4, this.gridY - 4, this.gridX + this.gridW + 4, this.gridY + this.gridH + 4, 6, this.glass ? 1996488704 : -13882322
      );
      this.drawGrid(ctx, mx, my);
   }

   private void drawGrid(GuiGraphicsExtractor ctx, int mx, int my) {
      this.hovered = null;
      int totalRows = (this.filtered.size() + 9 - 1) / 9;
      this.maxScroll = Math.max(0, totalRows * 22 - this.gridH);
      if (this.scrollY > this.maxScroll) {
         this.scrollY = this.maxScroll;
      }

      ctx.enableScissor(this.gridX, this.gridY, this.gridX + this.gridW, this.gridY + this.gridH);

      for (int i = 0; i < this.filtered.size(); i++) {
         int col = i % 9;
         int row = i / 9;
         int x = this.gridX + col * 22;
         int y = this.gridY + row * 22 - (int)this.scrollY;
         if (y + 22 >= this.gridY) {
            if (y > this.gridY + this.gridH) {
               break;
            }

            boolean hover = mx >= x && mx <= x + 22 && my >= y && my <= y + 22;
            if (hover) {
               this.hovered = this.filtered.get(i);
               UiTheme.drawRoundRect(ctx, x + 1, y + 1, x + 22 - 1, y + 22 - 1, 3, 872415231);
            }

            int offset = 3;
            ctx.item(new ItemStack((ItemLike)this.filtered.get(i)), x + offset, y + offset);
         }
      }

      ctx.disableScissor();
      if (this.maxScroll > 0.0) {
         int sbX = this.gridX + this.gridW + 6;
         int sbY = this.gridY;
         int sbH = this.gridH;
         ctx.fill(sbX, sbY, sbX + 3, sbY + sbH, 872415231);
         int thumbH = (int)Math.max(20.0, sbH * (sbH / (sbH + this.maxScroll)));
         int thumbY = sbY + (int)((sbH - thumbH) * (this.scrollY / this.maxScroll));
         ctx.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, -855638017);
      }
   }

   public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractRenderState(ctx, mx, my, delta);
      if (this.hovered != null) {
         ItemStack stack = new ItemStack(this.hovered);
         ctx.setTooltipForNextFrame(this.font, stack, mx, my);
      }
   }

   public void onClose() {
      Minecraft.getInstance().gui.setScreen(this.parent);
   }
}
