package com.skript.autohotbar.client.modmenu;

import com.skript.autohotbar.client.Layout;
import com.skript.autohotbar.client.LayoutCapture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class NewLayoutScreen extends Screen {
   private final Screen parent;
   private final int index;
   private final boolean glass;
   private final Consumer<Layout> onCreate;
   private EditBox name;
   private String draftName;
   private int panelX;
   private int panelY;
   private int panelWidth;
   private static final int PANEL_HEIGHT = 164;

   NewLayoutScreen(Screen parent, int index, boolean glass, Consumer<Layout> onCreate) {
      super(Component.literal("New Simple Layout"));
      this.parent = parent;
      this.index = index;
      this.glass = glass;
      this.onCreate = onCreate;
      this.draftName = "Layout " + (index + 1);
   }

   @Override
   protected void init() {
      panelWidth = Math.min(352, width - 24);
      panelX = (width - panelWidth) / 2;
      panelY = (height - PANEL_HEIGHT) / 2;
      int x = panelX + 16;
      int innerWidth = panelWidth - 32;
      name = new EditBox(font, x + 8, panelY + 53, innerWidth - 16, 14, Component.literal("Layout name"));
      name.setBordered(false);
      name.setTextColor(UiTheme.C_TEXT);
      name.setMaxLength(48);
      name.setValue(draftName);
      name.setResponder(value -> draftName = value);
      addRenderableWidget(name);

      ThemeButton capture = new ThemeButton(font, x, panelY + 80, innerWidth, 24, "Use Current Hotbar & Offhand", true,
         button -> create(true));
      capture.active = Minecraft.getInstance().player != null;
      addRenderableWidget(capture);
      addRenderableWidget(new ThemeButton(font, x, panelY + 110, innerWidth, 22, "Start Empty", false, button -> create(false)));
      addRenderableWidget(new ThemeButton(font, panelX + panelWidth - 88, panelY + 138, 72, 18, "Cancel", false, button -> onClose()));
      setInitialFocus(name);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      super.extractBackground(graphics, mouseX, mouseY, delta);
      UiTheme.drawDialog(graphics, width, height, panelX, panelY, panelWidth, PANEL_HEIGHT, glass);
      graphics.text(font, title, panelX + 16, panelY + 14, UiTheme.C_TITLE, false);
      graphics.text(font, "Layout name", panelX + 16, panelY + 34, UiTheme.C_LABEL, false);
      UiTheme.drawCard(graphics, panelX + 16, panelY + 46, panelWidth - 32, 24, glass);
      if (name != null && name.isFocused()) {
         UiTheme.drawRoundRectOutline(graphics, panelX + 16, panelY + 46, panelX + panelWidth - 16, panelY + 70, 8, UiTheme.C_GREEN);
      }
   }

   private void create(boolean capture) {
      var player = Minecraft.getInstance().player;
      if (capture && player == null) {
         return;
      }
      String label = name.getValue().strip();
      if (label.isEmpty()) {
         label = "Layout " + (index + 1);
      }
      onCreate.accept(capture ? LayoutCapture.capture(label, player.getInventory()) : new Layout(label, "minecraft:stone"));
      onClose();
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().gui.setScreen(parent);
   }
}
