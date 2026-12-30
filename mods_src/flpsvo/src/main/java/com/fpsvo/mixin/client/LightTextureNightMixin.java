package com.fpsvo.mixin.client;

import com.flpv.client.atmo.FLPVShaderPack;
import com.mojang.blaze3d.platform.NativeImage;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LightTexture.class})
public class LightTextureNightMixin {
   @Unique
   private static Field fpsvo$pixels;
   @Unique
   private static Field fpsvo$texture;
   @Unique
   private static Field fpsvo$dirty;
   @Unique
   private boolean fpsvo$updating;

   @Inject(
      method = {"updateLightTexture(F)V", "m_109881_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void fpsvo$head(float var1, CallbackInfo var2) {
      try {
         if (fpsvo$dirty == null) {
            fpsvo$dirty = ObfuscationReflectionHelper.findField(LightTexture.class, "f_109873_");
         }

         this.fpsvo$updating = fpsvo$dirty.getBoolean(this) && Minecraft.getInstance().level != null;
      } catch (Throwable var4) {
         this.fpsvo$updating = false;
      }
   }

   @Inject(
      method = {"updateLightTexture(F)V", "m_109881_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void fpsvo$tail(float var1, CallbackInfo var2) {
      if (this.fpsvo$updating) {
         this.fpsvo$updating = false;
         Minecraft var3 = Minecraft.getInstance();
         if (var3.level != null && var3.player != null && !FLPVShaderPack.running()) {
            if (var3.level.dimensionType().hasSkyLight()) {
               try {
                  if (fpsvo$pixels == null) {
                     fpsvo$pixels = ObfuscationReflectionHelper.findField(LightTexture.class, "f_109871_");
                     fpsvo$texture = ObfuscationReflectionHelper.findField(LightTexture.class, "f_109870_");
                  }

                  NativeImage var4 = (NativeImage)fpsvo$pixels.get(this);
                  DynamicTexture var5 = (DynamicTexture)fpsvo$texture.get(this);
                  if (var4 == null || var5 == null) {
                     return;
                  }

                  float var6 = Math.max(0.0F, Math.min(1.0F, (0.85F - var3.level.getSkyDarken(var1)) / 0.6F));
                  if (var3.player.hasEffect(MobEffects.NIGHT_VISION)) {
                     var6 = 0.0F;
                  }

                  for (int var7 = 0; var7 < 16; var7++) {
                     for (int var8 = 0; var8 < 16; var8++) {
                        float var9 = var8 / 15.0F;
                        float var10 = 0.6F * var6 * (var7 / 15.0F) * (1.0F - var9);
                        float var11 = var7 == 0 ? 0.12F * (1.0F - var9) : 0.0F;
                        if (!(var10 <= 0.001F) || !(var11 <= 0.001F)) {
                           int var12 = var4.getPixelRGBA(var8, var7);
                           float var13 = (var12 & 0xFF) / 255.0F;
                           float var14 = (var12 >> 8 & 0xFF) / 255.0F;
                           float var15 = (var12 >> 16 & 0xFF) / 255.0F;
                           float var16 = 0.2126F * var13 + 0.7152F * var14 + 0.0722F * var15;
                           var13 += (var16 * 0.86F - var13) * var10;
                           var14 += (var16 * 0.97F - var14) * var10;
                           var15 += (Math.min(1.0F, var16 * 1.22F) - var15) * var10;
                           if (var11 > 0.0F) {
                              var13 *= 1.0F - var11;
                              var14 *= 1.0F - var11 * 0.9F;
                              var15 *= 1.0F - var11 * 0.6F;
                           }

                           var4.setPixelRGBA(var8, var7, var12 & 0xFF000000 | to(var15) << 16 | to(var14) << 8 | to(var13));
                        }
                     }
                  }

                  var5.upload();
               } catch (Throwable var17) {
               }
            }
         }
      }
   }

   @Unique
   private static int to(float var0) {
      return Math.max(0, Math.min(255, Math.round(var0 * 255.0F)));
   }
}
