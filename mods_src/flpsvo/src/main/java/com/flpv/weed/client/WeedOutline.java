package com.flpv.weed.client;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

final class WeedOutline {
   private static Field effect;
   private static boolean broken;
   private static boolean used;

   private WeedOutline() {
   }

   static MultiBufferSource of(int var0) {
      OutlineBufferSource var1 = Minecraft.getInstance().renderBuffers().outlineBufferSource();
      var1.setColor(var0 >> 16 & 0xFF, var0 >> 8 & 0xFF, var0 & 0xFF, 255);
      used = true;
      return var1;
   }

   static void finish(float var0) {
      if (used) {
         used = false;
         Minecraft var1 = Minecraft.getInstance();
         var1.renderBuffers().outlineBufferSource().endOutlineBatch();
         PostChain var2 = chain(var1.levelRenderer);
         if (var2 != null) {
            var2.process(var0);
            var1.getMainRenderTarget().bindWrite(false);
         }
      }
   }

   private static PostChain chain(LevelRenderer var0) {
      if (broken) {
         return null;
      } else {
         try {
            if (effect == null) {
               effect = ObfuscationReflectionHelper.findField(LevelRenderer.class, "f_109412_");
            }

            return (PostChain)effect.get(var0);
         } catch (IllegalAccessException | RuntimeException var2) {
            broken = true;
            return null;
         }
      }
   }
}
