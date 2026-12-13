package com.skript.autohotbar.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.skript.autohotbar.client.modmenu.ConfigScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Commands {
   private Commands() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, registryAccess) -> {
               LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("autohotbar");
               root.then(ClientCommands.literal("arrange").executes(ctx -> {
                  HotbarRearranger.rearrange(Minecraft.getInstance());
                  return 1;
               }));
               root.then(
                  ClientCommands.literal("toggle")
                     .executes(
                        ctx -> {
                           ConfigManager.get().enabled = !ConfigManager.get().enabled;
                           ConfigManager.save();
                           ((FabricClientCommandSource)ctx.getSource())
                              .sendFeedback(Component.literal("§7AutoHotbar: " + (ConfigManager.get().enabled ? "§aenabled" : "§cdisabled")));
                           return 1;
                        }
                     )
               );
               root.then(ClientCommands.literal("reload").executes(ctx -> {
                  ConfigManager.load();
                  ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§7AutoHotbar config reloaded."));
                  return 1;
               }));
               root.then(ClientCommands.literal("config").executes(ctx -> {
                  Minecraft mc = Minecraft.getInstance();
                  mc.execute(() -> mc.gui.setScreen(new ConfigScreen(mc.gui.screen())));
                  return 1;
               }));
               root.then(ClientCommands.literal("help").executes(Commands::help));
               root.executes(Commands::help);
               dispatcher.register(root);
            }
         );
   }

   private static int help(CommandContext<FabricClientCommandSource> ctx) {
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§7── AutoHotbar ──"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar arrange §7— rearrange the hotbar now"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar config §7— open the config GUI"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar toggle §7— enable / disable the mod"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar reload §7— reload config from disk"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§8Default keys: R (rearrange), H (open config) — rebind in Controls."));
      return 1;
   }
}
