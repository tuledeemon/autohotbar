package com.skript.autohotbar.client.modmenu;

import com.skript.autohotbar.client.rule.ItemRule;
import com.skript.autohotbar.client.rule.WeaponCategory;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments.Mutable;

public final class UiTheme {
   public static final int C_DIM_OVERLAY = -1442840576;
   public static final int C_DIM_OVERLAY_GLASS = 1140850688;
   public static final int C_PANEL_BG = -233038818;
   public static final int C_PANEL_BG_GLASS = 1427905566;
   public static final int C_PANEL_BORDER = 1157627903;
   public static final int C_PANEL_BORDER_GLASS = 1728053247;
   public static final int C_CARD_BG = -13882322;
   public static final int C_CARD_BG_GLASS = 1996488704;
   public static final int C_TAB_SELECT = -12961220;
   public static final int C_TAB_HOVER = 1442840575;
   public static final int C_TEXT = -855310;
   public static final int C_LABEL = -1381654;
   public static final int C_DIM = -7434605;
   public static final int C_DESC = -6776675;
   public static final int C_GREEN = -13577896;
   public static final int C_RED = -47814;
   public static final int C_TOGGLE_OFF = -12040118;
   public static final int C_KNOB = -1;
   public static final int C_DIVIDER = 872415231;
   public static final int C_TITLE = -1;
   public static final int C_INPUT_BG = -14935010;
   public static final int C_BUTTON_BG = -12961220;
   public static final int C_BUTTON_HOVER = -12040118;
   public static final int C_SLOT_BG = -14935010;
   public static final int C_SLOT_BG_GLASS = 1711276032;
   public static final int C_SLOT_BORDER = 1157627903;
   public static final int C_SLOT_HOVER = 872415231;
   public static final int C_SLOT_SELECTED = -13577896;
   public static final int[] PRESET_COLORS = new int[]{-13577896, -16087809, -47814, -10742, -4236558, -24822, -10169601, -51361, -5592406};
   public static final int TOGGLE_W = 36;
   public static final int TOGGLE_H = 18;
   public static final int SLOT_SIZE = 22;
   public static final int ITEM_SIZE = 16;

   private UiTheme() {
   }

   static void drawDialog(GuiGraphicsExtractor ctx, int screenWidth, int screenHeight, int x, int y, int w, int h, boolean glass) {
      ctx.fill(0, 0, screenWidth, screenHeight, glass ? C_DIM_OVERLAY_GLASS : C_DIM_OVERLAY);
      drawPanel(ctx, x, y, w, h, glass);
   }

   public static void drawPanel(GuiGraphicsExtractor ctx, int x, int y, int w, int h, boolean glass) {
      int bg = glass ? 1427905566 : -233038818;
      int border = glass ? 1728053247 : 1157627903;
      drawRoundRect(ctx, x, y, x + w, y + h, 12, bg);
      drawRoundRectOutline(ctx, x, y, x + w, y + h, 12, border);
   }

   public static void drawCard(GuiGraphicsExtractor ctx, int x, int y, int w, int h, boolean glass) {
      int bg = glass ? 1996488704 : -13882322;
      drawRoundRect(ctx, x, y, x + w, y + h, 8, bg);
   }

   public static void drawSlot(GuiGraphicsExtractor ctx, int x, int y, boolean hover, boolean selected, boolean glass) {
      int bg = glass ? 1711276032 : -14935010;
      drawRoundRect(ctx, x, y, x + 22, y + 22, 5, bg);
      drawRoundRectOutline(ctx, x, y, x + 22, y + 22, 5, selected ? -13577896 : 1157627903);
      if (hover && !selected) {
         drawRoundRect(ctx, x, y, x + 22, y + 22, 5, 872415231);
      }

      if (selected) {
         drawRoundRectOutline(ctx, x - 1, y - 1, x + 22 + 1, y + 22 + 1, 6, -13577896);
      }
   }

   public static void drawItemInSlot(GuiGraphicsExtractor ctx, ItemStack stack, int slotX, int slotY) {
      if (stack != null && !stack.isEmpty()) {
         int offset = 3;
         ctx.item(stack, slotX + offset, slotY + offset);
      }
   }

