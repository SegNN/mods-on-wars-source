package com.flpv.client.kpk;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

final class TabletCaptionAtlas implements AutoCloseable {
   private static final AtomicInteger IDS = new AtomicInteger();
   private final int id = IDS.incrementAndGet();
   private final TabletLabelFont font;
   private final Map<Integer, TabletCaptionAtlas.Atlas> atlases = new HashMap<>();

   TabletCaptionAtlas() {
      try {
         try (InputStream var1 = Minecraft.getInstance().getResourceManager().open(new ResourceLocation("kpk", "font/minecraft_ten_two.ttf"))) {
            this.font = new TabletLabelFont(var1);
         }
      } catch (Exception var6) {
         throw new IllegalStateException("Cannot load supplied Cyrillic TTF", var6);
      }
   }

   TabletCaptionAtlas.Atlas get(int var1) {
      return this.atlases.computeIfAbsent(var1, var1x -> {
         TabletLabelFont.Raster var2 = this.font.rasterize(var1x);
         BufferedImage var3 = var2.image();
         NativeImage var4 = new NativeImage(var3.getWidth(), var3.getHeight(), false);

         for (int var5 = 0; var5 < var3.getHeight(); var5++) {
            for (int var6 = 0; var6 < var3.getWidth(); var6++) {
               int var7 = var3.getRGB(var6, var5);
               int var8 = var7 & -16711936 | var7 >>> 16 & 0xFF | (var7 & 0xFF) << 16;
               var4.setPixelRGBA(var6, var5, var8);
            }
         }

         DynamicTexture var9 = new DynamicTexture(var4);
         var9.setFilter(false, false);
         ResourceLocation var10 = new ResourceLocation("kpk", "native_captions/" + this.id + "/" + var1x);
         Minecraft.getInstance().getTextureManager().register(var10, var9);
         return new TabletCaptionAtlas.Atlas(var10, var2);
      });
   }

   @Override
   public void close() {
      this.atlases.values().forEach(var0 -> Minecraft.getInstance().getTextureManager().release(var0.texture()));
      this.atlases.clear();
   }

   record Atlas(ResourceLocation texture, TabletLabelFont.Raster raster) {
   }
}
