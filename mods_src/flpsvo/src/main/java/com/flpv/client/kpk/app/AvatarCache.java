package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class AvatarCache {
   private static final Map<String, ResourceLocation> TEX = new HashMap<>();
   private static final Set<String> PENDING = new HashSet<>();
   private static int ids;
   private static final ArrayDeque<int[]> QUEUE = new ArrayDeque<>();
   private static final Map<String, Long> ASKED = new HashMap<>();
   private static final Map<String, Integer> TRIES = new HashMap<>();
   private static long lastPump;
   private static ResourceLocation previewTex;

   private AvatarCache() {
   }

   public static ResourceLocation get(int var0, int var1, int var2) {
      if (var2 <= 0) {
         return null;
      } else {
         String var3 = var0 + ":" + var1 + ":" + var2;
         ResourceLocation var4 = TEX.get(var3);
         if (var4 != null) {
            return var4;
         } else {
            if (PENDING.add(var3)) {
               QUEUE.add(new int[]{var0, var1, var2});
            }

            return null;
         }
      }
   }

   public static void pump() {
      long var0 = System.currentTimeMillis();
      if (var0 - lastPump >= 150L) {
         lastPump = var0;

         for (int var2 = 0; var2 < 4 && !QUEUE.isEmpty(); var2++) {
            int[] var3 = QUEUE.poll();
            String var4 = var3[0] + ":" + var3[1] + ":" + var3[2];
            ASKED.put(var4, var0);
            AppsClient.send("msg", 22, var1 -> {
               var1.writeByte(var3[0]);
               var1.writeInt(var3[1]);
               var1.writeInt(var3[2]);
            });
         }

         for (Entry var7 : new ArrayList<>(ASKED.entrySet())) {
            if (var0 - (Long)var7.getValue() >= 6000L && !TEX.containsKey(var7.getKey())) {
               int var8 = TRIES.merge((String)var7.getKey(), 1, Integer::sum);
               ASKED.remove(var7.getKey());
               if (var8 <= 3) {
                  String[] var5 = ((String)var7.getKey()).split(":");
                  QUEUE.add(new int[]{Integer.parseInt(var5[0]), Integer.parseInt(var5[1]), Integer.parseInt(var5[2])});
               }
            }
         }
      }
   }

   static void put(int var0, int var1, int var2, byte[] var3) {
      String var4 = var0 + ":" + var1 + ":" + var2;

      try {
         BufferedImage var5 = ImageIO.read(new ByteArrayInputStream(var3));
         if (var5 == null || var5.getWidth() > 256 || var5.getHeight() > 256) {
            return;
         }

         NativeImage var6 = new NativeImage(var5.getWidth(), var5.getHeight(), false);

         for (int var7 = 0; var7 < var5.getHeight(); var7++) {
            for (int var8 = 0; var8 < var5.getWidth(); var8++) {
               int var9 = var5.getRGB(var8, var7);
               var6.setPixelRGBA(var8, var7, 0xFF000000 | (var9 & 0xFF) << 16 | var9 & 0xFF00 | var9 >> 16 & 0xFF);
            }
         }

         DynamicTexture var11 = new DynamicTexture(var6);
         var11.setFilter(true, false);
         ResourceLocation var12 = new ResourceLocation("flpv", "kpk_avatar/" + ++ids);
         String var13 = var0 + ":" + var1 + ":";
         TEX.entrySet().removeIf(var1x -> {
            if (!var1x.getKey().startsWith(var13)) {
               return false;
            } else {
               Minecraft.getInstance().getTextureManager().release(var1x.getValue());
               return true;
            }
         });
         Minecraft.getInstance().getTextureManager().register(var12, var11);
         var11.setPixels(null);
         TEX.put(var4, var12);
         ASKED.remove(var4);
      } catch (Exception var10) {
         FLPV.LOGGER.warn("Tablet: cannot decode an avatar: {}", var10.toString());
      }
   }

   public static ResourceLocation preview(byte[] var0) {
      try {
         BufferedImage var1 = ImageIO.read(new ByteArrayInputStream(var0));
         if (var1 == null) {
            return null;
         } else {
            NativeImage var2 = new NativeImage(var1.getWidth(), var1.getHeight(), false);

            for (int var3 = 0; var3 < var1.getHeight(); var3++) {
               for (int var4 = 0; var4 < var1.getWidth(); var4++) {
                  int var5 = var1.getRGB(var4, var3);
                  var2.setPixelRGBA(var4, var3, 0xFF000000 | (var5 & 0xFF) << 16 | var5 & 0xFF00 | var5 >> 16 & 0xFF);
               }
            }

            DynamicTexture var7 = new DynamicTexture(var2);
            var7.setFilter(true, false);
            if (previewTex != null) {
               Minecraft.getInstance().getTextureManager().release(previewTex);
            }

            previewTex = new ResourceLocation("flpv", "kpk_avatar/preview" + ++ids);
            Minecraft.getInstance().getTextureManager().register(previewTex, var7);
            return previewTex;
         }
      } catch (Exception var6) {
         return null;
      }
   }

   public static void clear() {
      if (previewTex != null) {
         Minecraft.getInstance().getTextureManager().release(previewTex);
         previewTex = null;
      }

      for (ResourceLocation var1 : TEX.values()) {
         Minecraft.getInstance().getTextureManager().release(var1);
      }

      TEX.clear();
      PENDING.clear();
      QUEUE.clear();
      ASKED.clear();
      TRIES.clear();
   }
}
