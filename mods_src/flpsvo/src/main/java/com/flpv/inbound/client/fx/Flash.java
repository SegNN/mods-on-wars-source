package com.flpv.inbound.client.fx;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Flash {
   public static final float FLOOR = 0.01F;
   public static final float CALM = 0.4F;
   private static float intensity;
   private static float decay = 0.75F;
   private static int color = 16774352;

   private Flash() {
   }

   public static void trigger(float var0, float var1, int var2) {
      float var3 = (float)(var0 * (Double)InboundConfig.CLIENT.flash.get());
      if (calm()) {
         var3 = Math.min(var3, 0.4F);
      }

      if (var3 > intensity) {
         intensity = Math.min(1.0F, var3);
         decay = var1;
         color = var2;
      }
   }

   public static boolean calm() {
      return (Boolean)Minecraft.getInstance().options.hideLightningFlash().get();
   }

   public static void tick() {
      intensity = intensity * decay;
      if (intensity < 0.01F) {
         intensity = 0.0F;
      }
   }

   public static void reset() {
      intensity = 0.0F;
   }

   public static float intensity() {
      return intensity;
   }

   public static void render(GuiGraphics var0, DeltaTracker var1) {
      if (!(intensity <= 0.0F)) {
         int var2 = Math.min(255, (int)(intensity * 255.0F));
         var0.fill(0, 0, var0.guiWidth(), var0.guiHeight(), var2 << 24 | color);
      }
   }
}
