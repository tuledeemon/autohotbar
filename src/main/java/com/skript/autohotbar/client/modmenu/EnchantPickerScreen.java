package com.skript.autohotbar.client.modmenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

public class EnchantPickerScreen extends Screen {
   private final Screen parent;
   private final BiConsumer<String, Integer> onPick;
   private final boolean glass;
   private int panelW = 360;
   private int panelH = 260;
   private int panelX;
   private int panelY;
   private int listX;
   private int listY;
   private int listW;
   private int listH;
   private EditBox search;
   private final List<EnchantPickerScreen.Entry> all = new ArrayList<>();
   private final List<EnchantPickerScreen.Entry> filtered = new ArrayList<>();
   private double scrollY = 0.0;
   private double maxScroll = 0.0;
   private int level = 1;
   private static final int ROW_H = 18;

   public EnchantPickerScreen(Screen parent, boolean glass, BiConsumer<String, Integer> onPick) {
      super(Component.literal("Pick an enchantment"));
      this.parent = parent;
      this.glass = glass;
      this.onPick = onPick;
      this.loadEnchants();
   }

   private void loadEnchants() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Provider lookup = mc.level.registryAccess();

         try {
            RegistryLookup<Enchantment> reg = lookup.lookupOrThrow(Registries.ENCHANTMENT);

            for (Reference<Enchantment> e : reg.listElements().toList()) {
               ResourceKey<Enchantment> key = e.key();
               Identifier id = key.identifier();
               int max = 1;

               try {
                  max = ((Enchantment)e.value()).getMaxLevel();
               } catch (Exception var10) {
               }

               String dn = UiTheme.prettifyId(id);
               this.all.add(new EnchantPickerScreen.Entry(id.toString(), dn, max));
            }

            this.all.sort((a, b) -> a.displayName().compareToIgnoreCase(b.displayName()));
         } catch (Exception var11) {
         }

         this.filtered.addAll(this.all);
      }
   }

   protected void init() {
      this.panelX = (this.width - this.panelW) / 2;
      this.panelY = (this.height - this.panelH) / 2;
      this.listX = this.panelX + 16;
      this.listY = this.panelY + 64;
      this.listW = this.panelW - 32;
      this.listH = this.panelH - 64 - 40;
      this.search = new EditBox(this.font, this.panelX + 16, this.panelY + 36, this.panelW - 32, 18, Component.literal("Search"));
      this.search.setMaxLength(64);
      this.search.setTextColor(-1);
      this.search.setResponder(this::applyFilter);
      this.addRenderableWidget(this.search);
      this.setInitialFocus(this.search);
      int btnW = 80;
      int btnH = 20;
      int by = this.panelY + this.panelH - 28;
      this.addRenderableWidget(
         Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(this.panelX + this.panelW - btnW - 12, by, btnW, btnH).build()
      );
      this.addRenderableWidget(Button.builder(Component.literal("-"), b -> {
         if (this.level > 1) {
            this.level--;
         }
      }).bounds(this.panelX + 16, by, 20, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
         if (this.level < 10) {
            this.level++;
         }
      }).bounds(this.panelX + 16 + 60, by, 20, 20).build());
   }

   private void applyFilter(String q) {
      this.filtered.clear();
      String n = q == null ? "" : q.toLowerCase(Locale.ROOT).trim();
      if (n.isEmpty()) {
         this.filtered.addAll(this.all);
      } else {
         for (EnchantPickerScreen.Entry e : this.all) {
            if (e.displayName().toLowerCase(Locale.ROOT).contains(n) || e.id().toLowerCase(Locale.ROOT).contains(n)) {
               this.filtered.add(e);
            }
         }
      }

      this.scrollY = 0.0;
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (mx >= this.listX && mx <= this.listX + this.listW && my >= this.listY && my <= this.listY + this.listH) {
         int idx = (int)((my - this.listY + this.scrollY) / 18.0);
         if (idx >= 0 && idx < this.filtered.size()) {
            EnchantPickerScreen.Entry e = this.filtered.get(idx);
            this.onPick.accept(e.id(), Math.min(this.level, Math.max(1, e.maxLevel())));
            this.onClose();
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   public boolean mouseScrolled(double mx, double my, double hAmt, double vAmt) {
      if (mx >= this.listX && mx <= this.listX + this.listW && my >= this.listY && my <= this.listY + this.listH) {
         this.scrollY -= vAmt * 18.0;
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
      ctx.text(this.font, "Pick an enchantment", this.panelX + 16, this.panelY + 14, -1, false);
      String count = this.filtered.size() + " of " + this.all.size();
      ctx.text(this.font, count, this.panelX + this.panelW - 16 - this.font.width(count), this.panelY + 14, -7434605, false);
      UiTheme.drawRoundRect(ctx, this.panelX + 15, this.panelY + 35, this.panelX + this.panelW - 15, this.panelY + 55, 3, -14935010);
      UiTheme.drawRoundRect(ctx, this.listX - 1, this.listY - 1, this.listX + this.listW + 1, this.listY + this.listH + 1, 6, -14935010);
      ctx.enableScissor(this.listX, this.listY, this.listX + this.listW, this.listY + this.listH);
      this.maxScroll = Math.max(0, this.filtered.size() * 18 - this.listH);
      if (this.scrollY > this.maxScroll) {
         this.scrollY = this.maxScroll;
      }

      for (int i = 0; i < this.filtered.size(); i++) {
         int ry = this.listY + i * 18 - (int)this.scrollY;
         if (ry + 18 >= this.listY) {
            if (ry > this.listY + this.listH) {
               break;
            }

            boolean hover = mx >= this.listX && mx <= this.listX + this.listW && my >= ry && my <= ry + 18;
            if (hover) {
               ctx.fill(this.listX, ry, this.listX + this.listW, ry + 18, 872415231);
            }

            EnchantPickerScreen.Entry e = this.filtered.get(i);
            ctx.text(this.font, e.displayName(), this.listX + 8, ry + 5, -855310, false);
            String maxLbl = "max " + e.maxLevel();
            ctx.text(this.font, maxLbl, this.listX + this.listW - 8 - this.font.width(maxLbl), ry + 5, -7434605, false);
         }
      }

      ctx.disableScissor();
      int by = this.panelY + this.panelH - 28;
      UiTheme.drawRoundRect(ctx, this.panelX + 16 + 22, by, this.panelX + 16 + 58, by + 20, 3, -14935010);
      String lvlStr = "Lv " + this.level;
      int tw = this.font.width(lvlStr);
      ctx.text(this.font, lvlStr, this.panelX + 16 + 22 + (36 - tw) / 2, by + 6, -855310, false);
      ctx.text(this.font, "Click a row to pick at this level", this.panelX + 16 + 84, by + 6, -7434605, false);
      if (this.all.isEmpty()) {
         String hint = "Enter a world first — enchant registry isn't loaded.";
         int tw2 = this.font.width(hint);
         ctx.text(this.font, hint, this.panelX + (this.panelW - tw2) / 2, this.listY + this.listH / 2 - 4, -47814, false);
      }
   }

   public void onClose() {
      Minecraft.getInstance().gui.setScreen(this.parent);
   }

   private record Entry(String id, String displayName, int maxLevel) {
   }
}
