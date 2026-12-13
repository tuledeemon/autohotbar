package com.skript.autohotbar.client.modmenu;

import com.skript.autohotbar.client.Config;
import com.skript.autohotbar.client.Layout;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class WheelScreen extends Screen {
   private final Screen parent;
   private final Config cfg;
   private final IntConsumer onPick;
   private static final int CELL = 40;
   private static final int GAP = 6;
   private int panelW = 280;
   private int panelH = 270;
   private int panelX;
   private int panelY;
   private int gridX;
   private int gridY;
   private int hover = -1;

   public WheelScreen(Screen parent, Config cfg, IntConsumer onPick) {
      super(Component.literal("Layout wheel"));
      this.parent = parent;
      this.cfg = cfg;
      this.onPick = onPick;
   }

   protected void init() {
      this.panelX = (this.width - this.panelW) / 2;
      this.panelY = (this.height - this.panelH) / 2;
      int gridSize = 132;
      this.gridX = this.panelX + (this.panelW - gridSize) / 2;
      this.gridY = this.panelY + 50;
      int btnW = 60;
      int btnH = 20;
      this.addRenderableWidget(
         Button.builder(Component.literal("Edit"), b -> this.openEdit())
            .bounds(this.panelX + (this.panelW - btnW) / 2, this.panelY + this.panelH - 30, btnW, btnH)
            .build()
      );
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int[] cellXY(int i) {
      int col = i % 3;
      int row = i / 3;
      return new int[]{this.gridX + col * 46, this.gridY + row * 46};
   }

   public void extractBackground(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractBackground(ctx, mx, my, delta);
      boolean glass = this.cfg.translucentUI;
      ctx.fill(0, 0, this.width, this.height, glass ? 1140850688 : -1442840576);
      UiTheme.drawPanel(ctx, this.panelX, this.panelY, this.panelW, this.panelH, glass);
      List<Layout> layouts = this.cfg.layouts == null ? List.of() : this.cfg.layouts;
      int active = Math.max(0, Math.min(layouts.size() - 1, this.cfg.activeLayout));
      String title = layouts.isEmpty() || layouts.get(active) == null ? "No layouts" : layouts.get(active).name;
      int tw = this.font.width(title);
      ctx.text(this.font, title, this.panelX + (this.panelW - tw) / 2, this.panelY + 16, -1, false);
      this.hover = -1;

      for (int i = 0; i < 9; i++) {
         int[] xy = this.cellXY(i);
         int x = xy[0];
         int y = xy[1];
         boolean filled = i < layouts.size() && layouts.get(i) != null;
         boolean isHover = mx >= x && mx <= x + 40 && my >= y && my <= y + 40 && filled;
         if (isHover) {
            this.hover = i;
         }

         int bg = glass ? 1711276032 : -14935010;
         UiTheme.drawRoundRect(ctx, x, y, x + 40, y + 40, 6, bg);
         UiTheme.drawRoundRectOutline(ctx, x, y, x + 40, y + 40, 6, isHover ? -13577896 : (filled ? 1157627903 : 587202559));
         if (filled) {
            Layout p = layouts.get(i);
            ItemStack icon = new ItemStack(UiTheme.parseItem(p.iconItemId == null ? "minecraft:stone" : p.iconItemId));
            int off = 12;
            ctx.item(icon, x + off, y + off);
            if (i == active) {
               UiTheme.drawRoundRectOutline(ctx, x - 1, y - 1, x + 40 + 1, y + 40 + 1, 7, -13577896);
            }
         }

         String num = String.valueOf(i + 1);
         int ntw = this.font.width(num);
         ctx.text(this.font, num, x + (40 - ntw) / 2, y + 40 + 2, filled ? -855310 : -7434605, false);
      }

      String sub = this.hover >= 0 ? layouts.get(this.hover).name : "Click a layout, press 1-9, or Esc";
      int stw = this.font.width(sub);
      ctx.text(this.font, sub, this.panelX + (this.panelW - stw) / 2, this.panelY + this.panelH - 50, -7434605, false);
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      List<Layout> layouts = this.cfg.layouts == null ? List.of() : this.cfg.layouts;

      for (int i = 0; i < 9 && i < layouts.size(); i++) {
         int[] xy = this.cellXY(i);
         int x = xy[0];
         int y = xy[1];
         if (layouts.get(i) != null && mx >= x && mx <= x + 40 && my >= y && my <= y + 40) {
            this.pick(i);
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   public boolean keyPressed(KeyEvent input) {
      int code = input.key();
      if (code == 256) {
         this.onClose();
         return true;
      }

      if (code >= 49 && code <= 57) {
         int i = code - 49;
         int max = this.cfg.layouts == null ? 0 : this.cfg.layouts.size();
         if (i < max && this.cfg.layouts.get(i) != null) {
            this.pick(i);
            return true;
         }
      }

      return super.keyPressed(input);
   }

   private void pick(int idx) {
      this.onClose();
      if (this.onPick != null) {
         this.onPick.accept(idx);
      }
   }

   private void openEdit() {
      Minecraft.getInstance().gui.setScreen(new ConfigScreen(this.parent));
   }

   public void onClose() {
      Minecraft.getInstance().gui.setScreen(this.parent);
   }
}