   static void drawNumberedSlot(GuiGraphicsExtractor ctx, Font font, int x, int y, ItemStack stack,
      String number, boolean hover, boolean selected, boolean glass) {
      drawSlot(ctx, x, y, hover, selected, glass);
      drawItemInSlot(ctx, stack, x, y);
      ctx.text(font, number, x + (SLOT_SIZE - font.width(number)) / 2, y + SLOT_SIZE + 3, selected ? C_TEXT : C_DIM, false);
   }

   public static void drawToggle(GuiGraphicsExtractor ctx, int x, int y, boolean on) {
      int bg = on ? -13577896 : -12040118;
      drawRoundRect(ctx, x, y, x + 36, y + 18, 9, bg);
      int knobR = 7;
      int knobX = on ? x + 36 - 2 - knobR * 2 : x + 2;
      int knobY = y + 2;
      drawRoundRect(ctx, knobX, knobY, knobX + knobR * 2, knobY + knobR * 2, knobR, -1);
   }

   public static void drawGlassButton(GuiGraphicsExtractor ctx, int x, int y, int w, int h, boolean hover) {
      drawRoundRect(ctx, x, y, x + w, y + h, 4, hover ? -12040118 : -12961220);
   }

   public static void drawRoundRect(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int r, int color) {
      if (r <= 0) {
         ctx.fill(x1, y1, x2, y2, color);
      } else {
         ctx.fill(x1 + r, y1, x2 - r, y2, color);
         ctx.fill(x1, y1 + r, x1 + r, y2 - r, color);
         ctx.fill(x2 - r, y1 + r, x2, y2 - r, color);

         for (int i = 0; i < r; i++) {
            int dy = r - 1 - i;
            int dx = (int)Math.round(Math.sqrt(r * r - dy * dy));
            ctx.fill(x1 + r - dx, y1 + i, x1 + r, y1 + i + 1, color);
            ctx.fill(x2 - r, y1 + i, x2 - r + dx, y1 + i + 1, color);
            ctx.fill(x1 + r - dx, y2 - i - 1, x1 + r, y2 - i, color);
            ctx.fill(x2 - r, y2 - i - 1, x2 - r + dx, y2 - i, color);
         }
      }
   }

   public static void drawRoundRectOutline(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int r, int color) {
      ctx.fill(x1 + r, y1, x2 - r, y1 + 1, color);
      ctx.fill(x1 + r, y2 - 1, x2 - r, y2, color);
      ctx.fill(x1, y1 + r, x1 + 1, y2 - r, color);
      ctx.fill(x2 - 1, y1 + r, x2, y2 - r, color);

      for (int i = 0; i < r; i++) {
         int dy = r - 1 - i;
         int dx = (int)Math.round(Math.sqrt(r * r - dy * dy));
         if (i == 0) {
            ctx.fill(x1 + r - dx, y1 + i, x1 + r, y1 + i + 1, color);
            ctx.fill(x2 - r, y1 + i, x2 - r + dx, y1 + i + 1, color);
            ctx.fill(x1 + r - dx, y2 - i - 1, x1 + r, y2 - i, color);
            ctx.fill(x2 - r, y2 - i - 1, x2 - r + dx, y2 - i, color);
         } else {
            int dxPrev = (int)Math.round(Math.sqrt(r * r - (dy + 1) * (dy + 1)));
            ctx.fill(x1 + r - dx, y1 + i, x1 + r - dxPrev + 1, y1 + i + 1, color);
            ctx.fill(x2 - r + dxPrev - 1, y1 + i, x2 - r + dx, y1 + i + 1, color);
            ctx.fill(x1 + r - dx, y2 - i - 1, x1 + r - dxPrev + 1, y2 - i, color);
            ctx.fill(x2 - r + dxPrev - 1, y2 - i - 1, x2 - r + dx, y2 - i, color);
         }
      }
   }

