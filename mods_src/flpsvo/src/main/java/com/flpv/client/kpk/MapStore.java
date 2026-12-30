package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSettings;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.opengl.GL11;

final class MapStore {
   private static final ResourceLocation TEXTURE = new ResourceLocation("kpk", "map/atlas");
   private static final ResourceLocation DEFAULT_IMAGE = new ResourceLocation("kpk", "textures/map/default.png");
   private static final ResourceLocation DEFAULT_JSON = new ResourceLocation("kpk", "map/default.json");
   private static final int MAX_SIDE = 4096;
   private static MapStore.State state = MapStore.State.IDLE;
   private static CompletableFuture<MapStore.Loaded> pending;
   private static MapStore.Loaded filling;
   private static MapStore.Picture picture;
   private static int level;
   private static int row;
   private static final int STRIP = 8388608;
   private static MapSettings settings;
   private static String source = "";
   static Path testImage;
   static double[] testArea;
   private static int imageWidth = 1;
   private static int imageHeight = 1;
   private static int sampled;
   private static int asked = -1;
   private static final int SMOOTH = 0;
   private static final int HARD = 1;
   private static final int COPY = 2;
   private static final int MINIMAP = 3;
   private static final int LEVELS = 3;

   private MapStore() {
   }

   static MapStore.State state() {
      return state;
   }

   static MapSettings settings() {
      return settings;
   }

   static ResourceLocation texture() {
      sample(asked >= 0 ? asked : (Minecraft.getInstance().screen instanceof TabletScreen ? 1 : 3));
      asked = -1;
      return TEXTURE;
   }

   static String source() {
      return source;
   }

   static void applyServerCell(double var0) {
      boolean var2 = var0 < 0.0;
      double var3 = Math.abs(var0);
      if (var3 >= 50.0 && var3 <= 5000.0 && (var3 != MapSettings.serverCell || var2 != MapSettings.serverFit)) {
         MapSettings.serverCell = var3;
         MapSettings.serverFit = var2;
         if (settings != null) {
            settings = settings.withCell(var3, var2);
         }
      }
   }

   static int imageWidth() {
      return Math.max(1, imageWidth);
   }

   static int imageHeight() {
      return Math.max(1, imageHeight);
   }

   static void magnifyWithPixels(boolean var0) {
      asked = var0 ? 1 : 0;
   }

   static void still(boolean var0, boolean var1) {
      asked = var0 ? 1 : (var1 ? 2 : 0);
   }

   private static void sample(int var0) {
      if (state == MapStore.State.READY && var0 != sampled) {
         sampled = var0;
         AbstractTexture var1 = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
         if (var1 != null) {
            var1.bind();
            GL11.glTexParameteri(3553, 10240, var0 == 1 ? 9728 : 9729);
            GL11.glTexParameteri(3553, 10241, var0 == 2 ? 9984 : 9987);
            GL11.glTexParameterf(3553, 33082, var0 == 3 ? 1.0F : 0.0F);
         }
      }
   }

   private static Path[] userImages() {
      return new Path[]{
         FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("client_map.png"),
         directory().resolve("map.png"),
         FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("map.png")
      };
   }

