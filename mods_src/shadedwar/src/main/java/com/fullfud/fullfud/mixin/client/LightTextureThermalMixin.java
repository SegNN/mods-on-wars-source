package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.FpvThermalVision;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LightTexture.class})
public abstract class LightTextureThermalMixin {
   private static final float AMBIENT = 0.3F;
   private static final float HOT_FROM = 11.0F;
   private static final float HOT_AT = 15.0F;
   @Shadow
   @Final
   private DynamicTexture lightTexture;
   @Shadow
   @Final
   private NativeImage lightPixels;

   @Inject(
      method = {"updateLightTexture"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void fullfud$thermalLight(float partialTick, CallbackInfo ci) {
      if (FpvThermalVision.isActive()) {
         for (int sky = 0; sky < 16; sky++) {
            for (int block = 0; block < 16; block++) {
               float t = Mth.clamp((block - 11.0F) / 4.0F, 0.0F, 1.0F);
               float level = 0.3F + 0.7F * t * t * (3.0F - 2.0F * t);
               int v = (int)(level * 255.0F);
               this.lightPixels.setPixelRGBA(block, sky, 0xFF000000 | v << 16 | v << 8 | v);
            }
         }

         this.lightTexture.upload();
         ci.cancel();
      }
   }
}