   public static ItemStack previewStack(ItemRule rule, Provider lookup) {
      if (rule == null) {
         return ItemStack.EMPTY;
      }

      if (rule.kind != ItemRule.Kind.SPECIFIC) {
         return rule.kind == ItemRule.Kind.WEAPON ? new ItemStack(representativeWeaponItem(rule.weaponCategory)) : ItemStack.EMPTY;
      }

      Item it = parseItem(rule.itemId);
      if (it != null && it != Items.AIR) {
         ItemStack stack = new ItemStack(it);
         if (lookup != null && rule.requiredEnchants != null && !rule.requiredEnchants.isEmpty()) {
            try {
               RegistryLookup<Enchantment> reg = lookup.lookupOrThrow(Registries.ENCHANTMENT);
               Mutable b = new Mutable((ItemEnchantments)stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));

               for (Entry<String, Integer> e : rule.requiredEnchants.entrySet()) {
                  try {
                     Identifier id = Identifier.parse(e.getKey());
                     ResourceKey<Enchantment> k = ResourceKey.create(Registries.ENCHANTMENT, id);
                     reg.get(k).ifPresent(entry -> b.set(entry, e.getValue()));
                  } catch (Exception var11) {
                  }
               }

               stack.set(DataComponents.ENCHANTMENTS, b.toImmutable());
            } catch (Exception var12) {
            }
         } else if (rule.mustBeEnchanted && lookup != null) {
            try {
               RegistryLookup<Enchantment> reg = lookup.lookupOrThrow(Registries.ENCHANTMENT);
               reg.get(Enchantments.UNBREAKING).ifPresent(entry -> {
                  Mutable bx = new Mutable(ItemEnchantments.EMPTY);
                  bx.set(entry, 1);
                  stack.set(DataComponents.ENCHANTMENTS, bx.toImmutable());
               });
            } catch (Exception var10) {
            }
         }

         return stack;
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static Item representativeWeaponItem(WeaponCategory cat) {
      return switch (cat) {
         case SWORD -> Items.DIAMOND_SWORD;
         case AXE -> Items.DIAMOND_AXE;
         case PICKAXE -> Items.DIAMOND_PICKAXE;
         case SHOVEL -> Items.DIAMOND_SHOVEL;
         case HOE -> Items.DIAMOND_HOE;
         case MACE -> Items.MACE;
         case BOW -> Items.BOW;
         case CROSSBOW -> Items.CROSSBOW;
         case TRIDENT -> Items.TRIDENT;
         case SPEAR -> {
            Item it = parseItem("minecraft:diamond_spear");
            yield it != null && it != Items.AIR ? it : Items.STICK;
         }
         case BLOCK -> Items.STONE;
         case RAIL -> Items.POWERED_RAIL;
      };
   }

   public static Item parseItem(String id) {
      if (id != null && !id.isBlank()) {
         try {
            Identifier ident = id.contains(":") ? Identifier.parse(id) : Identifier.fromNamespaceAndPath("minecraft", id);
            Item it = (Item)BuiltInRegistries.ITEM.getValue(ident);
            return it == Items.AIR && !ident.getPath().equals("air") ? null : it;
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static String prettifyId(Identifier id) {
      if (id == null) {
         return "";
      }

      String s = id.getPath().replace('_', ' ');
      StringBuilder out = new StringBuilder();
      boolean cap = true;

      for (char c : s.toCharArray()) {
         out.append(cap ? Character.toUpperCase(c) : c);
         cap = c == ' ';
      }

      return out.toString();
   }

   public static Tooltip itemTooltip(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? Tooltip.create(stack.getHoverName()) : null;
   }

   public static Holder<Enchantment> lookupEnchant(Provider lookup, String id) {
      if (lookup == null) {
         return null;
      }

      try {
         RegistryLookup<Enchantment> reg = lookup.lookupOrThrow(Registries.ENCHANTMENT);
         Identifier ident = Identifier.parse(id);
         ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, ident);
         Optional<Reference<Enchantment>> found = reg.get(key);
         return found.isPresent() ? (Holder)found.get() : null;
      } catch (Exception e) {
         return null;
      }
   }
}
