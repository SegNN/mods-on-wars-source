package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.data.FLPVSettings;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLPaths;

final class MapRoads {
   private static final int SIDE = 128;
   private static final int PLACE = 224;
   private static final double STEP = 24.0;
   private static final int PATIENCE = 120;
   private static List<MapRoads.Way> asked = List.of();
   private static CompletableFuture<List<double[]>> working;
   private static int ticks;

   private MapRoads() {
   }

   static void receive(FriendlyByteBuf var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = Math.min(var0.readUnsignedByte(), 16); var2 > 0; var2--) {
         var1.add(new MapRoads.Way(var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readDouble()));
      }

      ask(var1);
   }

   static void ask(List<MapRoads.Way> var0) {
      asked = List.copyOf(var0);
      working = null;
      ticks = 0;
   }

   static boolean busy() {
      return !asked.isEmpty();
   }

   static void tick(Minecraft var0) {
      if (!asked.isEmpty() && var0.level != null && var0.player != null && ++ticks % 20 == 0) {
         if (var0.level.dimension() == Level.OVERWORLD) {
            if (working == null) {
               if (!NavMap.waiting(var0) || ticks >= 2400) {
                  double[] var8 = MapStore.testArea;
                  Path var9 = MapStore.testImage;
                  if (var9 == null || var8 == null) {
                     int var10 = FLPVClientData.serverMapState();
                     if (var10 == 0 && ticks < 2400) {
                        return;
                     }

                     FLPVSettings var4 = FLPVClientData.settings();
                     var8 = var4 != null && !(var4.width() <= 1.0) && !(var4.height() <= 1.0)
                        ? new double[]{var4.minX(), var4.minZ(), var4.maxX(), var4.maxZ()}
                        : null;
                     var9 = var10 == 1 ? FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("client_map.png") : null;
                  }

                  Path var11 = var9;
                  double[] var12 = var8;
                  List var5 = asked;
                  NavNet var6 = NavMap.net(var0);
                  List var7 = NavPlaces.closed();
                  working = CompletableFuture.supplyAsync(() -> var6 != null ? find(var6, var7, var5) : find(var11, var12, var5), Util.backgroundExecutor());
               }
            } else if (working.isDone()) {
               List<double[]> var1 = working.exceptionally(var0x -> List.of()).join();

               for (double[] var3 : var1) {
                  open(var0, var3);
               }

               LogUtils.getLogger().info("KPK map: {} ways to the own factories, mine and sawmill are explored", var1.size());
               asked = List.of();
               working = null;
            }
         }
      }
   }

   private static void open(Minecraft var0, double[] var1) {
      int var2 = var1.length / 2;

      for (int var3 = 0; var3 < var2; var3++) {
         MapFog.open(var0, var1[var3 * 2], var1[var3 * 2 + 1], var3 != 0 && var3 != var2 - 1 ? 128 : 224);
      }
   }

   private static List<double[]> find(NavNet var0, List<double[]> var1, List<MapRoads.Way> var2) {
      ArrayList var3 = new ArrayList();
      NavNet.Field var4 = null;

      for (boolean var8 : new boolean[]{true, false}) {
         for (MapRoads.Way var10 : var2) {
            if (var4 == null || var4.car != var8 || var4.x != var10.x0 || var4.z != var10.z0) {
               var4 = var0.field(var10.x0, var10.z0, var8, var0.cells(var1));
            }

            NavNet.Way var11 = var4 == null ? null : var0.way(var4, var10.x1, var10.z1);
            if (var11 != null) {
               int var12 = Math.max(2, (int)Math.ceil(var11.length / 24.0) + 1);
               double[] var13 = new double[var12 * 2];

               for (int var14 = 0; var14 < var12; var14++) {
                  double[] var15 = NavNet.point(var11, var11.length * var14 / (var12 - 1));
                  var13[var14 * 2] = var15[0];
                  var13[var14 * 2 + 1] = var15[1];
               }

               var3.add(var13);
            } else if (var8) {
               var3.add(new double[]{var10.x0, var10.z0, var10.x1, var10.z1});
            }
         }
      }

      return var3;
   }

   private static List<double[]> find(Path var0, double[] var1, List<MapRoads.Way> var2) {
      RoadFinder var3 = null;
      if (var0 != null && var1 != null && Files.isRegularFile(var0)) {
         try (InputStream var4 = Files.newInputStream(var0)) {
            NativeImage var5 = NativeImage.read(var4);

            try {
               var3 = new RoadFinder(var5.getWidth(), var5.getHeight(), (var1x, var2x) -> {
                  int var3x = var5.getPixelRGBA(var1x, var2x);
                  return (var3x & 0xFF) << 16 | var3x & 0xFF00 | var3x >> 16 & 0xFF;
               });
            } catch (Throwable var10) {
               if (var5 != null) {
                  try {
                     var5.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (var5 != null) {
               var5.close();
            }
         } catch (OutOfMemoryError | Exception var12) {
            LogUtils.getLogger().warn("KPK map: the roads of {} cannot be read", var0, var12);
         }
      }

      ArrayList var13 = new ArrayList();

      for (MapRoads.Way var6 : var2) {
         var13.add(line(var3, var1, var6));
      }

      return var13;
   }

   private static double[] line(RoadFinder var0, double[] var1, MapRoads.Way var2) {
      ArrayList var3 = new ArrayList();
      var3.add(new double[]{var2.x0, var2.z0});
      if (var0 != null) {
         double var4 = (var1[2] - var1[0]) / var0.w;
         double var6 = (var1[3] - var1[1]) / var0.h;
         int[] var8 = var0.route(
            (int)Math.floor((var2.x0 - var1[0]) / var4),
            (int)Math.floor((var2.z0 - var1[1]) / var6),
            (int)Math.floor((var2.x1 - var1[0]) / var4),
            (int)Math.floor((var2.z1 - var1[1]) / var6)
         );
         if (var8 != null) {
            for (byte var9 = 2; var9 < var8.length - 2; var9 += 2) {
               var3.add(new double[]{var1[0] + (var8[var9] + 0.5) * var4, var1[1] + (var8[var9 + 1] + 0.5) * var6});
            }
         }
      }

      var3.add(new double[]{var2.x1, var2.z1});
      ArrayList var12 = new ArrayList();
      var12.add((double[])var3.get(0));

      for (int var5 = 1; var5 < var3.size(); var5++) {
         double[] var14 = (double[])var12.get(var12.size() - 1);
         double[] var7 = (double[])var3.get(var5);
         double var16 = Math.hypot(var7[0] - var14[0], var7[1] - var14[1]);
         if (!(var16 < 24.0) || var5 >= var3.size() - 1) {
            int var10 = 1;

            for (int var11 = Math.max(1, (int)Math.ceil(var16 / 24.0)); var10 <= var11; var10++) {
               var12.add(new double[]{var14[0] + (var7[0] - var14[0]) * var10 / var11, var14[1] + (var7[1] - var14[1]) * var10 / var11});
            }
         }
      }

      double[] var13 = new double[var12.size() * 2];

      for (int var15 = 0; var15 < var12.size(); var15++) {
         var13[var15 * 2] = ((double[])var12.get(var15))[0];
         var13[var15 * 2 + 1] = ((double[])var12.get(var15))[1];
      }

      return var13;
   }

   record Way(double x0, double z0, double x1, double z1) {
   }
}
