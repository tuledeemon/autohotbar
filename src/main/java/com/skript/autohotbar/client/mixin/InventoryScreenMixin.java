package com.skript.autohotbar.client.mixin;

import com.skript.autohotbar.client.InventoryOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> {
   private InventoryScreenMixin(InventoryMenu menu, Inventory inv, Component title) {
      super(menu, inv, title);
   }

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void autohotbar$renderManualOverlays(GuiGraphicsExtractor ctx, int mx, int my, float delta, CallbackInfo ci) {
      InventoryOverlay.render(ctx, ((InventoryMenu)this.menu).slots, this.leftPos, this.topPos);
   }
}
