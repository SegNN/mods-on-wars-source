package com.flpv.client.kpk;

import com.flpv.FLPV;
import com.flpv.client.hud.PathMark;
import com.flpv.client.render.LumberZonesClient;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class NavGuide {
   static final int PLACE = 8;
   private static final double STRAIGHT = 36.0;
   private static final int EVERY = 4;
   private static NavGuide.Goal goal;
   private static NavNet.Way way;
   private static NavNet.Field field;
   private static List<double[]> fieldClosed;
   private static CompletableFuture<NavGuide.Found> work;
   private static long tried;
   private static int seg = 1;
   private static int air;
   private static double along;
   private static NavGuide.Word word;
   private static final String[] SAY = new String[]{"прямо", "правее", "направо", "резко направо", "развернитесь", "резко налево", "налево", "левее"};
   private static NavGuide.Reach reach;
   private static CompletableFuture<NavGuide.Reach> measuring;
   private static double measuredX;
   private static double measuredZ;
   private static long measured;

   private NavGuide() {
   }

   static NavGuide.Goal goal() {
      return goal;
   }

   static NavNet.Way way() {
      return way;
   }

   static boolean searching(Minecraft var0) {
      return goal != null && way == null && (work != null || NavMap.waiting(var0));
   }

   static double along() {
      return along;
   }

   static double left(double var0, double var2) {
      NavGuide.Goal var4 = goal;
      return way != null ? Math.max(0.0, way.length - along) : (var4 == null ? 0.0 : Math.hypot(var4.x - var0, var4.z - var2));
   }

   static double seconds() {
      NavNet.Way var0 = way;
      if (var0 == null) {
         return 0.0;
      } else {
         double var1 = var0.along[seg - 1];
         double var3 = Mth.clamp((along - var1) / Math.max(1.0E-6, var0.along[seg] - var1), 0.0, 1.0);
         return var0.seconds - var0.time[seg - 1] - (var0.time[seg] - var0.time[seg - 1]) * var3;
      }
   }

   static NavGuide.Word word() {
      return way == null ? null : word;
   }

   static void clear() {
      goal = null;
      way = null;
      field = null;
      fieldClosed = null;
      work = null;
      word = null;
      reach = null;
      measuring = null;
   }

   static void tick(Minecraft var0) {
      LocalPlayer var1 = var0.player;
      if (var1 != null && var0.level != null && var1.tickCount % 4 == 0) {
         if (var1.tickCount % 100 == 0) {
            NavMap.tick();
         }

         double var2 = var1.getX();
         double var4 = var1.getZ();
         NavGuide.Goal var6 = pick(var2, var4);
         NavGuide.Goal var7 = goal;
         goal = var6;
         if (var6 == null) {
            way = null;
            field = null;
            work = null;
         } else {
            if (var7 == null || moved(var7.x, var7.z, var6)) {
               way = null;
            }

            boolean var8 = var1.getVehicle() != null && var1.getY() - var0.level.getHeight(Types.MOTION_BLOCKING, var1.getBlockX(), var1.getBlockZ()) > 14.0;
            air = var8 ? Math.min(20, air + 4) : 0;
            if (air < 20 && var0.level.dimension() == Level.OVERWORLD && !(Math.hypot(var6.x - var2, var6.z - var4) < 36.0)) {
               if (work != null && work.isDone()) {
                  NavGuide.Found var9 = work.join();
                  work = null;
                  if (var9 == null || var9.way == null) {
                     tried = System.currentTimeMillis() + 6000L;
                  }

                  if (var9 != null && !moved(var9.goal.x, var9.goal.z, var6)) {
                     field = var9.field;
                     fieldClosed = var9.closed;
                     way = var9.way;
                     seg = 1;
                     along = 0.0;
                  }
               }

               boolean var18 = var1.getVehicle() != null;
               double var10 = follow(var2, var4);
               if (way != null) {
                  word = tell(var1, way, var18);
               }

               boolean var12 = field == null || field.car != var18 || moved(field.x, field.z, var6) || fieldClosed != NavPlaces.closed();
               long var13 = System.currentTimeMillis();
               if (work == null && (var12 || !(var10 <= (var18 ? 26.0 : 16.0))) && var13 - tried >= (var12 && way != null ? 250L : 900L)) {
                  NavNet var15 = NavMap.net(var0);
                  if (var15 != null) {
                     tried = var13;
                     NavNet.Field var16 = var12 ? null : field;
                     List var17 = NavPlaces.closed();
                     work = CompletableFuture.<NavGuide.Found>supplyAsync(() -> {
                        NavNet.Field var9x = var16 != null ? var16 : var15.field(var6.x, var6.z, var18, var15.cells(var17));
                        return var9x == null ? null : new NavGuide.Found(var6, var9x, var17, var15.way(var9x, var2, var4));
                     }, Util.backgroundExecutor()).exceptionally(var1x -> {
                        FLPV.LOGGER.error("The way to {} cannot be found", var6.label, var1x);
                        return null;
                     });
                  }
               }
            } else {
               way = null;
            }
         }
      }
   }

   private static boolean moved(double var0, double var2, NavGuide.Goal var4) {
      return Math.abs(var0 - var4.x) + Math.abs(var2 - var4.z) > 3.0;
   }

   private static double follow(double var0, double var2) {
      NavNet.Way var4 = way;
      if (var4 != null && var4.corners() >= 2) {
         double var5 = Double.MAX_VALUE;
         double var7 = along;
         int var9 = seg;

         for (int var10 = Math.max(1, seg - 1); var10 < var4.corners() && (var10 <= seg + 1 || var4.along[var10 - 1] < var7 + 160.0); var10++) {
            double var11 = var4.at[var10 * 2 - 2];
            double var13 = var4.at[var10 * 2 - 1];
            double var15 = var4.at[var10 * 2] - var11;
            double var17 = var4.at[var10 * 2 + 1] - var13;
            double var19 = var15 * var15 + var17 * var17;
            double var21 = var19 < 1.0E-9 ? 0.0 : Mth.clamp(((var0 - var11) * var15 + (var2 - var13) * var17) / var19, 0.0, 1.0);
            double var23 = Math.hypot(var11 + var15 * var21 - var0, var13 + var17 * var21 - var2);
            if (var23 < var5 - 0.25) {
               var5 = var23;
               var9 = var10;
               along = var4.along[var10 - 1] + Math.sqrt(var19) * var21;
            }
         }

         seg = var9;
         return var5;
      } else {
         return Double.MAX_VALUE;
      }
   }

   static int sign(float var0) {
      float var1 = Math.abs(var0);
      int var2 = var1 < 24.0F ? 0 : (var1 < 58.0F ? 1 : (var1 < 122.0F ? 2 : (var1 < 162.0F ? 3 : 4)));
      return var0 < 0.0F && var2 != 0 && var2 != 4 ? 8 - var2 : var2;
   }

   private static boolean road(byte var0) {
      return var0 == 1 || var0 == 2;
   }

   private static NavGuide.Word tell(LocalPlayer var0, NavNet.Way var1, boolean var2) {
      double var3 = var1.length - along;
      double var5 = var0.getX() - var0.xo;
      double var7 = var0.getZ() - var0.zo;
      if (var0.getVehicle() != null) {
         var5 = var0.getVehicle().getX() - var0.getVehicle().xo;
         var7 = var0.getVehicle().getZ() - var0.getVehicle().zo;
      }

      boolean var9 = var5 * var5 + var7 * var7 > 0.02;
      float var10 = var9 ? (float)Math.toDegrees(Math.atan2(var7, var5)) : var0.getYRot() + 90.0F;
      double[] var11 = NavNet.point(var1, along + (var2 ? 18.0 : 10.0));
      float var12 = NavNet.wrap((float)Math.toDegrees(Math.atan2(var11[1] - var0.getZ(), var11[0] - var0.getX())) - var10);
      if (var3 < 24.0) {
         return new NavGuide.Word(8, "на месте", -1.0);
      } else if (!(Math.abs(var12) > 130.0F) || !var9 && var2) {
         if (road(var1.ground[seg - 1])) {
            for (NavNet.Turn var14 : var1.turns) {
               double var15 = var14.along() - along;
               if (!(var15 < 3.0)) {
                  if (var15 > 500.0) {
                     return new NavGuide.Word(0, SAY[0], var15);
                  }

                  int var17 = sign(var14.way());
                  return new NavGuide.Word(var17, var14.leaves() ? "съезд " + SAY[var17] : SAY[var17], var15);
               }
            }

            return new NavGuide.Word(0, SAY[0], var3);
         } else {
            for (int var13 = seg; var13 < var1.corners() - 1; var13++) {
               if (road(var1.ground[var13])) {
                  return new NavGuide.Word(sign(var12), "до дороги", var1.along[var13] - along);
               }
            }

            return new NavGuide.Word(sign(var12), "до места", var3);
         }
      } else {
         return new NavGuide.Word(4, SAY[4], -1.0);
      }
   }

   private static NavGuide.Goal pick(double var0, double var2) {
      Navigation.Target var4 = Navigation.target();
      if (var4 != null) {
         return to(var4.label(), var4.x(), var4.y(), var4.z(), var4.vehicle(), true, 2.0, var0, var2);
      } else {
         LumberZonesClient.Zone var5 = LumberZonesClient.targetZone();
         if (var5 != null) {
            return to(LumberZonesClient.label(var5), var5.x(), Double.NaN, var5.z(), var5.kind() == 3, false, 2.0, var0, var2);
         } else {
            PathMark.Place var6 = PathMark.place();
            if (var6 != null) {
               return to(var6.label(), var6.x(), var6.y(), var6.z(), false, false, PathMark.near(var6), var0, var2);
            } else {
               KpkWeedRoute.Point var7 = KpkWeedRoute.nearest(var0, var2);
               if (var7 != null) {
                  return to(KpkWeedRoute.label(var7), var7.x(), Double.NaN, var7.z(), false, false, 3.0, var0, var2);
               } else {
                  MapMarkers.Marker var8 = null;
                  double var9 = Double.MAX_VALUE;

                  for (MapMarkers.Marker var12 : MapMarkers.all()) {
                     double var13 = (var12.x() - var0) * (var12.x() - var0) + (var12.z() - var2) * (var12.z() - var2);
                     if (var13 < var9) {
                        var9 = var13;
                        var8 = var12;
                     }
                  }

                  return var8 == null ? null : to(var8.label(), var8.x(), Double.NaN, var8.z(), var8.type() == MapMarkers.Type.VEHICLE, false, 3.0, var0, var2);
               }
            }
         }
      }
   }

   private static NavGuide.Goal to(String var0, double var1, double var3, double var5, boolean var7, boolean var8, double var9, double var11, double var13) {
      return Math.hypot(var1 - var11, var5 - var13) < var9 ? null : new NavGuide.Goal(var0 == null ? "" : var0, var1, var3, var5, var7, var8);
   }

   static NavGuide.Reach reach(Minecraft var0, double[] var1) {
      LocalPlayer var2 = var0.player;
      if (var2 == null) {
         return reach;
      } else {
         if (measuring != null) {
            if (!measuring.isDone()) {
               return reach;
            }

            NavGuide.Reach var3 = measuring.join();
            if (var3 != null) {
               reach = var3;
            }

            measuring = null;
         }

         boolean var14 = var2.getVehicle() != null;
         double var4 = var2.getX();
         double var6 = var2.getZ();
         long var8 = System.currentTimeMillis();
         boolean var10 = reach != null && reach.car == var14 && Arrays.equals(reach.points, var1);
         if (var8 - measured >= 1000L && (!var10 || !(Math.hypot(var4 - measuredX, var6 - measuredZ) < 30.0) && var8 - measured >= 4000L)) {
            NavNet var11 = NavMap.net(var0);
            if (var11 == null) {
               return null;
            } else {
               measured = var8;
               measuredX = var4;
               measuredZ = var6;
               double[] var12 = (double[])var1.clone();
               List var13 = NavPlaces.closed();
               measuring = CompletableFuture.<NavGuide.Reach>supplyAsync(() -> {
                  NavNet.Field var8x = var11.field(var4, var6, var14, var11.cells(var13));
                  double[] var9 = new double[var12.length / 2];
                  double[] var10x = new double[var12.length / 2];

                  for (int var11x = 0; var11x < var9.length; var11x++) {
                     NavNet.Way var12x = var8x == null ? null : var11.way(var8x, var12[var11x * 2], var12[var11x * 2 + 1]);
                     var9[var11x] = var12x == null ? -1.0 : var12x.length;
                     var10x[var11x] = var12x == null ? -1.0 : var12x.seconds;
                  }

                  return new NavGuide.Reach(var12, var9, var10x, var14);
               }, Util.backgroundExecutor()).exceptionally(var0x -> {
                  FLPV.LOGGER.error("The ways to the places cannot be measured", var0x);
                  return null;
               });
               return reach;
            }
         } else {
            return reach;
         }
      }
   }

   static String metres(double var0) {
      return var0 >= 1000.0 ? String.format(Locale.ROOT, "%.1f км", var0 / 1000.0).replace('.', ',') : Math.round(var0 / 10.0) * 10L + " м";
   }

   static String minutes(double var0) {
      long var2 = Math.round(var0 / 60.0);
      return var2 < 1L ? "меньше минуты" : var2 + " мин";
   }

   private record Found(NavGuide.Goal goal, NavNet.Field field, List<double[]> closed, NavNet.Way way) {
   }

   record Goal(String label, double x, double y, double z, boolean vehicle, boolean asked) {
   }

   record Reach(double[] points, double[] length, double[] seconds, boolean car) {
      int of(double var1, double var3) {
         for (int var5 = 0; var5 < this.length.length; var5++) {
            if (Math.abs(this.points[var5 * 2] - var1) + Math.abs(this.points[var5 * 2 + 1] - var3) < 1.0) {
               return var5;
            }
         }

         return -1;
      }
   }

   record Word(int sign, String text, double in) {
   }
}
