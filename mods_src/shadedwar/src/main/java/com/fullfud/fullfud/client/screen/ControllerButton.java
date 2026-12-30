package com.fullfud.fullfud.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class ControllerButton extends FpvHudButton {
   private boolean selected;

   public ControllerButton(int x, int y, int width, int height, Component message, Runnable action) {
      super(x, y, width, height, message, action);
   }

   @Override
   public void setSelected(boolean selected) {
      this.selected = selected;
   }

   @Override
   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int x = this.getX();
      int y = this.getY();
      int fill = !this.active ? 808267829 : (this.selected ? -968208296 : (this.isHoveredOrFocused() ? -1338162873 : -2144522187));
      ControllerUi.pixelPanel(g, x, y, this.width, this.height, 3, fill);
      if (this.active && (this.isHoveredOrFocused() || this.selected)) {
         g.fill(x + 8, y + this.height - 3, x + this.width - 8, y + this.height - 2, this.selected ? -4404524 : -6051665);
      }

      Font font = Minecraft.getInstance().font;
      String label = ControllerUi.fitText(font, this.getMessage(), this.width - 12);
      g.drawString(font, label, x + (this.width - font.width(label)) / 2, y + (this.height - 8) / 2, this.active ? -1841689 : -9209472, false);
   }
}
