package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.economy.FLPVUnitPerks;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

final class MapFog {
   static final int TEXEL = 16;
   static final int HALF = 512;
   static final int SIZE = 1024;
   private static final ResourceLocation TEXTURE = new ResourceLocation("kpk", "map/fog");
   private static final float FEATHER = 28.0F;
   private static final long SAVE_EVERY_MS = 60000L;
   private static final long REBUILD_EVERY_MS = 200L;
   static Boolean testHide;
   private static byte[] explored;
   private static String key = "";
   private static boolean dirty;
   private static int version;
   private static long lastSave;
   private static double lastX = Double.NaN;
   private static double lastZ = Double.NaN;
   private static DynamicTexture texture;
   private static NativeImage image;
   private static int tx0;
   private static int tz0;
   private static int tw;
   private static int th;
   private static int textureVersion = -1;
   private static long builtAt;
   private static volatile CompletableFuture<Void> saving;
   private static final Object SAVE_LOCK = new Object();
   private static final int FINE = 2;
   private static final int TILE = 64;
   private static final int DARK = -15987184;
   private static final int EDGE = -7504025;
   private static int tilesX;
   private static int tilesZ;
   private static short[][] edges;
   private static int changedX0 = 1024;
   private static int changedZ0 = 1024;
   private static int changedX1 = -1;
   private static int changedZ1 = -1;
   private static final boolean[] bare = new boolean[4225];
   private static short[] found = new short[2048];
   private static float[] lines = new float[4096];

   private MapFog() {
   }

   static boolean hides() {
      if (testHide != null) {
         return testHide;
      } else {
         LocalPlayer var0 = Minecraft.getInstance().player;
         return var0 != null && !var0.hasPermissions(2);
      }
   }

   static void tick(Minecraft var0) {
      if (var0.level != null && var0.player != null) {
         if (var0.level.dimension() == Level.OVERWORLD && var0.player.tickCount % 10 == 0) {
            ensureLoaded(var0);
            long var1 = System.currentTimeMillis();
            if (dirty && var1 - lastSave > 60000L) {
               saveAsync();
            }

            double var3 = var0.player.getX();
            double var5 = var0.player.getZ();
            if (!(Math.abs(var3 - lastX) < 6.0) || !(Math.abs(var5 - lastZ) < 6.0)) {
               lastX = var3;
               lastZ = var5;
               reveal(var3, var5, FLPVUnitPerks.exploreRadius(var0.options.getEffectiveRenderDistance(), FLPVClientData.getPlayerUnit(var0.player.getUUID())));
            }
         }
      }
   }

   static void open(Minecraft var0, double var1, double var3, int var5) {
      ensureLoaded(var0);
      reveal(var1, var3, var5);
   }

   static void reveal(double var0, double var2, int var4) {
      if (explored == null) {
         explored = new byte[1048576];
      }

      int var5 = Math.floorDiv((int)Math.floor(var0), 16) + 512;
      int var6 = Math.floorDiv((int)Math.floor(var2), 16) + 512;
      int var7 = var4 / 16 + 2;
      int var8 = version;

      for (int var9 = -var7; var9 <= var7; var9++) {
         int var10 = var6 + var9;
         if (var10 >= 0 && var10 < 1024) {
            for (int var11 = -var7; var11 <= var7; var11++) {
               int var12 = var5 + var11;
               if (var12 >= 0 && var12 < 1024) {
                  double var13 = (var12 - 512) * 16.0 + 8.0;
                  double var15 = (var10 - 512) * 16.0 + 8.0;
                  double var17 = Math.sqrt((var13 - var0) * (var13 - var0) + (var15 - var2) * (var15 - var2));
                  int var19 = Math.round(Mth.clamp((float)((var4 - var17) / 28.0), 0.0F, 1.0F) * 255.0F);
                  int var20 = var10 * 1024 + var12;
                  if (var19 > (explored[var20] & 255)) {
                     explored[var20] = (byte)var19;
                     dirty = true;
                     version++;
                  }
               }
            }
         }
      }

      if (version != var8) {
         changed(var5 - var7, var6 - var7, var5 + var7, var6 + var7);
      }
   }

