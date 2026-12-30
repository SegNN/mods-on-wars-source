package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSettings;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLPaths;

final class NavMap {
   private static final String FILE = "/assets/flpv/nav/roads.bin";
   private static final String KNOWN = "62083c88f9ad9d146cccf129ba66a2e1";
   private static final long KEEP_MS = 120000L;
   private static CompletableFuture<NavNet> net;
   private static String loadedFor = "";
   private static long used;

   private NavMap() {
   }

   static NavNet net(Minecraft var0) {
      CompletableFuture var1 = ask(var0);
      return var1 != null && var1.isDone() ? (NavNet)var1.join() : null;
   }

   static boolean waiting(Minecraft var0) {
      CompletableFuture var1 = ask(var0);
      return var1 == null ? MapStore.testImage == null && FLPVClientData.serverMapState() == 0 : !var1.isDone();
   }

   private static CompletableFuture<NavNet> ask(Minecraft var0) {
      if (var0.level != null && var0.level.dimension() == Level.OVERWORLD) {
         double[] var1 = MapStore.testArea;
         Path var2 = MapStore.testImage;
         String var3;
         if (var2 != null && var1 != null) {
            var3 = var2.toString();
         } else {
            FLPVSettings var4 = FLPVClientData.settings();
            if (FLPVClientData.serverMapState() != 1 || var4 == null || var4.width() <= 1.0 || var4.height() <= 1.0) {
               return null;
            }

            var1 = new double[]{var4.minX(), var4.minZ(), var4.maxX(), var4.maxZ()};
            var2 = FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("client_map.png");
            var3 = FLPVClientData.serverMapHash();
         }

         used = System.currentTimeMillis();
         if (net != null && var3.equals(loadedFor)) {
            return net;
         } else {
            loadedFor = var3;
            Path var7 = var2;
            double[] var5 = var1;
            boolean var6 = "62083c88f9ad9d146cccf129ba66a2e1".equalsIgnoreCase(var3);
            return net = CompletableFuture.supplyAsync(() -> load(var7, var5, var6), Util.backgroundExecutor());
         }
      } else {
         return null;
      }
   }

   static void tick() {
      if (net != null && System.currentTimeMillis() - used > 120000L) {
         drop();
      }
   }

   static void drop() {
      net = null;
      loadedFor = "";
   }

   private static NavNet load(Path var0, double[] var1, boolean var2) {
      long var3 = System.nanoTime();

      try {
         NavNet var9;
         try (InputStream var5 = NavMap.class.getResourceAsStream("/assets/flpv/nav/roads.bin")) {
            if (var5 == null) {
               return null;
            }

            NavNet var6 = NavNet.read(var5);
            float[] var7 = var2 ? null : compare(var6, var0, var1);
            boolean var8 = var2 || var7[0] >= 0.5F && var7[0] >= var7[1] + 0.22F;
            LogUtils.getLogger()
               .info(
                  "KPK map: the net of roads {} this map ({}), {} ms",
                  new Object[]{
                     var8 ? "fits" : "is not of",
                     var2 ? "known picture" : "roads " + var7[0] + ", beside them " + var7[1],
                     (System.nanoTime() - var3) / 1000000L
                  }
               );
            var9 = var8 ? var6 : null;
         }

         return var9;
      } catch (RuntimeException | OutOfMemoryError | IOException var12) {
         LogUtils.getLogger().warn("KPK map: no net of roads", var12);
         return null;
      }
   }

   private static float[] compare(NavNet var0, Path var1, double[] var2) throws IOException {
      if (var1 != null && Files.isRegularFile(var1)) {
         float[] var18;
         try (InputStream var3 = Files.newInputStream(var1)) {
            NativeImage var4 = NativeImage.read(var3);

            try {
               int var5 = 0;
               int var6 = 0;
               int var7 = 0;
               int var8 = 0;

               for (int var9 = 0; var8 < var0.w * var0.h; var8++) {
                  if (var0.kind(var8) == 1 && var0.lonely(var8) && var9++ % 7 == 0) {
                     double var10 = var0.x(var8);
                     double var12 = var0.z(var8);
                     if (!(var10 < var2[0] + 100.0) && !(var10 > var2[2] - 100.0) && !(var12 < var2[1] + 100.0) && !(var12 > var2[3] - 100.0)) {
                        var5++;
                        if (dark(var4, var2, var10, var12)) {
                           var6++;
                        }

                        if (dark(var4, var2, var10 + 90.0 < var2[2] - 60.0 ? var10 + 90.0 : var10 - 90.0, var12 - 60.0)) {
                           var7++;
                        }
                     }
                  }
               }

               var18 = var5 < 40 ? new float[2] : new float[]{(float)var6 / var5, (float)var7 / var5};
            } catch (Throwable var16) {
               if (var4 != null) {
                  try {
                     var4.close();
                  } catch (Throwable var15) {
                     var16.addSuppressed(var15);
                  }
               }

               throw var16;
            }

            if (var4 != null) {
               var4.close();
            }
         }

         return var18;
      } else {
         return new float[2];
      }
   }

   private static boolean dark(NativeImage var0, double[] var1, double var2, double var4) {
      int var6 = 0;

      for (int var7 = 0; var7 < 8; var7++) {
         var6 += light(var0, var1, var2 + NavNet.DX[var7] * 24.0, var4 + NavNet.DZ[var7] * 24.0);
      }

      return var6 / 8 - light(var0, var1, var2, var4) > 12;
   }

   private static int light(NativeImage var0, double[] var1, double var2, double var4) {
      int var6 = (int)((var2 - var1[0]) / (var1[2] - var1[0]) * var0.getWidth());
      int var7 = (int)((var4 - var1[1]) / (var1[3] - var1[1]) * var0.getHeight());
      int var8 = var0.getPixelRGBA(Math.max(0, Math.min(var0.getWidth() - 1, var6)), Math.max(0, Math.min(var0.getHeight() - 1, var7)));
      return (var8 & 0xFF) * 77 + (var8 >> 8 & 0xFF) * 151 + (var8 >> 16 & 0xFF) * 28 >> 8;
   }
}