   static Path directory() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("kpk").resolve("map");
   }

   static void tick() {
      if (state == MapStore.State.IDLE) {
         state = MapStore.State.LOADING;
         pending = CompletableFuture.supplyAsync(MapStore::load, Util.backgroundExecutor());
      }

      if (state == MapStore.State.LOADING && (filling != null || pending.isDone())) {
         try {
            if (filling == null) {
               filling = pending.join();
               imageWidth = filling.image().getWidth();
               imageHeight = filling.image().getHeight();
               row = 0;
               level = 0;
               picture = new MapStore.Picture();
               TextureUtil.prepareImage(picture.getId(), 3, imageWidth, imageHeight);
            }

            if (!fill()) {
               return;
            }

            picture.setFilter(true, true);
            sampled = 0;
            Minecraft.getInstance().getTextureManager().register(TEXTURE, picture);
            settings = filling.settings();
            source = filling.source();
            state = MapStore.State.READY;
         } catch (RuntimeException var1) {
            LogUtils.getLogger().error("KPK map failed to load", var1);
            if (filling != null) {
               filling.close();
            }

            if (picture != null) {
               picture.releaseId();
            }

            state = MapStore.State.FAILED;
         }

         filling = null;
         picture = null;
         pending = null;
      }
   }

   private static boolean fill() {
      picture.bind();
      int var0 = 8388608;

      while (var0 > 0) {
         NativeImage var1 = filling.levels()[level];
         int var2 = var1.getWidth();
         int var3 = Math.min(var1.getHeight() - row, Math.max(1, var0 / (var2 * 4)));
         var1.upload(level, 0, row, 0, row, var2, var3, true, false);
         var0 -= var3 * var2 * 4;
         row += var3;
         if (row >= var1.getHeight()) {
            var1.close();
            filling.levels()[level] = null;
            row = 0;
            if (++level > 3) {
               return true;
            }
         }
      }

      return false;
   }

   private static NativeImage[] smaller(NativeImage var0) {
      NativeImage[] var1 = new NativeImage[4];
      var1[0] = var0;

      for (int var2 = 1; var2 <= 3; var2++) {
         NativeImage var3 = var1[var2 - 1];
         NativeImage var4 = var1[var2] = new NativeImage(Math.max(1, var0.getWidth() >> var2), Math.max(1, var0.getHeight() >> var2), false);
         int var5 = var3.getWidth() - 1;
         int var6 = var3.getHeight() - 1;

         for (int var7 = 0; var7 < var4.getHeight(); var7++) {
            for (int var8 = 0; var8 < var4.getWidth(); var8++) {
               int var9 = Math.min(var5, var8 * 2);
               int var10 = Math.min(var5, var9 + 1);
               int var11 = Math.min(var6, var7 * 2);
               int var12 = Math.min(var6, var11 + 1);
               int var13 = var3.getPixelRGBA(var9, var11);
               int var14 = var3.getPixelRGBA(var10, var11);
               int var15 = var3.getPixelRGBA(var9, var12);
               int var16 = var3.getPixelRGBA(var10, var12);
               int var17 = (var13 & 16711935) + (var14 & 16711935) + (var15 & 16711935) + (var16 & 16711935) + 131074;
               int var18 = (var13 >>> 8 & 16711935) + (var14 >>> 8 & 16711935) + (var15 >>> 8 & 16711935) + (var16 >>> 8 & 16711935) + 131074;
               var4.setPixelRGBA(var8, var7, var17 >>> 2 & 16711935 | (var18 >>> 2 & 16711935) << 8);
            }
         }
      }

      return var1;
   }

   static void release() {
      MapFog.release();
      if (state == MapStore.State.READY) {
         Minecraft.getInstance().getTextureManager().release(TEXTURE);
      }

      if (filling != null) {
         filling.close();
         if (picture != null) {
            picture.releaseId();
         }
      } else if (pending != null && state == MapStore.State.LOADING) {
         pending.thenAccept(MapStore.Loaded::close);
      }

      filling = null;
      picture = null;
      pending = null;
      state = MapStore.State.IDLE;
      settings = null;
   }

   private static MapStore.Loaded load() {
      try {
         Path var0 = directory();
         if (testImage != null && Files.isRegularFile(testImage) && testArea != null) {
            MapStore.Loaded var25;
            try (InputStream var19 = Files.newInputStream(testImage)) {
               NativeImage var21 = toned(NativeImage.read(var19));
               JsonObject var23 = new JsonObject();
               var23.addProperty("minX", testArea[0]);
               var23.addProperty("minZ", testArea[1]);
               var23.addProperty("maxX", testArea[2]);
               var23.addProperty("maxZ", testArea[3]);
               var25 = new MapStore.Loaded(var21, MapSettings.parse(var23, var21.getWidth(), var21.getHeight()), "test");
            }

            return var25;
         } else {
            for (Path var4 : userImages()) {
               if (Files.isRegularFile(var4)) {
                  try {
                     MapStore.Loaded var7;
                     try (InputStream var5 = Files.newInputStream(var4)) {
                        NativeImage var6 = toned(NativeImage.read(var5));
                        var7 = new MapStore.Loaded(var6, userSettings(var0, var6, var4), var4.toString());
                     }

                     return var7;
                  } catch (RuntimeException | IOException var16) {
                     LogUtils.getLogger().warn("KPK ignores unreadable map {}", var4, var16);
                  }
               }
            }

            MapStore.Loaded var24;
            try (InputStream var18 = Minecraft.getInstance().getResourceManager().open(DEFAULT_IMAGE)) {
               NativeImage var20 = toned(NativeImage.read(var18));

               try (BufferedReader var22 = Minecraft.getInstance().getResourceManager().openAsReader(DEFAULT_JSON)) {
                  var24 = new MapStore.Loaded(
                     var20, MapSettings.parse(JsonParser.parseReader(var22).getAsJsonObject(), var20.getWidth(), var20.getHeight()), "default"
                  );
               }
            }

            return var24;
         }
      } catch (IOException var17) {
         throw new IllegalStateException(var17);
      }
   }

   private static MapSettings userSettings(Path var0, NativeImage var1, Path var2) {
      boolean var3 = var2.getFileName().toString().equals("client_map.png")
         || var2.getFileName().toString().equals("map.png") && var2.getParent().equals(FMLPaths.CONFIGDIR.get().resolve("flpv"));
      Path var4 = var0.resolve("map.json");
      if (!var3 && Files.isRegularFile(var4)) {
         try {
            MapSettings var7;
            try (BufferedReader var12 = Files.newBufferedReader(var4, StandardCharsets.UTF_8)) {
               JsonObject var13 = JsonParser.parseReader(var12).getAsJsonObject();
               var7 = MapSettings.parse(var13, var1.getWidth(), var1.getHeight());
            }

            return var7;
         } catch (RuntimeException | IOException var11) {
            LogUtils.getLogger().warn("KPK ignores unreadable {}", var4, var11);
         }
      }

      if (var3) {
         FLPVSettings var5 = FLPVClientData.settings();
         if (var5 != null && var5.width() > 1.0 && var5.height() > 1.0) {
            JsonObject var6 = new JsonObject();
            var6.addProperty("minX", var5.minX());
            var6.addProperty("minZ", var5.minZ());
            var6.addProperty("maxX", var5.maxX());
            var6.addProperty("maxZ", var5.maxZ());

            try {
               return MapSettings.parse(var6, var1.getWidth(), var1.getHeight());
            } catch (RuntimeException var9) {
               LogUtils.getLogger().warn("KPK cannot use the server map bounds", var9);
            }
         }
      }

      return MapSettings.centered(var1.getWidth(), var1.getHeight());
   }

   private static NativeImage toned(NativeImage var0) {
      NativeImage var1 = shrink(var0);

      for (int var2 = 0; var2 < var1.getHeight(); var2++) {
         for (int var3 = 0; var3 < var1.getWidth(); var3++) {
            int var4 = var1.getPixelRGBA(var3, var2);
            var1.setPixelRGBA(var3, var2, MapGrade.tone(var4 & 0xFF, var4 >> 8 & 0xFF, var4 >> 16 & 0xFF));
         }
      }

      return var1;
   }

   private static NativeImage shrink(NativeImage var0) {
      while (var0.getWidth() > 4096 || var0.getHeight() > 4096) {
         int var1 = Math.max(1, var0.getWidth() / 2);
         int var2 = Math.max(1, var0.getHeight() / 2);
         NativeImage var3 = new NativeImage(var1, var2, false);

         for (int var4 = 0; var4 < var2; var4++) {
            for (int var5 = 0; var5 < var1; var5++) {
               int var6 = 0;
               int var7 = 0;
               int var8 = 0;
               int var9 = 0;

               for (int var10 = 0; var10 < 2; var10++) {
                  for (int var11 = 0; var11 < 2; var11++) {
                     int var12 = var0.getPixelRGBA(Math.min(var0.getWidth() - 1, var5 * 2 + var11), Math.min(var0.getHeight() - 1, var4 * 2 + var10));
                     var6 += var12 & 0xFF;
                     var7 += var12 >> 8 & 0xFF;
                     var8 += var12 >> 16 & 0xFF;
                     var9 += var12 >>> 24;
                  }
               }

               var3.setPixelRGBA(var5, var4, var9 / 4 << 24 | var8 / 4 << 16 | var7 / 4 << 8 | var6 / 4);
            }
         }

         var0.close();
         var0 = var3;
      }

      return var0;
   }

   private record Loaded(NativeImage image, MapSettings settings, String source, NativeImage[] levels) {
      Loaded(NativeImage var1, MapSettings var2, String var3) {
         this(var1, var2, var3, MapStore.smaller(var1));
      }

      void close() {
         for (NativeImage var4 : this.levels) {
            if (var4 != null) {
               var4.close();
            }
         }
      }
   }

   private static final class Picture extends AbstractTexture {
      public void load(ResourceManager var1) {
      }
   }

   static enum State {
      IDLE,
      LOADING,
      READY,
      FAILED;
   }
}