   static float coverage(double var0, double var2, double var4, double var6) {
      if (explored == null) {
         return 0.0F;
      } else {
         int var8 = clampTexel(Math.floorDiv((int)Math.floor(var0), 16) + 512);
         int var9 = clampTexel(Math.floorDiv((int)Math.floor(var4), 16) + 512);
         int var10 = clampTexel(Math.floorDiv((int)Math.floor(var2), 16) + 512);
         int var11 = clampTexel(Math.floorDiv((int)Math.floor(var6), 16) + 512);
         int var12 = Math.max(1, (var9 - var8) / 16);
         int var13 = Math.max(1, (var11 - var10) / 16);
         long var14 = 0L;
         int var16 = 0;

         for (int var17 = var10; var17 <= var11; var17 += var13) {
            for (int var18 = var8; var18 <= var9; var18 += var12) {
               var14 += explored[var17 * 1024 + var18] & 255;
               var16++;
            }
         }

         return var16 == 0 ? 0.0F : (float)var14 / (255.0F * var16);
      }
   }

   private static int clampTexel(int var0) {
      return Math.max(0, Math.min(1023, var0));
   }

   private static String keyOf(Minecraft var0) {
      ServerData var1 = var0.getCurrentServer();
      String var2 = var1 != null ? var1.ip : "single";
      return var2.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
   }

   private static Path file(String var0) {
      return MapStore.directory().resolve("fog_" + var0 + ".bin");
   }

   private static void ensureLoaded(Minecraft var0) {
      String var1 = keyOf(var0);
      if (!var1.equals(key) || explored == null) {
         if (explored != null && dirty) {
            saveAsync();
         }

         key = var1;
         explored = new byte[1048576];
         dirty = false;
         lastZ = Double.NaN;
         lastX = Double.NaN;
         version++;
         changed(0, 0, 1024, 1024);
         Path var2 = file(key);
         CompletableFuture var3 = saving;
         if (var3 != null) {
            try {
               var3.get(3L, TimeUnit.SECONDS);
            } catch (Exception var8) {
               LogUtils.getLogger().warn("KPK waits for the map fog", var8);
            }
         }

         if (Files.isRegularFile(var2)) {
            try {
               try (DataInputStream var4 = new DataInputStream(new InflaterInputStream(Files.newInputStream(var2)))) {
                  if (var4.readInt() == 1177632335 && var4.readInt() == 1024) {
                     var4.readFully(explored);
                     return;
                  }
               }
            } catch (RuntimeException | IOException var10) {
               LogUtils.getLogger().warn("KPK ignores unreadable map fog {}", var2, var10);
               explored = new byte[1048576];
            }
         }
      }
   }

   private static void saveAsync() {
      if (explored != null && !key.isEmpty()) {
         dirty = false;
         lastSave = System.currentTimeMillis();
         Path var0 = file(key);
         byte[] var1 = (byte[])explored.clone();
         saving = CompletableFuture.runAsync(() -> write(var0, var1), Util.ioPool());
      }
   }

   private static void write(Path var0, byte[] var1) {
      synchronized (SAVE_LOCK) {
         try {
            Files.createDirectories(var0.getParent());
            Path var3 = var0.resolveSibling(var0.getFileName() + ".tmp");

            try (DataOutputStream var4 = new DataOutputStream(new DeflaterOutputStream(Files.newOutputStream(var3)))) {
               var4.writeInt(1177632335);
               var4.writeInt(1024);
               var4.write(var1);
            }

            Files.move(var3, var0, StandardCopyOption.REPLACE_EXISTING);
         } catch (RuntimeException | IOException var10) {
            LogUtils.getLogger().warn("KPK cannot save the map fog {}", var0, var10);
         }
      }
   }

   static void leave() {
      if (explored != null && dirty) {
         saveAsync();
      }

      explored = null;
      key = "";
      dirty = false;
      lastZ = Double.NaN;
      lastX = Double.NaN;
   }

   static void release() {
      if (explored != null && dirty) {
         saveAsync();
      }

      if (texture != null) {
         Minecraft.getInstance().getTextureManager().release(TEXTURE);
      }

      texture = null;
      image = null;
      edges = null;
      textureVersion = -1;
   }

   private static void changed(int var0, int var1, int var2, int var3) {
      changedX0 = Math.min(changedX0, var0);
      changedZ0 = Math.min(changedZ0, var1);
      changedX1 = Math.max(changedX1, var2);
      changedZ1 = Math.max(changedZ1, var3);
   }

