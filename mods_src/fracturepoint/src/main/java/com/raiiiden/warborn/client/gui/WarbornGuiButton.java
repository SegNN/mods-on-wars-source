package com.raiiiden.warborn.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class WarbornGuiButton extends AbstractButton {
   private final WarbornGuiButton.PressHandler onPress;
   private WarbornGuiButton.Style style = WarbornGuiButton.Style.ACCENT;

   public WarbornGuiButton(int x, int y, int width, int height, Component message, WarbornGuiButton.PressHandler onPress) {
      super(x, y, width, height, message);
      this.onPress = onPress;
   }

   public WarbornGuiButton style(WarbornGuiButton.Style style) {
      this.style = style;
      return this;
   }

   public void onPress() {
      this.onPress.onPress(this);
   }

   protected void renderWidget(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
      int x = this.getX();
      int y = this.getY();
      int w = this.width;
      int h = this.height;
      int bg = !this.active ? -13421773 : (this.isHovered ? -12961222 : -14342875);
      int accent = this.accentColor();
      int topStripe = this.active ? (this.isHovered ? accent : dim(accent)) : -12303292;
      gfx.fill(x, y, x + w, y + h, bg);
      gfx.fill(x, y, x + w, y + 2, topStripe);
      gfx.renderOutline(x, y, w, h, this.active ? accent : -11184811);
      int textColor = this.active ? 16777215 : -7829368;
      if (this.style == WarbornGuiButton.Style.TAB_ACTIVE) {
         textColor = -10496;
      } else if (this.style == WarbornGuiButton.Style.DANGER && this.active) {
         textColor = this.isHovered ? -21846 : -39322;
      }

      gfx.drawCenteredString(Minecraft.getInstance().font, this.getMessage(), x + w / 2, y + (h - 8) / 2, textColor);
   }

   private int accentColor() {
      return switch (this.style) {
         case ACCENT, TAB_ACTIVE -> -10496;
         case DANGER -> -48060;
         case NEUTRAL -> -5592406;
         case TAB -> -10066330;
      };
   }

   private static int dim(int color) {
      int a = color >> 24 & 0xFF;
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      return a << 24 | r * 3 / 4 << 16 | g * 3 / 4 << 8 | b * 3 / 4;
   }

   public void updateWidgetNarration(NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }

   @FunctionalInterface
   public interface PressHandler {
      void onPress(WarbornGuiButton var1);
   }

   public static enum Style {
      ACCENT,
      DANGER,
      NEUTRAL,
      TAB,
      TAB_ACTIVE;
   }
}
