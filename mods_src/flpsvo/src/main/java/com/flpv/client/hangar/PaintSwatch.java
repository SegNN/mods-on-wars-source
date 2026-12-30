package com.flpv.client.hangar;

import com.flpv.FLPV;
import com.flpv.hangar.FLPVHangarCustom;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

final class PaintSwatch {
   static final int W = 32;
   static final int H = 16;
   private static final Map<String, ResourceLocation> DONE = new HashMap<>();
   private static final Set<String> ASKED = new HashSet<>();

   private PaintSwatch() {
   }

   static ResourceLocation of(String var0, String var1, List<FLPVHangarClient.Skin> var2) {
      ResourceLocation var3 = DONE.get(var0 + "|" + var1);
      if (var3 == null && ASKED.add(var0)) {
         String[] var4 = var2.stream().map(FLPVHangarClient.Skin::sub).toArray(String[]::new);
         Util.backgroundExecutor().execute(() -> cut(var0, var4));
      }

      return var3;
   }

   private static NativeImage read(String var0, String var1) {
      String var2 = FLPVHangarCustom.paintTexture(var0, var1);
      ResourceLocation var3 = var2 != null && !var2.isBlank() ? ResourceLocation.tryParse(var2) : null;
      if (var3 == null) {
         return null;
      } else {
         try {
            NativeImage var5;
            try (InputStream var4 = Minecraft.getInstance().getResourceManager().open(var3)) {
               var5 = NativeImage.read(var4);
            }

            return var5;
         } catch (Exception var9) {
            return null;
         }
      }
   }

   private static void cut(String var0, String[] var1) {
      int[] var2 = null;

      try {
         for (int var3 = 0; var3 < var1.length; var3++) {
            NativeImage var4 = read(var0, var1[var3]);
            if (var4 != null) {
               try {
                  if (var2 == null) {
                     NativeImage var5 = null;

                     for (int var6 = var3 + 1; var6 < var1.length && var5 == null; var6++) {
                        var5 = read(var0, var1[var6]);
                     }

                     try {
                        var2 = find(var4, var5);
                     } finally {
                        if (var5 != null) {
                           var5.close();
                        }
                     }
                  }

                  int var23 = var2[2];
                  int var24 = Math.min(var4.getWidth() - 1, var2[0] * var4.getWidth() / var2[3]);
                  int var7 = Math.min(var4.getHeight() - 1, var2[1] * var4.getHeight() / var2[4]);
                  NativeImage var8 = new NativeImage(32, 16, false);

                  for (int var9 = 0; var9 < 16; var9++) {
                     for (int var10 = 0; var10 < 32; var10++) {
                        int var11 = Math.min(var4.getWidth() - 1, var24 + var10 * var23 / 32);
                        int var12 = Math.min(var4.getHeight() - 1, var7 + var9 * var23 / 32);
                        var8.setPixelRGBA(var10, var9, var4.getPixelRGBA(var11, var12) | 0xFF000000);
                     }
                  }

                  String var25 = var0 + "|" + var1[var3];
                  Minecraft.getInstance().execute(() -> DONE.put(var25, Minecraft.getInstance().getTextureManager().register("flpv_paint", new DynamicTexture(var8))));
               } finally {
                  var4.close();
               }
            }
         }
      } catch (Throwable var22) {
         FLPV.LOGGER.warn("Hangar: no paint pictures for {}: {}", var0, var22.toString());
      }
   }

   private static int[] find(NativeImage var0, NativeImage var1) {
      int var2 = var0.getWidth();
      int var3 = var0.getHeight();
      int var4 = var2 >= 1024 ? 64 : 32;
      int var5 = var4 / 4;
      int var6 = var4 / 8;
      boolean var7 = var1 != null && var1.getWidth() == var2 && var1.getHeight() == var3;
      double var8 = -1.0E9;
      int[] var10 = new int[]{0, 0, var4, var2, var3};

      for (int var11 = 0; var11 + var4 / 2 <= var3; var11 += var5) {
         for (int var12 = 0; var12 + var4 <= var2; var12 += var5) {
            double var13 = 0.0;
            double var15 = 0.0;
            double var17 = 0.0;
            int var19 = 0;
            boolean var20 = false;

            for (int var21 = 0; var21 < var4 / 2 && !var20; var21 += var6) {
               int var22 = -1;

               for (int var23 = 0; var23 < var4; var23 += var6) {
                  int var24 = var0.getPixelRGBA(var12 + var23, var11 + var21);
                  if (var24 >>> 24 < 250) {
                     var20 = true;
                     break;
                  }

                  int var25 = luma(var24);
                  var17 += var25;
                  if (var22 >= 0) {
                     var15 += Math.abs(var25 - var22);
                  }

                  var22 = var25;
                  if (var7) {
                     var13 += apart(var24, var1.getPixelRGBA(var12 + var23, var11 + var21));
                  }

                  var19++;
               }
            }

            if (!var20 && var19 != 0) {
               var17 /= var19;
               double var27 = var13 / var19 * 2.0 - var15 / var19 - (var17 < 24.0 ? 60 : 0);
               if (var27 > var8) {
                  var8 = var27;
                  var10[0] = var12;
                  var10[1] = var11;
               }
            }
         }
      }

      return var10;
   }

   private static int luma(int var0) {
      return ((var0 & 0xFF) * 30 + (var0 >> 8 & 0xFF) * 59 + (var0 >> 16 & 0xFF) * 11) / 100;
   }

   private static int apart(int var0, int var1) {
      return Math.min(
         90,
         (Math.abs((var0 & 0xFF) - (var1 & 0xFF)) + Math.abs((var0 >> 8 & 0xFF) - (var1 >> 8 & 0xFF)) + Math.abs((var0 >> 16 & 0xFF) - (var1 >> 16 & 0xFF)))
            / 3
      );
   }
}