   static void draw(MapGfx var0, MapSettings var1, double var2, double var4, double var6, double var8, float var10, float var11, float var12, float var13) {
      ensureTexture(var1);
      if (texture != null) {
         double var14 = (tx0 - 512) * 16.0;
         double var16 = (tz0 - 512) * 16.0;
         double var18 = tw * 16.0;
         double var20 = th * 16.0;
         var0.texture(
            TEXTURE,
            var10,
            var11,
            var12,
            var13,
            (float)((var2 - var14) / var18),
            (float)((var4 - var16) / var20),
            (float)((var6 - var14) / var18),
            (float)((var8 - var16) / var20),
            -1
         );
         double var22 = 8.0;
         double var24 = (var12 - var10) / (var6 - var2) * var22;
         double var26 = (var13 - var11) / (var8 - var4) * var22;
         double var28 = var10 - (var2 - var14) / var22 * var24;
         double var30 = var11 - (var4 - var16) / var22 * var26;
         int var32 = Minecraft.getInstance().getWindow().getHeight() >= 1000 ? 2 : 1;
         int var33 = var32 / 2;
         int var34 = 0;
         int var35 = tileOf((var10 - var28) / var24, tilesX);
         int var36 = tileOf((var12 - var28) / var24, tilesX);
         int var37 = tileOf((var11 - var30) / var26, tilesZ);
         int var38 = tileOf((var13 - var30) / var26, tilesZ);

         for (int var39 = var37; var39 <= var38; var39++) {
            for (int var40 = var35; var40 <= var36; var40++) {
               short[] var41 = edges[var39 * tilesX + var40];
               if (var41 != null) {
                  if (var34 + var41.length > lines.length) {
                     lines = Arrays.copyOf(lines, Math.max(lines.length * 2, var34 + var41.length));
                  }

                  for (byte var42 = 0; var42 < var41.length; var42 += 4) {
                     float var43 = Math.max(var10, (float)(Math.round(var28 + var41[var42] * var24) - var33));
                     float var44 = Math.max(var11, (float)(Math.round(var30 + var41[var42 + 1] * var26) - var33));
                     float var45 = Math.min(var12, (float)(Math.round(var28 + var41[var42 + 2] * var24) - var33 + var32));
                     float var46 = Math.min(var13, (float)(Math.round(var30 + var41[var42 + 3] * var26) - var33 + var32));
                     if (!(var45 <= var43) && !(var46 <= var44)) {
                        lines[var34++] = var43;
                        lines[var34++] = var44;
                        lines[var34++] = var45;
                        lines[var34++] = var46;
                     }
                  }
               }
            }
         }

         var0.rects(lines, var34 / 4, -7504025);
      }
   }

   private static int tileOf(double var0, int var2) {
      return Math.max(0, Math.min(var2 - 1, (int)Math.floor(var0 / 64.0)));
   }

   private static void ensureTexture(MapSettings var0) {
      int var1 = clampTexel(Math.floorDiv((int)Math.floor(var0.minX()), 16) + 512);
      int var2 = clampTexel(Math.floorDiv((int)Math.floor(var0.minZ()), 16) + 512);
      int var3 = Math.min(1024, Math.floorDiv((int)Math.ceil(var0.maxX()) + 16 - 1, 16) + 512);
      int var4 = Math.min(1024, Math.floorDiv((int)Math.ceil(var0.maxZ()) + 16 - 1, 16) + 512);
      if (var3 - var1 >= 2 && var4 - var2 >= 2) {
         if (texture == null || var1 != tx0 || var2 != tz0 || var3 - var1 != tw || var4 - var2 != th) {
            if (texture != null) {
               Minecraft.getInstance().getTextureManager().release(TEXTURE);
            }

            tx0 = var1;
            tz0 = var2;
            tw = var3 - var1;
            th = var4 - var2;
            texture = new DynamicTexture(tw * 2, th * 2, false);
            image = texture.getPixels();
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
            tilesX = (tw * 2 + 64 - 1) / 64;
            tilesZ = (th * 2 + 64 - 1) / 64;
            edges = new short[tilesX * tilesZ][];
            changed(0, 0, 1024, 1024);
            textureVersion = -1;
         }

         long var5 = System.currentTimeMillis();
         if (textureVersion != version && (textureVersion < 0 || var5 - builtAt >= 200L)) {
            textureVersion = version;
            builtAt = var5;
            rebuild();
         }
      }
   }

