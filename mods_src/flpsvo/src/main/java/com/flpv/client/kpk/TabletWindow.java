package com.flpv.client.kpk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;

public interface TabletWindow extends GuiEventListener {
   void render(GuiGraphics var1, double var2, double var4, float var6);

   default void prepareSurface(TabletSurfaceView var1) {
   }

   default void renderSurfaceOverlay(TabletSurfaceView var1) {
   }

   default void close() {
   }

   default boolean isOpaque() {
      return false;
   }

   default boolean capturesKeyboard() {
      return false;
   }

   default boolean handleBack() {
      return false;
   }

   default void mouseCaptureCancelled(double var1, double var3, int var5) {
      this.mouseReleased(var1, var3, var5);
   }

   default float fullscreen() {
      return 0.0F;
   }
}
