package com.flpv.client.render;

import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.mojang.blaze3d.shaders.Uniform;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;

public final class FLPVColorGradingManager {
   public static final ResourceLocation COLOR_GRADING_LOCATION = new ResourceLocation("shaders/post/flpv_color_grading.json");
   private static Field passesField = null;
   private static boolean passesFieldInitialized = false;
   private static boolean isEffectLoaded = false;
   private static long lastUniformUpdateTime = 0L;

   private FLPVColorGradingManager() {
   }

   public static void tickClient(Minecraft var0) {
      if (var0 == null || var0.level == null || var0.player == null) {
         isEffectLoaded = false;
      } else if (!FLPVColorGradingConfig.ENABLED) {
         if (isEffectLoaded && var0.gameRenderer != null) {
            try {
               var0.gameRenderer.shutdownEffect();
            } catch (Throwable var4) {
            }

            isEffectLoaded = false;
         }
      } else if (!(var0.screen instanceof ReforgerInventoryScreen)) {
         PostChain var1 = var0.gameRenderer != null ? var0.gameRenderer.currentEffect() : null;
         if (var1 == null) {
            loadColorGradingEffect(var0);
         } else {
            long var2 = System.currentTimeMillis();
            if (var2 - lastUniformUpdateTime > 200L) {
               lastUniformUpdateTime = var2;
               updateUniforms(var1);
            }
         }
      }
   }

   public static void loadColorGradingEffect(Minecraft var0) {
      if (var0 != null && var0.gameRenderer != null && var0.getResourceManager() != null) {
         try {
            var0.gameRenderer.loadEffect(COLOR_GRADING_LOCATION);
            isEffectLoaded = true;
            PostChain var1 = var0.gameRenderer.currentEffect();
            if (var1 != null) {
               updateUniforms(var1);
            }
         } catch (Throwable var2) {
            isEffectLoaded = false;
         }
      }
   }

   public static void updateUniforms(PostChain var0) {
      if (var0 != null) {
         try {
            if (!passesFieldInitialized) {
               passesFieldInitialized = true;

               for (Field var4 : PostChain.class.getDeclaredFields()) {
                  if (List.class.isAssignableFrom(var4.getType())) {
                     var4.setAccessible(true);

                     try {
                        if (var4.get(var0) instanceof List var6 && !var6.isEmpty() && var6.get(0) instanceof PostPass) {
                           passesField = var4;
                           break;
                        }
                     } catch (Throwable var7) {
                     }
                  }
               }
            }

            if (passesField != null) {
               List<PostPass> var9 = (List<PostPass>)passesField.get(var0);
               if (var9 != null) {
                  for (PostPass var11 : var9) {
                     EffectInstance var12 = var11.getEffect();
                     if (var12 != null) {
                        setUniform1f(var12, "Saturation", FLPVColorGradingConfig.SATURATION);
                        setUniform1f(var12, "Contrast", FLPVColorGradingConfig.CONTRAST);
                        setUniform1f(var12, "Brightness", FLPVColorGradingConfig.BRIGHTNESS);
                        setUniform3f(
                           var12,
                           "ShadowTint",
                           FLPVColorGradingConfig.SHADOW_TINT_R,
                           FLPVColorGradingConfig.SHADOW_TINT_G,
                           FLPVColorGradingConfig.SHADOW_TINT_B
                        );
                        setUniform3f(
                           var12,
                           "HighlightTint",
                           FLPVColorGradingConfig.HIGHLIGHT_TINT_R,
                           FLPVColorGradingConfig.HIGHLIGHT_TINT_G,
                           FLPVColorGradingConfig.HIGHLIGHT_TINT_B
                        );
                        setUniform1f(var12, "VignetteStrength", FLPVColorGradingConfig.VIGNETTE_STRENGTH);
                        setUniform1f(var12, "OliveShift", FLPVColorGradingConfig.OLIVE_SHIFT);
                        setUniform1f(var12, "SkyDesat", FLPVColorGradingConfig.SKY_DESAT);
                        setUniform1f(var12, "GrainStrength", FLPVColorGradingConfig.GRAIN_STRENGTH);
                     }
                  }
               }
            }
         } catch (Throwable var8) {
         }
      }
   }

   private static void setUniform1f(EffectInstance var0, String var1, float var2) {
      Uniform var3 = var0.getUniform(var1);
      if (var3 != null) {
         var3.set(var2);
      }
   }

   private static void setUniform3f(EffectInstance var0, String var1, float var2, float var3, float var4) {
      Uniform var5 = var0.getUniform(var1);
      if (var5 != null) {
         var5.set(var2, var3, var4);
      }
   }
}