   private static void rebuild() {
      byte var0 = 32;
      int var1 = Math.max(0, Math.floorDiv(changedX0 - 1 - tx0, var0));
      int var2 = Math.min(tilesX - 1, Math.floorDiv(changedX1 + 2 - tx0, var0));
      int var3 = Math.max(0, Math.floorDiv(changedZ0 - 1 - tz0, var0));
      int var4 = Math.min(tilesZ - 1, Math.floorDiv(changedZ1 + 2 - tz0, var0));
      changedZ0 = 1024;
      changedX0 = 1024;
      changedZ1 = -1;
      changedX1 = -1;
      if (var2 >= var1 && var4 >= var3) {
         for (int var5 = var3; var5 <= var4; var5++) {
            for (int var6 = var1; var6 <= var2; var6++) {
               tile(var6, var5);
            }
         }

         int var7 = var1 * 64;
         int var8 = var3 * 64;
         texture.bind();
         image.upload(
            0, var7, var8, var7, var8, Math.min(tw * 2, (var2 + 1) * 64) - var7, Math.min(th * 2, (var4 + 1) * 64) - var8, false, true, false, false
         );
      }
   }

   private static void tile(int var0, int var1) {
      byte var2 = 65;
      int var3 = var0 * 64 - 1;
      int var4 = var1 * 64 - 1;
      int var5 = Math.min(64, tw * 2 - var0 * 64);
      int var6 = Math.min(64, th * 2 - var1 * 64);
      int var7 = 0;
      boolean var8 = blank(var0, var1);
      if (!var8) {
         for (int var9 = 0; var9 <= var6; var9++) {
            for (int var10 = 0; var10 <= var5; var10++) {
               bare[var9 * var2 + var10] = seen(var3 + var10, var4 + var9);
            }
         }
      }

      for (int var12 = 1; var12 <= var6; var12++) {
         for (int var15 = 1; var15 <= var5; var15++) {
            image.setPixelRGBA(var3 + var15, var4 + var12, !var8 && bare[var12 * var2 + var15] ? 0 : -15987184);
         }
      }

      if (!var8) {
         for (int var13 = 1; var13 <= var6; var13++) {
            for (int var16 = 1; var16 <= var5; var16++) {
               if (bare[var13 * var2 + var16] != bare[(var13 - 1) * var2 + var16]) {
                  int var11 = var16;

                  while (var16 < var5 && bare[var13 * var2 + var16 + 1] != bare[(var13 - 1) * var2 + var16 + 1]) {
                     var16++;
                  }

                  var7 = piece(var7, var3 + var11, var4 + var13, var3 + var16 + 1, var4 + var13);
               }
            }
         }

         for (int var14 = 1; var14 <= var5; var14++) {
            for (int var17 = 1; var17 <= var6; var17++) {
               if (bare[var17 * var2 + var14] != bare[var17 * var2 + var14 - 1]) {
                  int var18 = var17;

                  while (var17 < var6 && bare[(var17 + 1) * var2 + var14] != bare[(var17 + 1) * var2 + var14 - 1]) {
                     var17++;
                  }

                  var7 = piece(var7, var3 + var14, var4 + var18, var3 + var14, var4 + var17 + 1);
               }
            }
         }
      }

      edges[var1 * tilesX + var0] = var7 == 0 ? null : Arrays.copyOf(found, var7);
   }

   private static int piece(int var0, int var1, int var2, int var3, int var4) {
      if (var0 + 4 > found.length) {
         found = Arrays.copyOf(found, found.length * 2);
      }

      found[var0] = (short)var1;
      found[var0 + 1] = (short)var2;
      found[var0 + 2] = (short)var3;
      found[var0 + 3] = (short)var4;
      return var0 + 4;
   }

   private static boolean blank(int var0, int var1) {
      if (explored == null) {
         return true;
      } else {
         byte var2 = 32;
         int var3 = clampTexel(tx0 + var0 * var2 - 2);
         int var4 = clampTexel(tx0 + (var0 + 1) * var2 + 1);
         int var5 = clampTexel(tz0 + (var1 + 1) * var2 + 1);

         for (int var6 = clampTexel(tz0 + var1 * var2 - 2); var6 <= var5; var6++) {
            for (int var7 = var3; var7 <= var4; var7++) {
               if (explored[var6 * 1024 + var7] != 0) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   private static boolean seen(int var0, int var1) {
      var0 = Math.max(0, Math.min(tw * 2 - 1, var0));
      var1 = Math.max(0, Math.min(th * 2 - 1, var1));
      int var2 = tx0 + var0 / 2;
      int var3 = (tz0 + var1 / 2) * 1024;
      int var4 = clampTexel(var2 + (var0 % 2 == 0 ? -1 : 1));
      int var5 = clampTexel(tz0 + var1 / 2 + (var1 % 2 == 0 ? -1 : 1)) * 1024;
      return 9 * (explored[var3 + var2] & 255) + 3 * (explored[var3 + var4] & 255) + 3 * (explored[var5 + var2] & 255) + (explored[var5 + var4] & 255) >= 2048;
   }
}
