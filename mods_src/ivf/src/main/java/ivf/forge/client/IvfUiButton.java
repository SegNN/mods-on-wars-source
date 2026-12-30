package ivf.forge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

final class IvfUiButton extends AbstractButton {
   private final Runnable action;
   private final boolean outlined;
   private boolean chosen;
   private String label;

   IvfUiButton(int x, int y, int width, int height, String label, boolean outlined, Runnable action) {
      super(x, y, width, height, Component.literal(label));
      this.action = action;
      this.outlined = outlined;
      this.label = label;
   }

   void setChosen(boolean chosen) {
      this.chosen = chosen;
   }

   void setLabel(String label) {
      this.label = label;
      this.setMessage(Component.literal(label));
   }

   public void onPress() {
      this.action.run();
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int fill = this.chosen ? -1726605802 : (this.active && this.isHoveredOrFocused() ? -1724895184 : -1728053248);
      IvfUi.pixelPanel(g, this.getX(), this.getY(), this.width, this.height, 2, fill);
      if (this.outlined) {
         IvfUi.pixelOutline(
            g,
            this.getX(),
            this.getY(),
            this.width,
            this.height,
            2,
            !this.chosen && (!this.active || !this.isHoveredOrFocused()) ? 1509949439 : -1275068417
         );
      } else if (this.chosen || this.active && this.isHoveredOrFocused()) {
         g.fill(this.getX() + 4, this.getY() + this.height - 3, this.getX() + this.width - 4, this.getY() + this.height - 2, -1);
      }

      Font font = Minecraft.getInstance().font;
      float scale = 0.85F;
      String text = IvfUi.fit(font, this.label, this.width - 6, scale);
      int w = Math.round(font.width(text) * scale);
      IvfUi.text(
         g,
         font,
         text,
         this.getX() + (this.width - w) / 2,
         this.getY() + (this.height - Math.round(8.0F * scale)) / 2,
         this.active ? -1 : -5921371,
         scale
      );
   }

   protected void updateWidgetNarration(NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }
}
