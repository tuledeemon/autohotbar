package com.skript.autohotbar.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.skript.autohotbar.client.modmenu.ConfigScreen;
import com.skript.autohotbar.client.modmenu.WheelScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class Keybinds {
   public static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath("autohotbar", "main"));
   public static KeyMapping REARRANGE;
   public static KeyMapping OPEN_CONFIG;

   private Keybinds() {
   }

   public static void register() {
      REARRANGE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autohotbar.rearrange", Type.KEYSYM, 82, CATEGORY));
      OPEN_CONFIG = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autohotbar.open_config", Type.KEYSYM, 72, CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register(Keybinds::onTick);
   }

   private static void onTick(Minecraft mc) {
      if (mc != null) {
         while (REARRANGE.consumeClick()) {
            if (mc.gui.screen() == null && mc.player != null) {
               Config cfg = ConfigManager.get();
               if (cfg.enabled) {
                  if (cfg.complexity == Config.Complexity.SIMPLE) {
                     mc.gui.setScreen(new WheelScreen(null, cfg, idx -> {
                        cfg.activeLayout = idx;
                        ConfigManager.save();
                        runAction(mc, cfg);
                     }));
                  } else {
                     runAction(mc, cfg);
                  }
               }
            }
         }

         while (OPEN_CONFIG.consumeClick()) {
            if (mc.gui.screen() == null) {
               mc.gui.setScreen(new ConfigScreen(null));
            }
         }
      }
   }

   private static void runAction(Minecraft mc, Config cfg) {
      if (cfg.mode == Config.Mode.MANUAL) {
         InventoryOverlay.armNext();
         if (mc.player != null) {
            mc.gui.hud.setOverlayMessage(Component.literal("§7AutoHotbar: open inventory to see layout"), false);
         }
      } else {
         HotbarRearranger.rearrange(mc);
      }
   }
}
