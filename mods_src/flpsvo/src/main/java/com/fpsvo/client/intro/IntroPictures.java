package com.fpsvo.client.intro;

import com.fpsvo.FPSVO;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

final class IntroPictures {
   private static final String DIR = "/assets/flpv/textures/gui/intro/";
   static final int W = 1920;
   static final int H = 1080;
   private static ExecutorService decoder;

   private IntroPictures() {
   }

   private static ExecutorService decoder() {
      if (decoder == null) {
         decoder = Executors.newSingleThreadExecutor(var0 -> {
            Thread var1 = new Thread(var0, "fpsvo-intro");
            var1.setDaemon(true);
            var1.setPriority(1);
            return var1;
         });
      }

      return decoder;
   }

   static IntroPictures.Picture[] of(boolean var0) {
      try {
         IntroPictures.Picture[] var9;
         try (InputStream var1 = IntroPictures.class.getResourceAsStream("/assets/flpv/textures/gui/intro/intro.json")) {
            JsonObject var2 = JsonParser.parseReader(new InputStreamReader(var1, StandardCharsets.UTF_8)).getAsJsonObject();
            IntroPictures.Picture[] var3 = new IntroPictures.Picture[6];

            for (int var4 = 0; var4 < var3.length; var4++) {
               String var5 = (var0 ? "nato_" : "rf_") + (var4 + 1);
               var3[var4] = new IntroPictures.Picture(var5, var2.getAsJsonObject(var5));
            }

            var9 = var3;
         }

         return var9;
      } catch (Throwable var8) {
         FPSVO.LOGGER.warn("fpsvo: the pictures of the newcomer's path were not found: {}", var8.toString());
         return new IntroPictures.Picture[0];
      }
   }

   private static DynamicTexture upload(ResourceLocation var0, NativeImage var1) {
      DynamicTexture var2 = new DynamicTexture(var1);
      Minecraft.getInstance().getTextureManager().register(var0, var2);
      var2.setFilter(true, false);
      var2.setPixels(null);
      RenderSystem.texParameter(3553, 10242, 33071);
      RenderSystem.texParameter(3553, 10243, 33071);
      return var2;
   }

   private static BufferedImage image(String var0) throws IOException {
      BufferedImage var2;
      try (InputStream var1 = IntroPictures.class.getResourceAsStream("/assets/flpv/textures/gui/intro/" + var0)) {
         if (var1 == null) {
            throw new FileNotFoundException(var0);
         }

         var2 = ImageIO.read(var1);
      }

      return var2;
   }

   private static NativeImage[] read(String var0) {
      try {
         ImageIO.setUseCache(false);
         BufferedImage var1 = image(var0 + "_men.jpg");
         BufferedImage var2 = image(var0 + "_mask.png");
         return new NativeImage[]{layer(image(var0 + ".jpg"), null), layer(var1, var2)};
      } catch (Throwable var3) {
         FPSVO.LOGGER.warn("fpsvo: the picture {} was not decoded: {}", var0, var3.toString());
         return null;
      }
   }

   private static NativeImage layer(BufferedImage var0, BufferedImage var1) {
      int var2 = var0.getWidth();
      int var3 = var0.getHeight();
      int[] var4 = new int[var2];
      int[] var5 = new int[var2];
      NativeImage var6 = new NativeImage(Format.RGBA, var2, var3, false);

      for (int var7 = 0; var7 < var3; var7++) {
         var0.getRGB(0, var7, var2, 1, var4, 0, var2);
         if (var1 != null) {
            var1.getRGB(0, var7, var2, 1, var5, 0, var2);
         }

         for (int var8 = 0; var8 < var2; var8++) {
            int var9 = var4[var8];
            var6.setPixelRGBA(var8, var7, (var1 == null ? 255 : var5[var8] & 0xFF) << 24 | (var9 & 0xFF) << 16 | var9 & 0xFF00 | var9 >> 16 & 0xFF);
         }
      }

      return var6;
   }

   static final class Picture {
      final ResourceLocation back;
      final ResourceLocation front;
      final float[] men = new float[4];
      final Map<String, float[]> marks = new HashMap<>();
      private final String file;
      private CompletableFuture<NativeImage[]> pending;
      private DynamicTexture backTex;
      private DynamicTexture frontTex;
      long readyAt;

      Picture(String var1, JsonObject var2) {
         this.file = var1;
         this.back = new ResourceLocation("fpsvo", "intro/" + var1);
         this.front = new ResourceLocation("fpsvo", "intro/" + var1 + "_men");
         JsonArray var3 = var2.getAsJsonArray("men");

         for (int var4 = 0; var4 < 4; var4++) {
            this.men[var4] = var3.get(var4).getAsFloat();
         }

         JsonObject var7 = var2.getAsJsonObject("marks");

         for (String var6 : var7.keySet()) {
            this.marks.put(var6, new float[]{var7.getAsJsonArray(var6).get(0).getAsFloat(), var7.getAsJsonArray(var6).get(1).getAsFloat()});
         }
      }

      void want() {
         if (this.backTex == null && this.pending == null) {
            this.pending = CompletableFuture.supplyAsync(() -> IntroPictures.read(this.file), IntroPictures.decoder());
         }
      }

      boolean ready() {
         if (this.backTex != null) {
            return true;
         } else if (this.pending != null && this.pending.isDone()) {
            NativeImage[] var1 = this.pending.getNow(null);
            if (var1 == null) {
               return false;
            } else {
               this.pending = null;
               this.backTex = IntroPictures.upload(this.back, var1[0]);
               this.frontTex = IntroPictures.upload(this.front, var1[1]);
               this.readyAt = Util.getMillis();
               return true;
            }
         } else {
            return false;
         }
      }

      void drop() {
         TextureManager var1 = Minecraft.getInstance().getTextureManager();
         if (this.backTex != null) {
            var1.release(this.back);
            var1.release(this.front);
         }

         this.backTex = this.frontTex = null;
         CompletableFuture<NativeImage[]> var2 = this.pending;
         this.pending = null;
         if (var2 != null) {
            var2.thenAccept(var0 -> {
               if (var0 != null) {
                  for (NativeImage var4 : var0) {
                     var4.close();
                  }
               }
            });
         }
      }
   }
}
