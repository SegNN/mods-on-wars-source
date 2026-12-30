package com.fullfud.fullfud.client.screen;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class FpvHudButton extends AbstractWidget {
   private final Runnable onPress;
   private boolean selected;

   public FpvHudButton(int x, int y, int width, int height, Component message, Runnable onPress) {
      super(x, y, width, height, message);
      this.onPress = Objects.requireNonNull(onPress, "onPress");
   }

   public void setSelected(boolean selected) {
      this.selected = selected;
   }

   public void onClick(double mouseX, double mouseY) {
      if (this.active) {
         this.onPress.run();
      }
   }

   protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int x1 = this.getX();
      int y1 = this.getY();
      int x2 = x1 + this.width;
      int y2 = y1 + this.height;
      Font font = Minecraft.getInstance().font;
      int fill = -871492838;
      int border = 1715951210;
      int text = 15199734;
      if (!this.active) {
         fill = -2012211941;
         border = 1716543600;
         text = 7305348;
      } else if (this.selected) {
         fill = -870899152;
         border = -1435662941;
      } else if (this.isHoveredOrFocused()) {
         fill = -1206576349;
         border = -1435662941;
      }

      graphics.fill(x1, y1, x2, y2, fill);
      graphics.fill(x1, y1, x2, y1 + 1, border);
      graphics.fill(x1, y2 - 1, x2, y2, border);
      graphics.fill(x1, y1, x1 + 1, y2, border);
      graphics.fill(x2 - 1, y1, x2, y2, border);
      graphics.drawCenteredString(font, FpvHudUi.fitText(font, this.getMessage(), this.width - 10), x1 + this.width / 2, y1 + (this.height - 8) / 2, text);
   }

   protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      this.defaultButtonNarrationText(narrationElementOutput);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (!this.active || !this.visible) {
         return false;
      } else if (keyCode != 257 && keyCode != 32) {
         return super.keyPressed(keyCode, scanCode, modifiers);
      } else {
         this.onPress.run();
         return true;
      }
   }
}
