package com.flpv.optics.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostPass;
import org.joml.Matrix4f;
import org.slf4j.Logger;

final class OpticPost {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static PostPass lens;
   private static PostPass copy;
   private static TextureTarget swap;
   private static boolean broken;

   private OpticPost() {
   }

   static boolean broken() {
      return broken;
   }

   static void release() {
      if (lens != null) {
         lens.close();
      }

      if (copy != null) {
         copy.close();
      }

      if (swap != null) {
         swap.destroyBuffers();
      }

      lens = null;
      copy = null;
      swap = null;
      broken = false;
   }

   static void apply(Minecraft var0, float var1, double var2, OpticPost.Look var4) {
      if (!broken && !(var4.strength() <= 0.001F)) {
         RenderTarget var5 = var0.getMainRenderTarget();

         try {
            ensure(var0, var5);
         } catch (RuntimeException | IOException var8) {
            LOGGER.error("The KPK lens shader could not be built; looking through optics goes on without it", var8);
            broken = true;
            release();
            broken = true;
            return;
         }

         EffectInstance var6 = lens.getEffect();
         var6.safeGetUniform("Seconds").set((float)var2);
         var6.safeGetUniform("Strength").set(var4.strength());
         var6.safeGetUniform("Centre").set(var4.centreX(), var4.centreY());
         var6.safeGetUniform("Radius").set(var4.radius());
         var6.safeGetUniform("Aberration").set(var4.aberration());
         var6.safeGetUniform("Sharpen").set(var4.sharpen());
         var6.safeGetUniform("Bloom").set(var4.bloom());
         var6.safeGetUniform("Shade").set(var4.shade());
         var6.safeGetUniform("Grain").set(var4.grain());
         var6.safeGetUniform("Focus").set(var4.focus());
         var6.safeGetUniform("Saturation").set(var4.saturation());
         var6.safeGetUniform("Contrast").set(var4.contrast());
         AbstractUniform var7 = var6.safeGetUniform("Tint");
         var7.set(var4.red(), var4.green(), var4.blue());
         RenderSystem.disableBlend();
         RenderSystem.disableDepthTest();
         RenderSystem.resetTextureMatrix();
         lens.process(var1);
         copy.process(var1);
         var5.bindWrite(true);
      }
   }

   private static void ensure(Minecraft var0, RenderTarget var1) throws IOException {
      if (swap == null) {
         swap = new TextureTarget(var1.width, var1.height, false, Minecraft.ON_OSX);
         swap.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (swap.width != var1.width || swap.height != var1.height) {
         swap.resize(var1.width, var1.height, Minecraft.ON_OSX);
      }

      if (lens == null) {
         lens = new PostPass(var0.getResourceManager(), "kpk:optics", var1, swap);
         copy = new PostPass(var0.getResourceManager(), "blit", swap, var1);
      }

      Matrix4f var2 = new Matrix4f().setOrtho(0.0F, var1.width, 0.0F, var1.height, 0.1F, 1000.0F);
      lens.setOrthoMatrix(var2);
      copy.setOrthoMatrix(var2);
   }

   record Look(
      float strength,
      float aberration,
      float sharpen,
      float bloom,
      float shade,
      float grain,
      float focus,
      float saturation,
      float contrast,
      float red,
      float green,
      float blue,
      float centreX,
      float centreY,
      float radius
   ) {
   }
}
