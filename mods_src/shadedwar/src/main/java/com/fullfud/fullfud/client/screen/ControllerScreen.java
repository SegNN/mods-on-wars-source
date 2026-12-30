package com.fullfud.fullfud.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class ControllerScreen extends Screen {
   private ControllerViewport viewport;

   protected ControllerScreen(Component title) {
      super(title);
   }

   protected final void init() {
      this.viewport = ControllerViewport.fit(this.width, this.height);
      this.width = this.viewport.width();
      this.height = this.viewport.height();
      this.initController();
   }

   protected abstract void initController();

   protected abstract void renderController(GuiGraphics var1, int var2, int var3, float var4);

   public final void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      graphics.pose().pushPose();
      graphics.pose().scale(this.viewport.scale(), this.viewport.scale(), 1.0F);

      try {
         this.renderController(graphics, (int)this.viewport.pointer(mouseX), (int)this.viewport.pointer(mouseY), partialTick);
      } finally {
         graphics.pose().popPose();
      }
   }

   protected final void renderControls(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
   }

   public boolean mouseClicked(double x, double y, int button) {
      return super.mouseClicked(this.viewport.pointer(x), this.viewport.pointer(y), button);
   }

   public boolean mouseReleased(double x, double y, int button) {
      return super.mouseReleased(this.viewport.pointer(x), this.viewport.pointer(y), button);
   }

   public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      return super.mouseDragged(this.viewport.pointer(x), this.viewport.pointer(y), button, this.viewport.pointer(dx), this.viewport.pointer(dy));
   }

   public boolean mouseScrolled(double x, double y, double amount) {
      return super.mouseScrolled(this.viewport.pointer(x), this.viewport.pointer(y), amount);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
