package com.fpsvo.client.intro;

import com.fpsvo.FPSVO;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class IntroUi {
   private static final Map<Long, IntroUi.Corner> CORNERS = new HashMap<>();
   private static final Map<Object, float[]> HOVER = new WeakHashMap<>();

   private IntroUi() {
   }

   public static void box(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      double var9 = Minecraft.getInstance().getWindow().getGuiScale();
      int var11 = (int)Math.round(var1 * var9);
      int var12 = (int)Math.round(var2 * var9);
      int var13 = (int)Math.round(var3 * var9);
      int var14 = (int)Math.round(var4 * var9);
      if (var13 >= 2 && var14 >= 2) {
         int var15 = (int)Math.round(var5 * var9);
         int var16 = var6 <= 0.0F ? 0 : (int)Math.round(var6 * var9);
         var0.pose().pushPose();
         var0.pose().scale((float)(1.0 / var9), (float)(1.0 / var9), 1.0F);
         boxPx(var0, var11, var12, var13, var14, var15, var16, var7, var8);
         var0.pose().popPose();
      }
   }

   public static void boxPx(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      if (var3 >= 2 && var4 >= 2) {
         int var9 = Math.max(1, Math.min(Math.min(var3, var4) / 2, var5));
         int var10 = var6 <= 0 ? 0 : Math.max(1, Math.min(var9, var6));
         boolean var11 = var8 >>> 24 != 0;
         boolean var12 = var10 > 0 && var7 >>> 24 != 0;
         IntroUi.Corner var13 = corner(var9, var10);
         if (var12) {
            var0.fill(var1 + var9, var2, var1 + var3 - var9, var2 + var10, var7);
            var0.fill(var1 + var9, var2 + var4 - var10, var1 + var3 - var9, var2 + var4, var7);
            var0.fill(var1, var2 + var9, var1 + var10, var2 + var4 - var9, var7);
            var0.fill(var1 + var3 - var10, var2 + var9, var1 + var3, var2 + var4 - var9, var7);
         }

         if (var11) {
            var0.fill(var1 + var10, var2 + var9, var1 + var3 - var10, var2 + var4 - var9, var8);
            var0.fill(var1 + var9, var2 + var10, var1 + var3 - var9, var2 + var9, var8);
            var0.fill(var1 + var9, var2 + var4 - var9, var1 + var3 - var9, var2 + var4 - var10, var8);
         }

         if (var13 != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (var12) {
               corners(var0, var13.ring, var1, var2, var3, var4, var9, var7);
            }

            if (var11) {
               corners(var0, var13.fill, var1, var2, var3, var4, var9, var8);
            }

            var0.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   public static void pill(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      box(var0, var1, var2, var3, var4, var4 / 2.0F, var5, var6, var7);
   }

   public static void frame(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      double var9 = Minecraft.getInstance().getWindow().getGuiScale();
      int var11 = (int)Math.round(var1 * var9);
      int var12 = (int)Math.round(var2 * var9);
      int var13 = (int)Math.round(var3 * var9);
      int var14 = (int)Math.round(var4 * var9);
      if (var13 >= 2 && var14 >= 2) {
         int var15 = Math.max(1, Math.min(Math.min(var13, var14) / 2, (int)Math.round(var5 * var9)));
         IntroUi.Corner var16 = corner(var15, var6 <= 0.0F ? 0 : Math.max(1, Math.min(var15, (int)Math.round(var6 * var9))));
         if (var16 != null) {
            var0.pose().pushPose();
            var0.pose().scale((float)(1.0 / var9), (float)(1.0 / var9), 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            corners(var0, var16.out, var11, var12, var13, var14, var15, var8);
            var0.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            var0.pose().popPose();
         }

         box(var0, var1, var2, var3, var4, var5, var6, var7, 0);
      }
   }

   public static float hover(Object var0, boolean var1) {
      long var2 = Util.getMillis();
      float[] var4 = HOVER.computeIfAbsent(var0, var2x -> new float[]{0.0F, (float)var2});
      float var5 = Math.min(0.1F, (float)(var2 - (long)var4[1]) / 1000.0F);
      var4[1] = (float)var2;
      var4[0] = var1 ? Math.min(1.0F, var4[0] + var5 * 9.0F) : Math.max(0.0F, var4[0] - var5 * 6.0F);
      return var4[0] * var4[0] * (3.0F - 2.0F * var4[0]);
   }

   public static int mix(int var0, int var1, float var2) {
      int var3 = var0 >>> 24;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >>> 24;
      int var8 = var1 >> 16 & 0xFF;
      int var9 = var1 >> 8 & 0xFF;
      int var10 = var1 & 0xFF;
      return Math.round(var3 + (var7 - var3) * var2) << 24
         | Math.round(var4 + (var8 - var4) * var2) << 16
         | Math.round(var5 + (var9 - var5) * var2) << 8
         | Math.round(var6 + (var10 - var6) * var2);
   }

   private static void corners(GuiGraphics var0, ResourceLocation var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      var0.setColor((var7 >> 16 & 0xFF) / 255.0F, (var7 >> 8 & 0xFF) / 255.0F, (var7 & 0xFF) / 255.0F, (var7 >>> 24) / 255.0F);
      var0.blit(var1, var2, var3, var6, var6, 0.0F, 0.0F, var6, var6, var6, var6);
      var0.blit(var1, var2 + var4 - var6, var3, var6, var6, var6, 0.0F, -var6, var6, var6, var6);
      var0.blit(var1, var2, var3 + var5 - var6, var6, var6, 0.0F, var6, var6, -var6, var6, var6);
      var0.blit(var1, var2 + var4 - var6, var3 + var5 - var6, var6, var6, var6, var6, -var6, -var6, var6, var6);
   }

   private static IntroUi.Corner corner(int var0, int var1) {
      long var2 = (long)var0 << 32 | var1;
      IntroUi.Corner var4 = CORNERS.get(var2);
      if (var4 != null) {
         return var4;
      } else {
         try {
            NativeImage var5 = new NativeImage(Format.RGBA, var0, var0, false);
            NativeImage var6 = new NativeImage(Format.RGBA, var0, var0, false);
            NativeImage var7 = new NativeImage(Format.RGBA, var0, var0, false);
            float var8 = var0 - var1;

            for (int var9 = 0; var9 < var0; var9++) {
               for (int var10 = 0; var10 < var0; var10++) {
                  float var11 = 0.0F;
                  float var12 = 0.0F;

                  for (int var13 = 0; var13 < 4; var13++) {
                     for (int var14 = 0; var14 < 4; var14++) {
                        float var15 = var10 + (var14 + 0.5F) / 4.0F;
                        float var16 = var9 + (var13 + 0.5F) / 4.0F;
                        float var17 = var0 - var15;
                        float var18 = var0 - var16;
                        float var19 = var17 * var17 + var18 * var18;
                        if (var19 <= var0 * var0) {
                           var11++;
                        }

                        if (var8 > 0.0F ? var19 <= var8 * var8 : var15 >= var1 && var16 >= var1) {
                           var12++;
                        }
                     }
                  }

                  var11 /= 16.0F;
                  var12 /= 16.0F;
                  var5.setPixelRGBA(var10, var9, Math.round(Math.max(0.0F, var11 - var12) * 255.0F) << 24 | 16777215);
                  var6.setPixelRGBA(var10, var9, Math.round(var12 * 255.0F) << 24 | 16777215);
                  var7.setPixelRGBA(var10, var9, Math.round((1.0F - var11) * 255.0F) << 24 | 16777215);
               }
            }

            ResourceLocation var22 = new ResourceLocation("fpsvo", "intro/corner_ring_" + var0 + "_" + var1);
            ResourceLocation var23 = new ResourceLocation("fpsvo", "intro/corner_fill_" + var0 + "_" + var1);
            Minecraft.getInstance().getTextureManager().register(var22, new DynamicTexture(var5));
            Minecraft.getInstance().getTextureManager().register(var23, new DynamicTexture(var6));
            ResourceLocation var25 = new ResourceLocation("fpsvo", "intro/corner_out_" + var0 + "_" + var1);
            Minecraft.getInstance().getTextureManager().register(var25, new DynamicTexture(var7));
            var4 = new IntroUi.Corner(var22, var23, var25);
         } catch (Throwable var20) {
            FPSVO.LOGGER.debug("intro corner not made", var20);
            var4 = null;
         }

         if (var4 != null) {
            CORNERS.put(var2, var4);
         }

         return var4;
      }
   }

   private record Corner(ResourceLocation ring, ResourceLocation fill, ResourceLocation out) {
   }
}
