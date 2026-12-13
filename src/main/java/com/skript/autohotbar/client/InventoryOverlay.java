package com.skript.autohotbar.client;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.Slot;

public final class InventoryOverlay {
   private static Screen armedScreen;
   private static boolean armNextOpen;

   private InventoryOverlay() {
   }

   public static void armNext() {
      armNextOpen = true;
   }

   public static void armFor(Screen screen) {
      armedScreen = screen;
      armNextOpen = false;
   }

   public static void render(GuiGraphicsExtractor ctx, List<Slot> slots, int screenX, int screenY) {
      Config cfg = ConfigManager.get();
      if (cfg.enabled && cfg.mode == Config.Mode.MANUAL) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            Screen current = mc.gui.screen();
            if (armNextOpen && current != null && current != armedScreen) {
               armedScreen = current;
               armNextOpen = false;
            }

            if (current == armedScreen) {
               Font tr = mc.font;
               KeyMapping[] hotbarKeys = mc.options.keyHotbarSlots;
               HotbarRearranger.Plan plan = HotbarRearranger.plan(cfg, HotbarRearranger.snapshot(mc.player.getInventory()));
               int fillColor = withAlpha(cfg.manualHighlightColor, cfg.manualHighlightAlpha);
               int borderColor = cfg.manualHighlightColor | 0xFF000000;

               for (int hb = 0; hb < LoadoutSlots.TARGET_COUNT; hb++) {
                  int origin = plan.desired[hb];
                  if (origin >= 0 && origin < LoadoutSlots.SOURCE_COUNT && origin != LoadoutSlots.destination(hb)) {
                     int screenSlotId = LoadoutSlots.menuIndex(origin);
                     Slot found = null;

                     for (Slot s : slots) {
                        if (s.index == screenSlotId) {
                           found = s;
                           break;
                        }
                     }

                     if (found != null) {
                        int sx = screenX + found.x;
                        int sy = screenY + found.y;
                        drawSlotHighlight(ctx, sx, sy, fillColor, borderColor);
                        String keyText = keyLabel(hb == LoadoutSlots.OFFHAND ? mc.options.keySwapOffhand : hotbarKeys[hb]);
                        if (keyText.isEmpty()) {
                           keyText = hb == LoadoutSlots.OFFHAND ? "Offhand" : String.valueOf(hb + 1);
                        }

                        drawLabel(ctx, tr, keyText, sx, sy, cfg.manualLabelPosition);
                     }
                  }
               }
            }
         }
      }
   }

   public static String keyLabel(KeyMapping kb) {
      String tk = kb.saveString();
      if (tk != null && tk.startsWith("key.mouse.")) {
         String rest = tk.substring("key.mouse.".length());

         return switch (rest) {
            case "left" -> {
               String var11 = "LMB";
               yield var11;
            }
            case "right" -> {
               String var10 = "RMB";
               yield var10;
            }
            case "middle" -> {
               String var9 = "MMB";
               yield var9;
            }
            default -> {
               try {
                  yield "MB" + Integer.parseInt(rest);
               } catch (NumberFormatException e) {
                  yield kb.getTranslatedKeyMessage().getString();
               }
            }
         };
      } else {
         return kb.getTranslatedKeyMessage().getString();
      }
   }

   private static void drawSlotHighlight(GuiGraphicsExtractor ctx, int sx, int sy, int fillColor, int borderColor) {
      ctx.fill(sx, sy, sx + 16, sy + 16, fillColor);
      ctx.fill(sx - 1, sy - 1, sx + 17, sy, borderColor);
      ctx.fill(sx - 1, sy + 16, sx + 17, sy + 17, borderColor);
      ctx.fill(sx - 1, sy, sx, sy + 16, borderColor);
      ctx.fill(sx + 16, sy, sx + 17, sy + 16, borderColor);
   }

   private static void drawLabel(GuiGraphicsExtractor ctx, Font tr, String text, int sx, int sy, Config.LabelPosition pos) {
      int tw = tr.width(text);
      int tx;
      int ty;
      switch (pos) {
         case BELOW:
            tx = sx + (16 - tw) / 2;
            ty = sy + 17;
            break;
         case OVERLAY:
            tx = sx + 16 - tw;
            ty = sy + 16 - 7;
            break;
         default:
            tx = sx + (16 - tw) / 2;
            ty = sy - 9;
      }

      ctx.fill(tx - 2, ty - 1, tx + tw + 2, ty + 9, -1073741824);
      ctx.text(tr, text, tx, ty, -1, false);
   }

   private static int withAlpha(int argb, int alpha) {
      return Math.max(0, Math.min(255, alpha)) << 24 | argb & 16777215;
   }
}
