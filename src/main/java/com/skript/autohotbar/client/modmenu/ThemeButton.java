package com.skript.autohotbar.client.modmenu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class ThemeButton extends Button {
   private final Font font;
   private final boolean primary;

   ThemeButton(Font font, int x, int y, int width, int height, String label, boolean primary, OnPress action) {
      super(x, y, width, height, Component.literal(label), action, DEFAULT_NARRATION);
      this.font = font;
      this.primary = primary;
   }

   @Override
   protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      int x = getX();
      int y = getY();
      boolean highlight = active && isHoveredOrFocused();
      if (!active) {
         UiTheme.drawRoundRect(graphics, x, y, getRight(), getBottom(), 4, UiTheme.C_INPUT_BG);
      } else if (primary) {
         int background = highlight ? UiTheme.C_BUTTON_HOVER : UiTheme.C_GREEN;
         UiTheme.drawRoundRect(graphics, x, y, getRight(), getBottom(), 4, background);
      } else {
         UiTheme.drawGlassButton(graphics, x, y, getWidth(), getHeight(), highlight);
      }
      if (highlight && (primary || isFocused())) {
         int border = primary ? UiTheme.C_GREEN : UiTheme.C_TEXT;
         UiTheme.drawRoundRectOutline(graphics, x, y, getRight(), getBottom(), 4, border);
      }

      int color = !active ? UiTheme.C_DIM : primary && !highlight ? UiTheme.C_INPUT_BG : UiTheme.C_TEXT;
      String label = font.plainSubstrByWidth(getMessage().getString(), getWidth() - 8);
      graphics.text(font, label, x + (getWidth() - font.width(label)) / 2, y + (getHeight() - 8) / 2, color, false);
   }
}
