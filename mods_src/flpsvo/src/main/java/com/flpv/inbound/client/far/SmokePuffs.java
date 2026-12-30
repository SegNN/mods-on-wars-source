package com.flpv.inbound.client.far;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.fx.layer.FxAtlas;
import com.flpv.inbound.client.fx.layer.PuffGeometry;
import com.flpv.inbound.client.fx.plume.TrailModel;
import com.flpv.inbound.client.fx.smoke.CloudModel;
import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import java.util.Arrays;
import java.util.IdentityHashMap;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

final class SmokePuffs {
   static final int FIELDS = 17;
   static final double MERGE = 1.0;
   static final double FILL_BUDGET = 16.0;
   static double budget = 16.0;
   static final int LEVELS = 3;
   static final double LOD_CELL = 0.5;
   static final double HYSTERESIS = 0.8;
   static final double FIT_FADE = 0.85;
   static final int SLOTS = 8;
   static final int VEIL_MAX = 48;
   static final double VEIL_SOFT_MIN = 1.0;
   static final int PLACE_FIELDS = 21;
   static final int P_CONTEXT = 18;
   static final int P_MATERIAL = 19;
   static final int P_AIR = 20;
   static final int RIBBON_FIELDS = 21;
   static final int MATERIALS = 32;
   static final int BLOBS = 2000;
   static final int PLACES = 3000;
   static final long TUBES = 1099511627776L;
   private static final ThreadLocal<SmokePuffs.PolygonScratch> POLYGONS = ThreadLocal.withInitial(SmokePuffs.PolygonScratch::new);
   private static final double NEAR_CLIP = 0.05;
   static final double EDGE_TAU = 0.05;
   static final int CLUSTER = 12;
   static final double CLUSTER_PIXELS = 40.0;
   static final double MAX_SHARE = 0.8;
   static final double SEGMENT_STEP = 1.2;
   static final int SEGMENT_CLUBS = 16;
   static final int FIRST_FRAME = 0;
   static final double FRAME_SPREAD = 1.0;
   private static SmokePuffs.Draw fill = new SmokePuffs.Draw();
   private static SmokePuffs.Draw job = new SmokePuffs.Draw();
   private static final SmokePuffs.Draw VEIL = new SmokePuffs.Draw();
   private static SmokePuffs.Recording planned = new SmokePuffs.Recording();
   private static SmokePuffs.Recording shown = new SmokePuffs.Recording();
   @Nullable
   private static SmokePuffs.Planner planner;
   private static boolean running;
   @Nullable
   private static FarView lastView;
   @Nullable
   private static SmokePuffs.Out lastOut;
   static final long WAIT_NANOS = 3000000L;
   private static final Runnable JOB = () -> {
      long var0 = System.nanoTime();
      job.flush();
      job.record.nanos = System.nanoTime() - var0;
      job.record.complete = true;
   };
   private static final SmokeGrid.Look[] LOOKS = SmokeGrid.Look.values();
   static final long DRAIN_NANOS = 10000000000L;
   private static double lastFill;
   private static double lastShare = 1.0;
   private static double lastFloor;
   private static double lastRaw;
   private static double lastPlaceMatter;
   private static int lastLevel;
   private static int lastVeils;
   private static int lastItems;
   private static int lastBlobs;
   private static int lastPlaces;
   private static int lastRefused;
   private static int lastReused;
   private static long lastPlanNanos;
   static final int TUBE_LEVELS = 7;
   static final double[] PUFF_DISCS = new double[]{0.71, 0.72, 0.72, 0.74, 0.75, 0.76, 0.76, 0.76, 0.77, 0.77, 0.77, 0.78, 0.78, 0.79, 0.79, 0.8};
   static final double PUFF_DISC_MIN = 0.71;
   static final double SIZE_LOW = 0.8;
   static final double MEANDER_MAX = 1.725 * Math.sqrt(2.0);
   static final double TUBE_MEANDER = 0.3;
   static final int TUBE_CLUSTER = 3;
   static final double AHEAD_FROM = 1.0;
   static final double AHEAD_FULL = 2.5;
   static final double NEAR_FROM = 0.3;
   static final double NEAR_FADE = 1.2;
   private static final int OPEN_SKY = LightTexture.pack(0, 15);
   static final double VEIL_AT = 2.0;
   static final double VEIL_MIN = 0.004;
   static final int VEIL_FIELDS = 10;
   static final int VEIL_CELLS = 12;
   private static final double SIGHT = Math.sqrt(Math.PI / 2) / Math.pow(Math.PI * 2, 1.5);
   private static final double SQRT_HALF = Math.sqrt(0.5);
   static final double BAKED_W = 0.55;
   static final double BAKED_G = 0.55;
   static final double SPRAY_W = 0.99;
   static final double SPRAY_G = 0.85;
   static final double BAKED_K = deltaK(0.55, 0.55);
   static final double SPRAY_K = deltaK(0.99, 0.85);

   static void merge(double[] var0, int var1, int var2, boolean[] var3, double var4, double var6) {
      merge(var0, var1, var2, var3, var4, var6, 1.0);
   }

   static void merge(double[] var0, int var1, int var2, boolean[] var3, double var4, double var6, double var8) {
      for (int var10 = var1; var10 < var2; var10++) {
         if (!var3[var10]) {
            int var11 = var10 * 17;
            boolean var12 = true;

            while (var12) {
               var12 = false;

               for (int var13 = var10 + 1; var13 < var2; var13++) {
                  if (!var3[var13]) {
                     int var14 = var13 * 17;
                     if (var0[var11 + 8] == var0[var14 + 8]
                        && var0[var11 + 9] == var0[var14 + 9]
                        && var0[var11 + 10] == var0[var14 + 10]
                        && var0[var11 + 15] == var0[var14 + 15]
                        && (!(var0[var11 + 14] > 0.5) || !(var0[var14 + 14] > 0.5) || (long)var0[var11 + 11] / 16L != (long)var0[var14 + 11] / 16L)) {
                        double var15 = var0[var14] - var0[var11];
                        double var17 = var0[var14 + 1] - var0[var11 + 1];
                        double var19 = var0[var14 + 2] - var0[var11 + 2];
                        double var21 = var8 * Math.min(var0[var11 + 3], var0[var14 + 3]);
                        double var23 = var8 * Math.min(var0[var11 + 4], var0[var14 + 4]);
                        if (!(var15 * var15 + var19 * var19 > var21 * var21) && !(Math.abs(var17) > var23)) {
                           absorb(var0, var11, var14, var4, var6);
                           var3[var13] = true;
                           var12 = true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static void absorb(double[] var0, int var1, int var2, double var3, double var5) {
      boolean var7 = var0[var1 + 8] == var0[var2 + 8] && var0[var1 + 9] == var0[var2 + 9] && var0[var1 + 10] == var0[var2 + 10];
      double var8 = SmokeGrid.dustK((float)var0[var1 + 8], (float)var0[var1 + 9], (float)var0[var1 + 10]);
      double var10 = var8 * var0[var1 + 6];
      double var12 = (var7 ? var8 : SmokeGrid.dustK((float)var0[var2 + 8], (float)var0[var2 + 9], (float)var0[var2 + 10])) * var0[var2 + 6];
      double var14 = var3 * var0[var1 + 5] + var10 + var5 * var0[var1 + 7];
      double var16 = var3 * var0[var2 + 5] + var12 + var5 * var0[var2 + 7];
      double var18 = var14 + var16;
      if (var18 > 0.0) {
         double var20 = var14 / var18;
         double var22 = var16 / var18;
         var0[var1 + 13] = var20 * var0[var1 + 13] + var22 * var0[var2 + 13];
         if (var16 > var14) {
            var0[var1 + 11] = var0[var2 + 11];
            var0[var1 + 12] = var0[var2 + 12];
            var0[var1 + 14] = var0[var2 + 14];
            var0[var1 + 16] = var0[var2 + 16];
         }

         double var24 = var0[var2] - var0[var1];
         double var26 = var0[var2 + 1] - var0[var1 + 1];
         double var28 = var0[var2 + 2] - var0[var1 + 2];
         double var30 = var0[var1] + var22 * var24;
         double var32 = var0[var1 + 1] + var22 * var26;
         double var34 = var0[var1 + 2] + var22 * var28;
         double var36 = var0[var1] - var30;
         double var38 = var0[var1 + 1] - var32;
         double var40 = var0[var1 + 2] - var34;
         double var42 = var0[var2] - var30;
         double var44 = var0[var2 + 1] - var32;
         double var46 = var0[var2 + 2] - var34;
         double var48 = var20 * (var0[var1 + 3] * var0[var1 + 3] + 0.5 * (var36 * var36 + var40 * var40))
            + var22 * (var0[var2 + 3] * var0[var2 + 3] + 0.5 * (var42 * var42 + var46 * var46));
         double var50 = var20 * (var0[var1 + 4] * var0[var1 + 4] + var38 * var38) + var22 * (var0[var2 + 4] * var0[var2 + 4] + var44 * var44);
         var0[var1] = var30;
         var0[var1 + 1] = var32;
         var0[var1 + 2] = var34;
         var0[var1 + 3] = Math.sqrt(var48);
         var0[var1 + 4] = Math.sqrt(var50);
         var0[var1 + 5] = var0[var1 + 5] + var0[var2 + 5];
         var0[var1 + 7] = var0[var1 + 7] + var0[var2 + 7];
         double var52 = var10 + var12;
         if (!var7 && var52 > 0.0) {
            for (int var54 = 8; var54 <= 10; var54++) {
               var0[var1 + var54] = (float)((var10 * var0[var1 + var54] + var12 * var0[var2 + var54]) / var52);
            }

            var0[var1 + 6] = var52 / SmokeGrid.dustK((float)var0[var1 + 8], (float)var0[var1 + 9], (float)var0[var1 + 10]);
         } else {
            var0[var1 + 6] = var0[var1 + 6] + var0[var2 + 6];
         }
      }
   }

   static double cover(FarView var0, double var1, double var3, double var5, double var7, double var9) {
      Vector3f var11 = var0.forward();
      Vector3f var12 = var0.left();
      Vector3f var13 = var0.up();
      double var14 = var1 * var11.x + var3 * var11.y + var5 * var11.z;
      double var16 = Math.tan(Math.min(var0.edge(), 1.5));
      double var18 = var16 * 16.0 / Math.sqrt(337.0);
      double var20 = var16 * 9.0 / Math.sqrt(337.0);
      if (var14 <= 0.0) {
         return 0.0;
      } else {
         double var22 = var7 / Math.max(var14, 0.05);
         double var24 = var9 / Math.max(var14, 0.05);
         double var26 = (var1 * var12.x + var3 * var12.y + var5 * var12.z) / var14;
         double var28 = (var1 * var13.x + var3 * var13.y + var5 * var13.z) / var14;
         double var30 = Math.max(-var18, var26 - var22);
         double var32 = Math.min(var18, var26 + var22);
         double var34 = Math.max(-var20, var28 - var24);
         double var36 = Math.min(var20, var28 + var24);
         return !(var32 <= var30) && !(var36 <= var34) ? Math.min(1.0, (var32 - var30) * (var36 - var34) / (4.0 * var18 * var20)) : 0.0;
      }
   }

   static double polygonFill(FarView var0, double[] var1) {
      Vector3f var2 = var0.forward();
      Vector3f var3 = var0.left();
      Vector3f var4 = var0.up();
      double var5 = Math.tan(Math.min(var0.edge(), 1.5));
      double var7 = var5 * 16.0 / Math.sqrt(337.0);
      double var9 = var5 * 9.0 / Math.sqrt(337.0);
      int var11 = var1.length / 3;
      SmokePuffs.PolygonScratch var12 = POLYGONS.get();
      var12.reserve(var11 + 5);
      double[] var13 = var12.a;
      double[] var14 = var12.b;
      int var15 = 0;

      for (int var16 = 0; var16 < var11; var16++) {
         int var17 = (var16 + 1) % var11;
         double var18 = var1[3 * var16];
         double var20 = var1[3 * var16 + 1];
         double var22 = var1[3 * var16 + 2];
         double var24 = var1[3 * var17];
         double var26 = var1[3 * var17 + 1];
         double var28 = var1[3 * var17 + 2];
         double var30 = var18 * var3.x + var20 * var3.y + var22 * var3.z;
         double var32 = var18 * var4.x + var20 * var4.y + var22 * var4.z;
         double var34 = var18 * var2.x + var20 * var2.y + var22 * var2.z;
         double var36 = var24 * var3.x + var26 * var3.y + var28 * var3.z;
         double var38 = var24 * var4.x + var26 * var4.y + var28 * var4.z;
         double var40 = var24 * var2.x + var26 * var2.y + var28 * var2.z;
         if (var34 >= 0.05) {
            var13[3 * var15] = var30 / var34;
            var13[3 * var15 + 1] = var32 / var34;
            var15++;
         }

         if (var34 >= 0.05 != var40 >= 0.05) {
            double var42 = (0.05 - var34) / (var40 - var34);
            var13[3 * var15] = (var30 + (var36 - var30) * var42) / 0.05;
            var13[3 * var15 + 1] = (var32 + (var38 - var32) * var42) / 0.05;
            var15++;
         }
      }

      for (int var44 = 0; var44 < 4 && var15 > 0; var44++) {
         int var46 = 0;

         for (int var47 = 0; var47 < var15; var47++) {
            int var19 = (var47 + 1) % var15;
            double var51 = inside(var44, var13[3 * var47], var13[3 * var47 + 1], var7, var9);
            double var52 = inside(var44, var13[3 * var19], var13[3 * var19 + 1], var7, var9);
            if (var51 >= 0.0) {
               var14[3 * var46] = var13[3 * var47];
               var14[3 * var46 + 1] = var13[3 * var47 + 1];
               var46++;
            }

            if (var51 >= 0.0 != var52 >= 0.0) {
               double var53 = var51 / (var51 - var52);
               var14[3 * var46] = var13[3 * var47] + (var13[3 * var19] - var13[3 * var47]) * var53;
               var14[3 * var46 + 1] = var13[3 * var47 + 1] + (var13[3 * var19 + 1] - var13[3 * var47 + 1]) * var53;
               var46++;
            }
         }

         double[] var48 = var13;
         var13 = var14;
         var14 = var48;
         var15 = var46;
      }

      double var45 = 0.0;

      for (int var49 = 0; var49 < var15; var49++) {
         int var50 = (var49 + 1) % var15;
         var45 += var13[3 * var49] * var13[3 * var50 + 1] - var13[3 * var50] * var13[3 * var49 + 1];
      }

      return Math.min(1.0, Math.abs(var45) * 0.5 / (4.0 * var7 * var9));
   }

   private static double inside(int var0, double var1, double var3, double var5, double var7) {
      return switch (var0) {
         case 0 -> var5 - var1;
         case 1 -> var1 + var5;
         case 2 -> var7 - var3;
         default -> var3 + var7;
      };
   }

   static double clusterBlend(double var0) {
      return smoothstep(1.0, 2.0, var0);
   }

   static double clusterSize(double var0) {
      return 1.0 + (Math.min(0.8, 1.6 / Math.sqrt(var0)) - 1.0) * clusterBlend(var0);
   }

   static double clubScale(double var0, long var2, boolean var4) {
      double var5 = var4 ? 1.0 : clusterBlend(var0);
      return clusterSize(var0) * (1.0 + (0.8 + 0.3999999999999999 * unit(var2 >>> 21) - 1.0) * var5);
   }

   static double clusterFrame(double var0, long var2, double var4, boolean var6) {
      double var7 = clubFrame(var0, 0.5, false);
      return var7 + (clubFrame(var0, unit(var2 >>> 28), true) - var7) * (var6 ? 1.0 : clusterBlend(var4));
   }

   static double clubAngle(long var0) {
      return (Math.PI * 2) * unit(var0 >>> 35);
   }

   static double clubOffset(long var0, int var2, int var3) {
      if (var2 == 0) {
         return 0.0;
      } else {
         long var4 = mix(var0 + (var2 + 1L) / 2L * 7146057691288625177L);
         return ((var2 & 1) == 1 ? 1 : -1) * gauss(var4 >>> var3);
      }
   }

   static double smokeShare(boolean var0, double var1, double var3) {
      return var0 ? 1.0 - CloudModel.glowShare(var1, var3) : 1.0;
   }

   static double centreCover(
      double var0,
      double var2,
      double var4,
      double var6,
      long var8,
      int var10,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      double var21,
      double var23,
      boolean var25,
      double var26,
      boolean var28
   ) {
      if (var10 <= 1) {
         return 1.0;
      } else {
         double var29 = var0 / var6;
         double var31 = var2 / var6;
         double var33 = var4 / var6;
         double var35 = -var33;
         double var37 = var29;
         double var39 = Math.hypot(var35, var29);
         if (var39 < 1.0E-6) {
            var35 = 1.0;
            var37 = 0.0;
            var39 = 1.0;
         }

         var35 /= var39;
         var37 /= var39;
         double var41 = -var31 * var37;
         double var43 = var33 * var35 - var29 * var37;
         double var45 = var31 * var35;
         double var47 = 0.0;

         for (int var49 = 0; var49 < var10; var49++) {
            long var50 = mix(var8 + var49 * 7146057691288625177L);
            double var52 = clubOffset(var8, var49, 0) * var15 * var17 * 0.5;
            double var54 = var25 ? 0.0 : clubOffset(var8, var49, 7) * var15 * var21 * 0.5;
            double var56 = clubOffset(var8, var49, 14) * var15 * var17 * 0.5;
            double var58 = clubScale(var11, var50, true) * var23;
            double var60 = puffDisc(clusterFrame(var26, var50, var11, var28));
            double var62;
            if (var25) {
               var62 = Math.hypot(var52, var56) / (var60 * var17 * var58);
            } else {
               var62 = Math.hypot(
                  (var52 * var35 + var56 * var37) / (var60 * var17 * var58), (var52 * var41 + var54 * var43 + var56 * var45) / (var60 * var19 * var58)
               );
            }

            double var64 = Mth.clamp((1.2 - var62) / 0.4, 0.0, 1.0);
            var47 += var64 * var64 * (3.0 - 2.0 * var64) * (var49 == var10 - 1 ? var11 - (var10 - 1) : 1.0);
         }

         return Math.max(1.0, var47);
      }
   }

   static double clubFrame(double var0, double var2, boolean var4) {
      double var5 = 14.999;
      return !var4 ? Mth.clamp(var0, 0.0, var5) : Mth.clamp(var0, 1.0, var5 - 1.0) + 1.0 * (2.0 * var2 - 1.0);
   }

   private SmokePuffs() {
   }

   static void collect(FarView var0, FarSprites var1) {
      lastView = var0;
      lastOut = var1;
      double var2 = SmokeGrid.seconds(var0.partial());
      SmokeGrid.quads(
         var2,
         var0.camera().x,
         var0.camera().y,
         var0.camera().z,
         var1x -> SmokeVisibility.visible(var0, var1x),
         (var2x, var3) -> sink(var0, var1, var2x, var3)
      );
   }

   static void planner(@Nullable SmokePuffs.Planner var0) {
      if (planner != var0) {
         stop();
         planner = var0;
      }
   }

   static SmokePuffs.Planner worker() {
      return new SmokePuffs.Worker("Inbound Smoke");
   }

   static void flush() {
      SmokePuffs.Planner var0 = planner;
      if (var0 == null) {
         fill.flush();
         report(fill, fill);
      } else {
         FarView var1 = fill.frameView();
         SmokePuffs.Out var2 = fill.frameOut();
         if (var1 != null) {
            lastView = var1;
            lastOut = var2;
         }

         boolean var3 = !running || var0.await(3000000L);
         if (running && var3) {
            collect();
         }

         if (lastView != null && (!shown.fits(lastView) || !shown.trim(lastView, budget))) {
            boolean var4 = !running || var0.await(10000000000L);
            if (running && var4) {
               collect();
            }

            shown.clear();
            if (var1 != null && var4) {
               start(var0);
               if (var0.await(10000000000L)) {
                  collect();
                  shown.trim(lastView, budget);
                  shown.replay(lastView, lastOut, VEIL);
               }
            } else {
               fill.forget();
               fill.veilClear();
            }
         } else {
            if (lastView != null && lastOut != null) {
               shown.replay(lastView, lastOut, VEIL);
            }

            if (!var3) {
               fill.forget();
               fill.veilClear();
            } else {
               start(var0);
            }
         }
      }
   }

   private static void collect() {
      running = false;
      SmokePuffs.Recording var0 = job.record;
      job.record = null;
      if (var0 != null && var0.complete) {
         planned = shown;
         shown = var0;
         report(job, VEIL);
         lastPlanNanos = var0.nanos;
      }
   }

   private static void start(SmokePuffs.Planner var0) {
      fill.level = job.level;
      fill.lastShare = job.lastShare;
      fill.shareReady = job.shareReady;
      fill.adoptOcclusion(job);
      fill.seal(planned);
      SmokePuffs.Draw var1 = job;
      job = fill;
      fill = var1;
      fill.forget();
      fill.veilClear();
      running = true;
      var0.start(JOB);
   }

   static Vector3f[] cameraBasis() {
      return fill.basis;
   }

   static double lastPlanMillis() {
      return planner == null ? 0.0 : lastPlanNanos / 1000000.0;
   }

   private static void report(SmokePuffs.Draw var0, SmokePuffs.Draw var1) {
      lastFill = var0.lastFill;
      lastShare = var0.lastShare;
      lastFloor = var0.lastFloor;
      lastRaw = var0.lastRaw;
      lastLevel = var0.level;
      lastItems = var0.lastItems;
      lastBlobs = var0.lastBlobs;
      lastPlaces = var0.lastPlaces;
      lastRefused = var0.lastRefused;
      lastReused = var0.lastReused;
      lastPlaceMatter = var0.lastPlaceMatter;
      lastVeils = var1.lastVeils;
   }

   static double lastFill() {
      return lastFill;
   }

   static double lastShare() {
      return lastShare;
   }

   static double lastFloor() {
      return lastFloor;
   }

   static double lastRaw() {
      return lastRaw;
   }

   static int lastLevel() {
      return lastLevel;
   }

   static int lastVeils() {
      return lastVeils;
   }

   static int lastItems() {
      return lastItems;
   }

   static int lastBlobs() {
      return lastBlobs;
   }

   static int lastPlaces() {
      return lastPlaces;
   }

   static int lastRefused() {
      return lastRefused;
   }

   static int lastReused() {
      return lastReused;
   }

   static double lastPlaceMatter() {
      return lastPlaceMatter;
   }

   static void resetBudget() {
      for (SmokePuffs.Draw var3 : new SmokePuffs.Draw[]{fill, job}) {
         var3.plans = 0;
         var3.level = 0;
         var3.veilLevel = 0;
         var3.shareReady = false;
      }

      VEIL.veilLevel = 0;
   }

   static void reset() {
      stop();

      for (SmokePuffs.Draw var3 : new SmokePuffs.Draw[]{fill, job}) {
         var3.merges.clear();
         var3.forget();
         var3.veilClear();
      }

      VEIL.veilClear();
      planned.clear();
      shown.clear();
      lastView = null;
      lastOut = null;
      resetBudget();
   }

   private static void stop() {
      if (planner != null) {
         planner.stop();
      }

      if (running) {
         running = false;
         job.record = null;
         job.forget();
         job.veilClear();
      }
   }

   static double clusterFill(FarView var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      double var15 = 1.0 + (var11 - 1.0) * var13;
      int var17 = (int)Math.ceil(var15 - 1.0E-9);
      double var18 = clusterSize(var15);
      double var20 = 1.0 + (1.0 - var18) * 0.5;
      return Math.max(1.0, var17 * var18 * var18) * cover(var0, var1, var3, var5, var7 * var20, var9 * var20);
   }

   static boolean ribbon(
      FarView var0,
      SmokePuffs.Out var1,
      double var2,
      double var4,
      double var6,
      double var8,
      float var10,
      int var11,
      double var12,
      double var14,
      double var16,
      double var18,
      float var20,
      int var21,
      float var22,
      float var23,
      float var24,
      float[] var25
   ) {
      return fill.holdRibbon(var0, var1, var2, var4, var6, var8, var10, var11, var12, var14, var16, var18, var20, var21, var22, var23, var24, var25);
   }

   static SmokeGrid.Sink sink(FarView var0, SmokePuffs.Out var1, SmokeGrid.Source var2, double var3) {
      fill.begin(var0, var1, var2, var3);
      return fill;
   }

   static double lyingShare(double var0, double var2, double var4, double var6) {
      return smoothstep(2.5, 3.5, var0 / var2) * smoothstep(0.7, 1.3, var0 * Math.abs(var4) / Math.max(var2 * var6, 1.0E-12));
   }

   static float opticalShare(float var0, double var1) {
      return (float)(-Math.expm1(var1 * Math.log1p(-Math.min(var0, 0.999999F))));
   }

   static double projected(double var0, double var2, double var4, double var6, double var8) {
      double var10 = var4 * var4 + var6 * var6 + var8 * var8;
      if (!(var10 > 0.0)) {
         return var2;
      } else {
         double var12 = var6 * var6 / var10;
         return Math.sqrt(var2 * var2 * (1.0 - var12) + var0 * var0 * var12);
      }
   }

   static double tubeLevel(double var0, double var2) {
      return Mth.clamp(Math.log(Math.max(1.0, var0 / (1.2 * var2))) / Math.log(2.0), 0.0, 7.0);
   }

   static int tubeDepth(double var0) {
      return (int)Math.ceil(var0 - 1.0E-9);
   }

   static double tubeWeight(int var0, double var1) {
      int var3 = tubeDepth(var1);
      return var3 > 0 && (var0 & 1) == 1 ? var1 - (var3 - 1) : 1.0;
   }

   static double tubeTotal(double var0) {
      int var2 = tubeDepth(var0);
      return var2 == 0 ? 1.0 : (1 << var2 - 1) * (1.0 + var0 - (var2 - 1));
   }

   static double puffDisc(double var0) {
      double var2 = Mth.clamp(var0, 0.0, PUFF_DISCS.length - 1);
      int var4 = Math.min((int)var2, PUFF_DISCS.length - 2);
      return PUFF_DISCS[var4] + (PUFF_DISCS[var4 + 1] - PUFF_DISCS[var4]) * (var2 - var4);
   }

   static double tubeStep(double var0, double var2) {
      double var4 = 0.568 * edge(var2) * var0;
      double var6 = MEANDER_MAX * meander(var0, var2);
      return Math.min(1.2 * var0, Math.sqrt(var4 * var4 - var6 * var6));
   }

   static double meander(double var0, double var2) {
      return Math.min(0.3 * var0, 0.284 * edge(var2) * var0 / MEANDER_MAX);
   }

   static int tube(
      FarView var0,
      SmokePuffs.Out var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22,
      double var24,
      float var26,
      float var27,
      float var28,
      double var29,
      double var31,
      long var33,
      double var35,
      double var37,
      long var39
   ) {
      if (!(var10 + var22 <= 0.0) && var8 > 0.0 && var20 > 0.0) {
         double var41 = var14 - var2;
         double var43 = var16 - var4;
         double var45 = var18 - var6;
         double var47 = Math.sqrt(var41 * var41 + var43 * var43 + var45 * var45);
         if (!(var47 > 0.0)) {
            return 0;
         } else {
            double var49 = Math.min(tubeStep(var8, var10 / (Math.sqrt(Math.PI * 2) * var8)), tubeStep(var20, var22 / (Math.sqrt(Math.PI * 2) * var20))) * var35;
            double var51 = tubeLevel(var47, var49 / 1.2);
            int var53 = tubeDepth(var51);
            int var54 = 1 << var53;
            if (fill.placeCount + var54 > 3000) {
               fill.refused += var54;
               return -(var54 + 1);
            } else {
               double var55 = tubeTotal(var51);
               int var57 = 0;

               for (int var58 = 0; var58 < var54; var58++) {
                  double var59 = tubeWeight(var58, var51);
                  if (!(var59 <= 0.0)) {
                     double var61 = (double)var58 / var54;
                     double var63 = var8 + (var20 - var8) * var61;
                     double var65 = var10 + (var22 - var10) * var61;
                     double var67 = var2 + var41 * var61;
                     double var69 = var4 + var43 * var61;
                     double var71 = var6 + var45 * var61;
                     double var73 = FarFlightView.puffShare(
                        var12 + (var24 - var12) * var61, Math.sqrt(var67 * var67 + var69 * var69 + var71 * var71), var0.pixel()
                     );
                     if (!(var73 <= 0.0)) {
                        double var75 = var65 / (Math.sqrt(Math.PI * 2) * var63);
                        double var77 = var73 * var75;
                        double var79 = var47 * var59 / var55;
                        if (var77 > 0.0 && var79 > 0.0) {
                           double var81 = FxAtlas.puffFrame(var63 / Math.max(var31, 1.0E-6));
                           long var83 = mix(var33 * -7046029254386353131L + ((long)var58 << 7 - var53));
                           double var85 = meander(var63, var77);
                           var57 += fill.holdPlace(
                              var0,
                              var1,
                              var67 + var85 * gauss(var83 >>> 3),
                              var69 + var85 * gauss(var83 >>> 11),
                              var71 + var85 * gauss(var83 >>> 19),
                              var63,
                              var77,
                              var75,
                              var79,
                              var26,
                              var27,
                              var28,
                              var29,
                              var81,
                              var83,
                              var37,
                              3,
                              true,
                              var41 / var47,
                              var43 / var47,
                              var45 / var47,
                              var39
                           );
                        }
                     }
                  }
               }

               return var57;
            }
         }
      } else {
         return 0;
      }
   }

   static float tubeColour(double var0) {
      double var2 = 0.7;
      double var4 = var2 * var2;
      return thick((1.0 - var4) * var0 / (1.0 - var4 * var0), var2 / (1.0 + var2));
   }

   static double tubeShade(double var0) {
      double var2 = 0.7;
      double var4 = var2 * var2;
      return twoStream((1.0 - var4) * var0 / (1.0 - var4 * var0), var2 / (1.0 + var2)) / BAKED_K;
   }

   static double ahead(FarView var0, double var1, double var3, double var5, double var7, double var9) {
      Vector3f var11 = var0.forward();
      double var12 = var1 * var11.x + var3 * var11.y + var5 * var11.z;
      double var14 = Math.sqrt(var7 * var7 * (1.0F - var11.y * var11.y) + var9 * var9 * var11.y * var11.y);
      return smoothstep(1.0 * var14, 2.5 * var14, var12);
   }

   static double front(FarView var0, double var1, double var3, double var5) {
      Vector3f var7 = var0.forward();
      return Mth.clamp((var1 * var7.x + var3 * var7.y + var5 * var7.z - 0.3) / 1.2, 0.0, 1.0);
   }

   private static void veil(
      SmokePuffs.Draw var0,
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      float var19,
      float var20,
      float var21,
      double var22
   ) {
      float var24 = thick(var13, var15, var17, var19);
      float var25 = thick(var13, var15, var17, var20);
      float var26 = thick(var13, var15, var17, var21);
      var0.veilAdd(var0.out, var0.view, var1, var3, var5, var7, var9, var11, var24, var25, var26, var22);
   }

   static double sightDepth(double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16) {
      double var18 = var12 / var6;
      double var20 = var14 / var8;
      double var22 = var16 / var6;
      double var24 = Math.sqrt(var18 * var18 + var20 * var20 + var22 * var22);
      if (!(var24 > 0.0)) {
         return 0.0;
      } else {
         var18 /= var24;
         var20 /= var24;
         var22 /= var24;
         double var26 = var0 / var6;
         double var28 = var2 / var8;
         double var30 = var4 / var6;
         double var32 = var26 * var18 + var28 * var20 + var30 * var22;
         double var34 = Math.max(0.0, var26 * var26 + var28 * var28 + var30 * var30 - var32 * var32);
         return var34 > 100.0 ? 0.0 : var10 * SIGHT / (var6 * var6 * var8 * var24) * Math.exp(-0.5 * var34) * (1.0 + SmokeGrid.erf(var32 * SQRT_HALF));
      }
   }

   static void sightMoments(double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double[] var16) {
      double var17 = var10 / var6;
      double var19 = var12 / var8;
      double var21 = var14 / var6;
      double var23 = Math.sqrt(var17 * var17 + var19 * var19 + var21 * var21);
      var16[0] = var16[1] = 0.0;
      if (var23 > 0.0) {
         double var25 = (var0 / var6 * var17 + var2 / var8 * var19 + var4 / var6 * var21) / var23;
         double var27 = 0.5 * (1.0 + SmokeGrid.erf(var25 * SQRT_HALF));
         double var29 = var27 > 1.0E-12 ? Math.exp(-0.5 * var25 * var25) / Math.sqrt(Math.PI * 2) / var27 : -var25 - 1.0 / var25;
         var16[0] = Math.max(0.0, var25 + var29) / var23;
         var16[1] = Math.max(0.0, 1.0 - var29 * (var29 + var25)) / (var23 * var23);
      }
   }

   static double edge(double var0) {
      return Mth.clamp(Math.sqrt(2.0 * Math.max(0.0, Math.log(Math.max(var0, 1.0E-6) / 0.05))), 1.2, 4.0);
   }

   static float thick(double var0, double var2, double var4, float var6) {
      double var7 = var0 + var2 + var4;
      double var9 = (var0 * SmokeGrid.SOOT_W + var2 * var6 + var4 * SmokeGrid.DROP_W) / var7;
      double var11 = (var0 * SmokeGrid.SOOT_G + var2 * SmokeGrid.DUST_G + var4 * SmokeGrid.DROP_G) / var7;
      return thick(var9, var11);
   }

   static float thick(double var0, double var2) {
      double var4 = Math.sqrt(Math.max((1.0 - var0) / (1.0 - var0 * var2), 0.0));
      return (float)Math.pow(Math.max(0.0, (1.0 - var4) / (1.0 + var4)), 0.45454545454545453);
   }

   static double deltaK(double var0, double var2) {
      double var4 = var2 * var2;
      return twoStream((1.0 - var4) * var0 / (1.0 - var4 * var0), var2 / (1.0 + var2));
   }

   static double twoStream(double var0, double var2) {
      return Math.sqrt(Math.max(3.0 * (1.0 - var0) * (1.0 - var0 * var2), 0.0));
   }

   static double shade(double var0, double var2, double var4, float var6) {
      double var7 = var0 + var2 + var4;
      if (!(var7 > 0.0)) {
         return BAKED_K;
      } else {
         double var9 = (var0 * SmokeGrid.SOOT_W + var2 * var6 + var4 * SmokeGrid.DROP_W) / var7;
         double var11 = (var0 * SmokeGrid.SOOT_G + var2 * SmokeGrid.DUST_G + var4 * SmokeGrid.DROP_G) / var7;
         return twoStream(var9, var11);
      }
   }

   static long cell(double var0, double var2, double var4, double var6, double var8, int var10) {
      int var11 = Math.getExponent(Math.max(var6, 0.001));
      double var12 = Math.scalb(var8, var11);
      return mix(mix(mix(mix(var10 * 4096L + var11) + (long)Math.floor(var0 / var12)) + (long)Math.floor(var2 / var12)) + (long)Math.floor(var4 / var12));
   }

   private static long mix(long var0) {
      var0 = (var0 ^ var0 >>> 30) * -4658895280553007687L;
      var0 = (var0 ^ var0 >>> 27) * -7723592293110705685L;
      return var0 ^ var0 >>> 31;
   }

   private static double unit(long var0) {
      return (var0 & 16777215L) / 1.6777216E7;
   }

   private static double gauss(long var0) {
      return (unit(var0) + unit(var0 >>> 24) + unit(var0 >>> 40) - 1.5) * 1.15;
   }

   private static double smoothstep(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   private static final class Cells {
      private long[] keys = new long[1024];
      private int[] values = new int[1024];
      private int size;

      Cells() {
         Arrays.fill(this.values, -1);
      }

      void clear() {
         if (this.size != 0) {
            Arrays.fill(this.values, -1);
            this.size = 0;
         }
      }

      int get(long var1) {
         int var3 = this.keys.length - 1;

         for (int var4 = (int)SmokePuffs.mix(var1) & var3; this.values[var4] >= 0; var4 = var4 + 1 & var3) {
            if (this.keys[var4] == var1) {
               return this.values[var4];
            }
         }

         return -1;
      }

      void put(long var1, int var3) {
         if (2 * (this.size + 1) > this.keys.length) {
            this.grow();
         }

         int var4 = this.keys.length - 1;

         int var5;
         for (var5 = (int)SmokePuffs.mix(var1) & var4; this.values[var5] >= 0; var5 = var5 + 1 & var4) {
            if (this.keys[var5] == var1) {
               this.values[var5] = var3;
               return;
            }
         }

         this.keys[var5] = var1;
         this.values[var5] = var3;
         this.size++;
      }

      private void grow() {
         long[] var1 = this.keys;
         int[] var2 = this.values;
         this.keys = new long[2 * var1.length];
         this.values = new int[2 * var1.length];
         Arrays.fill(this.values, -1);
         this.size = 0;

         for (int var3 = 0; var3 < var1.length; var3++) {
            if (var2[var3] >= 0) {
               this.put(var1[var3], var2[var3]);
            }
         }
      }
   }

   private static final class Draw implements SmokeGrid.Sink {
      private final double[] point = new double[2];
      FarView view;
      SmokePuffs.Out out;
      private SmokeGrid.Source source;
      private double age;
      private double sprayAge;
      private long seed;
      private boolean glow;
      private boolean sprays;
      private int index;
      private SmokeGrid.Look look = SmokeGrid.Look.SMOKE;
      private double lookFrame;
      private final FarFlightView.Tube a = new FarFlightView.Tube();
      private final FarFlightView.Tube b = new FarFlightView.Tube();
      private final float[] joint = new float[3];
      private double[] held = new double[272];
      private int holding;
      private int from;
      private boolean[] merged = new boolean[16];
      private SmokeGrid.Source[] ctxSource = new SmokeGrid.Source[8];
      private SmokePuffs.Out[] ctxOut = new SmokePuffs.Out[8];
      private FarView[] ctxView = new FarView[8];
      private double[] ctxAge = new double[8];
      private double[] ctxSprayAge = new double[8];
      private long[] ctxSeed = new long[8];
      private boolean[] ctxSprays = new boolean[8];
      private double[] ctxVis = new double[8];
      private int contexts;
      private int ctx;
      @Nullable
      SmokePuffs.Recording record;
      final Vector3f[] basis = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f()};
      private double[] places = new double[1344];
      private long[] placeSeed = new long[64];
      private long[] placeTube = new long[64];
      private boolean[] placeGone = new boolean[64];
      private int placeCount;
      private FarView[] placeView = new FarView[4];
      private SmokePuffs.Out[] placeOut = new SmokePuffs.Out[4];
      private int placeContexts;
      private double[] ribbons = new double[336];
      private int ribbonCount;
      private int[] ribbonEntry = new int[16];
      private final FarSprites.RibbonShape shape = new FarSprites.RibbonShape();
      private final float[] ribbonJoint = new float[3];
      private final float[] materials = new float[128];
      private int materialCount;
      private int[] blobEntry = new int[16];
      private int[] placeEntry = new int[64];
      private int[] dirty = new int[64];
      private boolean[] isDirty = new boolean[64];
      private final SmokePuffs.Cells cells = new SmokePuffs.Cells();
      private final SmokePuffs.TubeGroups groups = new SmokePuffs.TubeGroups();
      private double[] veils = new double[80];
      private boolean[] veilGone = new boolean[8];
      private int veilCount;
      private int veilLevel;
      @Nullable
      private SmokePuffs.Out veilOut;
      private FarView veilView;
      private final SmokePuffs.Veil veil = new SmokePuffs.Veil();
      double lastFill;
      double lastFloor;
      double lastRaw;
      double lastShare = 1.0;
      int level;
      int lastVeils;
      int lastItems;
      int lastBlobs;
      int lastPlaces;
      int lastRefused;
      int refused;
      int lastReused;
      double lastPlaceMatter;
      double placeMatter;
      private boolean planning;
      private double share = 1.0;
      private boolean shareReady;
      private int current;
      private double floor;
      private final IdentityHashMap<SmokeGrid.Source, SmokePuffs.Draw.Merged> merges = new IdentityHashMap<>();
      private long frame;
      private int reused;
      private FarView[] planView = new FarView[64];
      private double[] plan = new double[384];
      private double[] planCover0 = new double[64];
      private double[] planShown = new double[64];
      private double[] planVeil = new double[64];
      private double[] planOpacity = new double[64];
      private double[] planSeen = new double[64];
      private int[] planOwner = new int[64];
      private boolean[] planNear = new boolean[64];
      private boolean[] planDead = new boolean[64];
      private long[] planSeed = new long[64];
      private double[] planGrow = new double[64];
      private double[] planOffV = new double[64];
      private double[] planFlat = new double[64];
      private boolean[] planPlace = new boolean[64];
      private int plans;
      private final double[] flat = new double[12];
      private long[] order = new long[64];
      private static final int OCCLUSION_BASE_CELLS = 48;
      private static final int OCCLUSION_VIEW_CELLS = 24;
      private static final int OCCLUSION_MAX_CELLS = 256;
      private int occlusionCells = 48;
      private int occlusionSide = this.occlusionCells + 1;
      private int occlusionFace = this.occlusionSide * this.occlusionSide;
      private static final double OCCLUSION_CORE = 0.6;
      private static final double OCCLUSION_INNER = 0.8;
      private double[] occlusion = new double[6 * this.occlusionFace];
      private double[] occlusionRays = this.occlusionRays();
      private long[] occlusionNodes = new long[words(6 * this.occlusionFace)];
      private double cellU;
      private double cellV;
      private static final int CONCEAL_FIELDS = 14;
      private double[] concealFrame = new double[896];
      private static final double[] RING_X = new double[]{
         1.0, 0.7071067811865476, 0.0, -0.7071067811865476, -1.0, -0.7071067811865476, 0.0, 0.7071067811865476
      };
      private static final double[] RING_Y = new double[]{
         0.0, 0.7071067811865476, 1.0, 0.7071067811865476, 0.0, -0.7071067811865476, -1.0, -0.7071067811865476
      };

      void begin(FarView var1, SmokePuffs.Out var2, SmokeGrid.Source var3, double var4) {
         this.close();
         this.view = var1;
         this.out = var2;
         this.source = var3;
         double var6 = var3.puffGrowth(var4);
         this.age = FxAtlas.puffFrame(var6);
         this.sprayAge = FxAtlas.sprayFrame(var6);
         this.seed = var3.seed();
         this.glow = var3.drawsGlow();
         this.sprays = var3.sprayClubs(var4);
         this.index = 0;
         this.look = SmokeGrid.Look.SMOKE;
         this.lookFrame = 0.0;
         if (this.contexts == this.ctxSource.length) {
            int var8 = 2 * this.contexts;
            this.ctxSource = Arrays.copyOf(this.ctxSource, var8);
            this.ctxOut = Arrays.copyOf(this.ctxOut, var8);
            this.ctxView = Arrays.copyOf(this.ctxView, var8);
            this.ctxAge = Arrays.copyOf(this.ctxAge, var8);
            this.ctxSprayAge = Arrays.copyOf(this.ctxSprayAge, var8);
            this.ctxSeed = Arrays.copyOf(this.ctxSeed, var8);
            this.ctxSprays = Arrays.copyOf(this.ctxSprays, var8);
            this.ctxVis = Arrays.copyOf(this.ctxVis, var8);
         }

         this.ctxSource[this.contexts] = var3;
         this.ctxVis[this.contexts] = 0.0;
         var3.visibility(this.ctxVis, this.contexts);
         this.ctxOut[this.contexts] = var2;
         this.ctxView[this.contexts] = var1;
         this.ctxAge[this.contexts] = this.age;
         this.ctxSprayAge[this.contexts] = this.sprayAge;
         this.ctxSeed[this.contexts] = this.seed;
         this.ctxSprays[this.contexts] = this.sprays;
         this.contexts++;
         this.from = this.holding;
         this.joint[0] = Float.NaN;
      }

      @Override
      public void look(SmokeGrid.Look var1, double var2) {
         this.look = var1;
         this.lookFrame = var2;
      }

      @Override
      public void tube(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         double var17,
         double var19,
         double var21,
         double var23,
         double var25,
         double var27,
         float var29,
         float var30,
         float var31,
         double var32,
         double var34,
         double var36
      ) {
         int var38 = this.index++;
         double var39 = SmokePuffs.smokeShare(this.glow, var32, this.view.skyLuminance());
         if (var39 <= 0.0) {
            this.joint[0] = Float.NaN;
         } else {
            double var41 = this.source.visible(var3, 3.0 * Math.max(var7, var9));
            double var43 = this.source.visible(var17, 3.0 * Math.max(var21, var23));
            var11 *= var41;
            var13 *= var41;
            var25 *= var43;
            var27 *= var43;
            if (!(var11 + var25 + var13 + var27 <= 0.0) && var7 > 0.0 && var9 > 0.0 && var21 > 0.0 && var23 > 0.0) {
               double var45 = SmokeGrid.dustK(var29, var30, var31);
               double var47 = 10000.0 * var11 + var45 * var13;
               double var49 = 10000.0 * var25 + var45 * var27;
               double var51 = 10000.0 * (var11 + var25);
               double var53 = var45 * (var13 + var27);
               Vec3 var55 = this.view.camera();
               this.end(this.a, var1 - var55.x, var3 - var55.y, var5 - var55.z, Math.sqrt(var7 * var9), var47, var39);
               this.end(this.b, var15 - var55.x, var17 - var55.y, var19 - var55.z, Math.sqrt(var21 * var23), var49, var39);
               float var56 = SmokePuffs.thick(var51, var53, 0.0, var29);
               float var57 = SmokePuffs.thick(var51, var53, 0.0, var30);
               float var58 = SmokePuffs.thick(var51, var53, 0.0, var31);
               float var59 = 0.76F;
               double var60 = SmokePuffs.shade(var51, var53, 0.0, var30) / SmokePuffs.BAKED_K;
               int var62 = FarFlightView.line(
                  this.view,
                  this.out,
                  this.a,
                  this.b,
                  var56 * var59,
                  var57 * var59,
                  var58 * var59,
                  var56,
                  var57,
                  var58,
                  var60,
                  var36,
                  SmokePuffs.mix(this.seed * -7046029254386353131L + var38),
                  1099511627776L + this.contexts - 1L,
                  this.joint
               );
               if (var62 != 2) {
                  this.joint[0] = Float.NaN;
               }
            } else {
               this.joint[0] = Float.NaN;
            }
         }
      }

      private void end(FarFlightView.Tube var1, double var2, double var4, double var6, double var8, double var10, double var12) {
         double var14 = var10 / (Math.sqrt(Math.PI * 2) * var8);
         double var16 = Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
         double var18 = TrailModel.width(var14, var8);
         FarFlightView.ribbon(var18, var16, this.view.pixel(), this.point);
         float var20 = var18 > 0.0 ? (float)(var12 * (1.0 - Math.exp(-var14)) * this.point[1] * this.view.air(var16, var4)) : 0.0F;
         var1.set(var2, var4, var6, var8, var10, var18, this.point[0], var20, SmokePuffs.OPEN_SKY).shown = var12;
      }

      @Override
      public void segment(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         double var17,
         double var19,
         double var21,
         float var23,
         float var24,
         float var25,
         double var26,
         double var28
      ) {
         int var30 = this.index++;
         double var31 = SmokePuffs.smokeShare(this.glow, var26, this.view.skyLuminance());
         if (!(var31 <= 0.0) && !(var17 + var19 + var21 <= 0.0) && var13 > 0.0 && var15 > 0.0) {
            double var33 = 2.0 * Math.sqrt(var7 * var7 + var9 * var9 + var11 * var11);
            int var35 = (int)Math.min(16.0, Math.max(1.0, Math.ceil(var33 / (1.2 * Math.min(var13, var15)))));

            for (int var36 = 0; var36 < var35; var36++) {
               double var37 = var35 == 1 ? 0.0 : (var36 + 0.5) / var35 * 2.0 - 1.0;
               this.hold(
                  var1 + var7 * var37,
                  var3 + var9 * var37,
                  var5 + var11 * var37,
                  var13,
                  var15,
                  var17 / var35,
                  var19 / var35,
                  var21 / var35,
                  var23,
                  var24,
                  var25,
                  var30 * 16 + var36,
                  var31,
                  var35 > 1
               );
            }
         }
      }

      private void hold(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         float var17,
         float var18,
         float var19,
         int var20,
         double var21,
         boolean var23
      ) {
         if (this.holding * 17 + 17 > this.held.length) {
            this.held = Arrays.copyOf(this.held, 2 * this.held.length);
         }

         int var24 = this.holding++ * 17;
         this.held[var24] = var1;
         this.held[var24 + 1] = var3;
         this.held[var24 + 2] = var5;
         this.held[var24 + 3] = var7;
         this.held[var24 + 4] = var9;
         this.held[var24 + 5] = var11;
         this.held[var24 + 6] = var13;
         this.held[var24 + 7] = var15;
         this.held[var24 + 8] = var17;
         this.held[var24 + 9] = var18;
         this.held[var24 + 10] = var19;
         this.held[var24 + 11] = var20;
         this.held[var24 + 12] = this.contexts - 1;
         this.held[var24 + 13] = var21;
         this.held[var24 + 14] = var23 ? 1.0 : 0.0;
         this.held[var24 + 15] = this.look.ordinal();
         this.held[var24 + 16] = this.lookFrame;
      }

      private void close() {
         int var1 = this.holding - this.from;
         if (var1 > 0) {
            if (this.merged.length < this.holding) {
               this.merged = Arrays.copyOf(this.merged, 2 * this.holding);
            }

            int var2 = this.from * 17;
            int var3 = var1 * 17;
            int var4 = var2 + var3;
            double var5 = this.held[var2 + 12];

            for (int var7 = var2 + 12; var7 < var4; var7 += 17) {
               this.held[var7] = -1.0;
            }

            SmokePuffs.Draw.Merged var9 = this.merges.computeIfAbsent(this.ctxSource[(int)var5], var0 -> new SmokePuffs.Draw.Merged());
            if (var9.count == var1 && Arrays.equals(this.held, var2, var4, var9.in, 0, var3)) {
               System.arraycopy(var9.out, 0, this.held, var2, var3);
               System.arraycopy(var9.gone, 0, this.merged, this.from, var1);
               this.reused++;
            } else {
               if (var9.in.length < var3) {
                  var9.in = new double[var3];
                  var9.out = new double[var3];
                  var9.gone = new boolean[var1];
               }

               System.arraycopy(this.held, var2, var9.in, 0, var3);
               Arrays.fill(this.merged, this.from, this.holding, false);
               SmokePuffs.merge(this.held, this.from, this.holding, this.merged, 10000.0, SmokeGrid.DROP_K);
               System.arraycopy(this.held, var2, var9.out, 0, var3);
               System.arraycopy(this.merged, this.from, var9.gone, 0, var1);
               var9.count = var1;
            }

            var9.frame = this.frame;

            for (int var8 = var2 + 12; var8 < var4; var8 += 17) {
               this.held[var8] = var5;
            }

            this.from = this.holding;
         }
      }

      private void plan() {
         this.close();
         this.lastReused = this.reused;
         this.reused = 0;
         this.merges.values().removeIf(var1x -> var1x.frame != this.frame);
         this.frame++;
         this.thin();
         if (this.blobEntry.length < this.holding) {
            this.blobEntry = new int[2 * this.holding];
         }

         if (this.placeEntry.length < this.placeCount) {
            this.placeEntry = new int[2 * this.placeCount];
         }

         Arrays.fill(this.blobEntry, 0, this.holding, -1);
         Arrays.fill(this.placeEntry, 0, this.placeCount, -1);
         this.groups.reset();

         for (int var1 = 0; var1 < this.placeCount; var1++) {
            this.groups.add(var1, this.placeTube[var1]);
         }

         this.planning = true;
         this.floor = 0.0;
         this.plans = 0;

         for (int var2 = 0; var2 < this.holding; var2++) {
            if (!this.merged[var2]) {
               this.held(var2);
            }
         }

         for (int var3 = 0; var3 < this.placeCount; var3++) {
            this.place(var3);
         }

         this.planRibbons();
         this.lastRaw = this.floor;
         this.lastBlobs = this.holding;
         this.lastPlaces = this.placeCount;
         this.lastRefused = this.refused;
         this.lastPlaceMatter = this.placeMatter;
      }

      void flush() {
         this.plan();
         double var1 = SmokePuffs.budget;
         if (this.lastRaw > var1) {
            this.conceal(var1);
         }

         int var3 = this.level;
         this.level = 0;
         if (this.floor > var1 || var3 > 0 && this.floor > 0.8 * var1) {
            while (this.level < 3 && (this.floor > var1 || this.level < var3 && this.floor > 0.8 * var1)) {
               this.mergeLevel(this.level++);
            }
         }

         if (this.floor > 0.85 * var1) {
            this.fit(var1);
         }

         double var4 = this.shareReady ? this.drawn(this.lastShare) : 0.0;
         double var6 = this.shareReady && var4 > var1 ? Math.max(this.floor, 0.8 * var1) : var1;
         double var8 = 1.0;
         if (this.planned(1.0) > var6) {
            double var10 = 0.0;
            double var12 = 1.0;

            for (int var14 = 0; var14 < 16; var14++) {
               double var15 = 0.5 * (var10 + var12);
               if (this.planned(var15) > var6) {
                  var12 = var15;
               } else {
                  var10 = var15;
               }
            }

            var8 = var10;
         }

         for (int var17 = 0; var17 < 24 && var8 > 0.0 && this.drawn(var8) > var6; var17++) {
            var8 = var17 < 23 ? 0.8 * var8 : 0.0;
         }

         if (this.shareReady && var4 <= var1 && (var8 <= this.lastShare || this.drawn(var8) > 0.8 * var1)) {
            var8 = this.lastShare;
         }

         this.planning = false;
         this.share = var8;

         for (int var18 = 0; var18 < this.holding; var18++) {
            if (!this.merged[var18]) {
               this.held(var18);
            }
         }

         for (int var19 = 0; var19 < this.placeCount; var19++) {
            if (!this.placeGone[var19]) {
               this.place(var19);
            }
         }

         this.drawRibbons();
         this.lastFill = this.drawn(var8);
         this.lastFloor = this.floor;
         this.lastShare = var8;
         this.shareReady = true;
         this.lastItems = 0;

         for (int var20 = 0; var20 < this.plans; var20++) {
            if (!this.planDead[var20] && this.planVeil[var20] < 1.0) {
               this.lastItems++;
            }
         }

         this.share = 1.0;
         this.forget();
         this.veilFlush();
      }

      private void thin() {
         int var1 = this.compact();

         for (int var2 = 0; var1 > 2000 && var2 < 3; var2++) {
            double var3 = 0.5 * (1 << var2);
            this.cells.clear();

            for (int var5 = 0; var5 < this.holding; var5++) {
               if (!this.merged[var5]) {
                  int var6 = var5 * 17;
                  boolean var7 = this.wet(var6);
                  long var8 = SmokePuffs.cell(
                     this.held[var6],
                     this.held[var6 + 1],
                     this.held[var6 + 2],
                     3.0 * Math.max(this.held[var6 + 3], this.held[var6 + 4]),
                     var3,
                     this.kind(var6, var7)
                  );
                  int var10 = this.cells.get(var8);
                  if (var10 < 0) {
                     this.cells.put(var8, var5);
                  } else {
                     SmokePuffs.absorb(this.held, var10 * 17, var6, 10000.0, SmokeGrid.DROP_K);
                     if (var7) {
                        this.round(var10 * 17);
                     }

                     this.merged[var5] = true;
                     var1--;
                  }
               }
            }
         }

         if (var1 > 2000) {
            int var20 = 0;

            for (int var21 = 0; var21 < this.holding; var21++) {
               if (!this.merged[var21]) {
                  int var4 = var21 * 17;
                  Vec3 var23 = this.ctxView[(int)this.held[var4 + 12]].camera();
                  double var24 = 10000.0 * this.held[var4 + 5]
                     + SmokeGrid.dustK((float)this.held[var4 + 8], (float)this.held[var4 + 9], (float)this.held[var4 + 10]) * this.held[var4 + 6]
                     + SmokeGrid.DROP_K * this.held[var4 + 7];
                  double var25 = this.held[var4 + 3];
                  double var26 = var25 * Math.max(var25, this.held[var4 + 4]);
                  double var12 = this.held[var4] - var23.x;
                  double var14 = this.held[var4 + 1] - var23.y;
                  double var16 = this.held[var4 + 2] - var23.z;
                  double var18 = this.held[var4 + 13]
                     * -Math.expm1(-var24 / ((Math.PI * 2) * var26))
                     * var26
                     / Math.max(var12 * var12 + var14 * var14 + var16 * var16, var26);
                  if (var20 == this.order.length) {
                     this.order = Arrays.copyOf(this.order, 2 * var20);
                  }

                  this.order[var20++] = (long)Float.floatToIntBits((float)(2.0 - Math.min(1.0, var18))) << 32 | var21;
               }
            }

            Arrays.sort(this.order, 0, var20);

            for (int var22 = 2000; var22 < var20; var22++) {
               this.merged[(int)this.order[var22]] = true;
            }
         }

         this.compact();
      }

      private int compact() {
         int var1 = 0;

         for (int var2 = 0; var2 < this.holding; var2++) {
            if (!this.merged[var2]) {
               if (var1 != var2) {
                  System.arraycopy(this.held, var2 * 17, this.held, var1 * 17, 17);
               }

               this.merged[var1++] = false;
            }
         }

         this.holding = this.from = var1;
         return var1;
      }

      void forget() {
         this.holding = this.from = this.contexts = this.placeCount = this.placeContexts = this.materialCount = this.plans = this.ribbonCount = this.refused = 0;
         this.placeMatter = 0.0;
         Arrays.fill(this.ctxSource, null);
         Arrays.fill(this.ctxOut, null);
         Arrays.fill(this.ctxView, null);
         Arrays.fill(this.planView, null);
         Arrays.fill(this.placeView, null);
         Arrays.fill(this.placeOut, null);
      }

      private void planCluster(
         FarView var1,
         double var2,
         double var4,
         double var6,
         double var8,
         double var10,
         double var12,
         boolean var14,
         double var15,
         double var17,
         long var19,
         double var21,
         double var23,
         double var25,
         boolean var27
      ) {
         if (this.plans == this.planView.length) {
            int var28 = 2 * this.plans;
            this.planView = Arrays.copyOf(this.planView, var28);
            this.plan = Arrays.copyOf(this.plan, 6 * var28);
            this.planCover0 = Arrays.copyOf(this.planCover0, var28);
            this.planShown = Arrays.copyOf(this.planShown, var28);
            this.planVeil = Arrays.copyOf(this.planVeil, var28);
            this.planOpacity = Arrays.copyOf(this.planOpacity, var28);
            this.planSeen = Arrays.copyOf(this.planSeen, var28);
            this.planOwner = Arrays.copyOf(this.planOwner, var28);
            this.planNear = Arrays.copyOf(this.planNear, var28);
            this.planDead = Arrays.copyOf(this.planDead, var28);
            this.planSeed = Arrays.copyOf(this.planSeed, var28);
            this.planGrow = Arrays.copyOf(this.planGrow, var28);
            this.planOffV = Arrays.copyOf(this.planOffV, var28);
            this.planFlat = Arrays.copyOf(this.planFlat, var28);
            this.planPlace = Arrays.copyOf(this.planPlace, var28);
         }

         this.planView[this.plans] = var1;
         int var31 = 6 * this.plans;
         this.plan[var31] = var2;
         this.plan[var31 + 1] = var4;
         this.plan[var31 + 2] = var6;
         this.plan[var31 + 3] = var8;
         this.plan[var31 + 4] = var10;
         this.plan[var31 + 5] = var12;
         this.planSeed[this.plans] = var19;
         this.planGrow[this.plans] = var21;
         this.planOffV[this.plans] = var23;
         this.planFlat[this.plans] = var25;
         this.planPlace[this.plans] = var27;
         double var29 = this.drawnFill(this.plans, 0.0);
         this.planCover0[this.plans] = var29;
         this.planShown[this.plans] = var17;
         this.planOpacity[this.plans] = var15;
         this.planSeen[this.plans] = 1.0;
         this.planOwner[this.plans] = this.current;
         this.planVeil[this.plans] = 0.0;
         this.planNear[this.plans] = var14;
         this.planDead[this.plans] = false;
         if (this.current >= 0) {
            this.blobEntry[this.current] = this.plans;
         } else if (this.current != Integer.MIN_VALUE) {
            this.placeEntry[~this.current] = this.plans;
         }

         this.floor += var29;
         this.plans++;
      }

      private void drop(int var1) {
         if (var1 >= 0 && !this.planDead[var1]) {
            this.planDead[var1] = true;
            if (this.planVeil[var1] < 1.0) {
               this.floor = this.floor - this.planCover0[var1];
            }
         }
      }

      private double planned(double var1) {
         double var3 = 0.0;

         for (int var5 = 0; var5 < this.plans; var5++) {
            if (!this.planDead[var5] && !(this.planVeil[var5] >= 1.0)) {
               int var6 = 6 * var5;
               var3 += !(this.plan[var6 + 5] <= 1.0) && !(1.0 + (this.plan[var6 + 5] - 1.0) * var1 <= 1.000000001)
                  ? SmokePuffs.clusterFill(
                     this.planView[var5],
                     this.plan[var6],
                     this.plan[var6 + 1],
                     this.plan[var6 + 2],
                     this.plan[var6 + 3],
                     this.plan[var6 + 4],
                     this.plan[var6 + 5],
                     var1
                  )
                  : this.planCover0[var5];
            }
         }

         return var3;
      }

      private double drawnFill(int var1, double var2) {
         int var4 = 6 * var1;
         FarView var5 = this.planView[var1];
         double var6 = this.plan[var4];
         double var8 = this.plan[var4 + 1];
         double var10 = this.plan[var4 + 2];
         double var12 = this.plan[var4 + 3];
         double var14 = this.plan[var4 + 4];
         double var16 = this.plan[var4 + 5];
         double var18 = this.planGrow[var1];
         double var20 = 1.0 + (var16 - 1.0) * var2;
         int var22 = (int)Math.ceil(var20 - 1.0E-9);
         double var23 = SmokePuffs.clusterSize(var20);
         double var25 = 1.0 - var23;
         double var27 = var12 / var18;
         double var29 = 0.0;

         for (int var31 = 0; var31 < var22; var31++) {
            long var32 = SmokePuffs.mix(this.planSeed[var1] + var31 * 7146057691288625177L);
            double var34 = SmokePuffs.clubScale(var20, var32, this.planPlace[var1]);
            double var36 = SmokePuffs.clubOffset(this.planSeed[var1], var31, 0) * var25 * var27 * 0.5;
            double var38 = (1.0 - this.planFlat[var1]) * SmokePuffs.clubOffset(this.planSeed[var1], var31, 7) * var25 * this.planOffV[var1] * 0.5;
            double var40 = SmokePuffs.clubOffset(this.planSeed[var1], var31, 14) * var25 * var27 * 0.5;
            double var42 = var6 + var36;
            double var44 = var8 + var38;
            double var46 = var10 + var40;
            if (this.planFlat[var1] > 0.0) {
               var29 += this.flatFill(var5, var42, var44, var46, var12 * var34, var12 * var34, SmokePuffs.clubAngle(var32));
            }

            if (this.planFlat[var1] < 1.0) {
               PuffGeometry.face(var42, var44, var46, var12 * var34, var14 * var34, this.flat);
               var29 += SmokePuffs.polygonFill(var5, this.flat);
            }
         }

         return var29;
      }

      private double flatFill(FarView var1, double var2, double var4, double var6, double var8, double var10, double var12) {
         PuffGeometry.flat(var2, var4, var6, var8, var10, var12, this.flat);
         return SmokePuffs.polygonFill(var1, this.flat);
      }

      private double drawn(double var1) {
         double var3 = 0.0;

         for (int var5 = 0; var5 < this.plans; var5++) {
            if (!this.planDead[var5] && this.planVeil[var5] < 1.0) {
               var3 += var1 != 0.0 && !(this.plan[6 * var5 + 5] <= 1.0) ? this.drawnFill(var5, var1) : this.planCover0[var5];
            }
         }

         return var3;
      }

      void adoptOcclusion(SmokePuffs.Draw var1) {
         if (var1.occlusionCells != this.occlusionCells) {
            this.occlusionCells = var1.occlusionCells;
            this.occlusionSide = this.occlusionCells + 1;
            this.occlusionFace = this.occlusionSide * this.occlusionSide;
            if (this.occlusion.length < 6 * this.occlusionFace) {
               this.occlusion = new double[6 * this.occlusionFace];
               this.occlusionNodes = new long[words(6 * this.occlusionFace)];
            }

            this.occlusionRays = this.occlusionRays();
         }
      }

      private void configureOcclusion() {
         double var1 = 24.0 / Math.tan(this.view.edge());
         int var3 = 48;

         while (var3 < 256 && var3 < var1) {
            var3 = Math.min(256, 2 * var3);
         }

         if ((var3 >= this.occlusionCells || !(var1 > 0.8 * var3)) && var3 != this.occlusionCells) {
            this.occlusionCells = var3;
            this.occlusionSide = var3 + 1;
            this.occlusionFace = this.occlusionSide * this.occlusionSide;
            if (this.occlusion.length < 6 * this.occlusionFace) {
               this.occlusion = new double[6 * this.occlusionFace];
               this.occlusionNodes = new long[words(6 * this.occlusionFace)];
            }

            this.occlusionRays = this.occlusionRays();
         }
      }

      private static int words(int var0) {
         return var0 + 63 >>> 6;
      }

      private int nextNode(int var1, int var2) {
         if (var1 > var2) {
            return -1;
         } else {
            int var3 = var1 >>> 6;
            int var4 = var2 >>> 6;

            long var5;
            for (var5 = this.occlusionNodes[var3] & -1L << var1; var5 == 0L; var5 = this.occlusionNodes[var3]) {
               if (++var3 > var4) {
                  return -1;
               }
            }

            int var7 = var3 << 6 | Long.numberOfTrailingZeros(var5);
            return var7 <= var2 ? var7 : -1;
         }
      }

      private double[] occlusionRays() {
         double[] var1 = this.occlusionRays;
         if (var1 == null || var1.length < 18 * this.occlusionFace) {
            var1 = new double[18 * this.occlusionFace];
         }

         for (int var2 = 0; var2 < 6; var2++) {
            for (int var3 = 0; var3 < this.occlusionSide; var3++) {
               for (int var4 = 0; var4 < this.occlusionSide; var4++) {
                  double var5 = 2.0 * var4 / this.occlusionCells - 1.0;
                  double var7 = 2.0 * var3 / this.occlusionCells - 1.0;
                  double var9 = (var2 & 1) == 0 ? 1.0 : -1.0;
                  int var11 = var2 / 2;
                  int var12 = 3 * (var2 * this.occlusionFace + var3 * this.occlusionSide + var4);
                  var1[var12] = var11 == 0 ? var9 : var5;
                  var1[var12 + 1] = var11 == 0 ? var5 : (var11 == 1 ? var9 : var7);
                  var1[var12 + 2] = var11 == 2 ? var9 : var7;
               }
            }
         }

         return var1;
      }

      private int occlusionCell(double var1, double var3, double var5) {
         double var7 = Math.abs(var1);
         double var9 = Math.abs(var3);
         double var11 = Math.abs(var5);
         double var13 = Math.max(var7, Math.max(var9, var11));
         if (!(var13 > 0.0)) {
            return -1;
         } else {
            int var15 = var13 == var7 ? (var1 > 0.0 ? 0 : 1) : (var13 == var9 ? (var3 > 0.0 ? 2 : 3) : (var5 > 0.0 ? 4 : 5));
            double var16 = (var15 < 2 ? var3 : var1) / var13;
            double var18 = (var15 < 4 ? var5 : var3) / var13;
            double var20 = Mth.clamp((var16 + 1.0) * 0.5 * this.occlusionCells, 0.0, this.occlusionCells);
            double var22 = Mth.clamp((var18 + 1.0) * 0.5 * this.occlusionCells, 0.0, this.occlusionCells);
            int var24 = Math.min((int)var20, this.occlusionCells - 1);
            int var25 = Math.min((int)var22, this.occlusionCells - 1);
            this.cellU = var20 - var24;
            this.cellV = var22 - var25;
            return var15 * this.occlusionFace + var25 * this.occlusionSide + var24;
         }
      }

      private double occlusion(double var1, double var3, double var5) {
         int var7 = this.occlusionCell(var1, var3, var5);
         if (var7 < 0) {
            return 0.0;
         } else {
            double var8 = this.cellU;
            double var10 = this.cellV;
            return Math.min(
               12.0,
               (1.0 - var10) * ((1.0 - var8) * this.occlusion[var7] + var8 * this.occlusion[var7 + 1])
                  + var10 * ((1.0 - var8) * this.occlusion[var7 + this.occlusionSide] + var8 * this.occlusion[var7 + this.occlusionSide + 1])
            );
         }
      }

      private void reserveOcclusion(int var1, int var2) {
         int var3 = 6 * var1;
         int var4 = 14 * var2;
         double var5 = this.plan[var3];
         double var7 = this.plan[var3 + 1];
         double var9 = this.plan[var3 + 2];
         double var11 = Math.hypot(var5, var9);
         double var13 = Math.hypot(var11, var7);
         double var15 = var5 / var13;
         double var17 = var7 / var13;
         double var19 = var9 / var13;
         double var21 = var11 > 1.0E-9 ? var9 / var11 : 1.0;
         double var23 = var11 > 1.0E-9 ? -var5 / var11 : 0.0;
         double var25 = var17 * var23;
         double var27 = var19 * var21 - var15 * var23;
         double var29 = -var17 * var21;
         double var31 = this.planPlace[var1] ? SmokePuffs.clubScale(1.0, SmokePuffs.mix(this.planSeed[var1]), true) : 1.0;
         double var33 = 0.6 * this.plan[var3 + 3] * var31;
         double var35 = 0.6 * this.plan[var3 + 4] * var31;
         double[] var37 = this.concealFrame;
         var37[var4] = var5;
         var37[var4 + 1] = var7;
         var37[var4 + 2] = var9;
         var37[var4 + 3] = var13;
         var37[var4 + 4] = var15;
         var37[var4 + 5] = var17;
         var37[var4 + 6] = var19;
         var37[var4 + 7] = var21;
         var37[var4 + 8] = var23;
         var37[var4 + 9] = var25;
         var37[var4 + 10] = var27;
         var37[var4 + 11] = var29;
         var37[var4 + 12] = var33;
         var37[var4 + 13] = var35;
         this.reserve(var5, var7, var9);
         if (!this.planNear[var1] && !(this.planFlat[var1] > 0.0)) {
            for (int var38 = 0; var38 < 8; var38++) {
               double var39 = var33 * RING_X[var38];
               double var41 = var35 * RING_Y[var38];
               this.reserve(var5 + var39 * var21 + var41 * var25, var7 + var41 * var27, var9 + var39 * var23 + var41 * var29);
            }
         }
      }

      private void reserve(double var1, double var3, double var5) {
         int var7 = this.occlusionCell(var1, var3, var5);
         if (var7 >= 0) {
            this.mark(var7);
            this.mark(var7 + 1);
            this.mark(var7 + this.occlusionSide);
            this.mark(var7 + this.occlusionSide + 1);
         }
      }

      private void mark(int var1) {
         this.occlusionNodes[var1 >>> 6] = this.occlusionNodes[var1 >>> 6] | 1L << var1;
      }

      private void conceal(double var1) {
         this.configureOcclusion();
         Arrays.fill(this.occlusionNodes, 0, words(6 * this.occlusionFace), 0L);
         double var3 = SmokePuffs.smoothstep(var1, 1.25 * var1, this.lastRaw);
         int var5 = 0;

         for (int var6 = 0; var6 < this.plans; var6++) {
            if (!this.planDead[var6] && this.planOwner[var6] != Integer.MIN_VALUE) {
               int var7 = 6 * var6;
               double var8 = this.plan[var7] * this.plan[var7] + this.plan[var7 + 1] * this.plan[var7 + 1] + this.plan[var7 + 2] * this.plan[var7 + 2];
               if (var8 > 0.0) {
                  if (var5 == this.order.length) {
                     this.order = Arrays.copyOf(this.order, 2 * var5);
                  }

                  this.order[var5++] = (long)Float.floatToIntBits((float)var8) << 32 | var6;
               }
            }
         }

         Arrays.sort(this.order, 0, var5);
         if (this.concealFrame.length < 14 * var5) {
            this.concealFrame = new double[14 * Math.max(var5, 2 * this.concealFrame.length / 14)];
         }

         for (int var138 = 0; var138 < var5; var138++) {
            this.reserveOcclusion((int)this.order[var138], var138);
         }

         Arrays.fill(this.occlusion, 0, 6 * this.occlusionFace, 0.0);
         double var139 = 0.6400000000000001;

         for (int var140 = 0; var140 < var5; var140++) {
            int var9 = (int)this.order[var140];
            int var10 = 14 * var140;
            double[] var11 = this.concealFrame;
            double var12 = var11[var10];
            double var14 = var11[var10 + 1];
            double var16 = var11[var10 + 2];
            double var18 = var11[var10 + 3];
            double var20 = var11[var10 + 4];
            double var22 = var11[var10 + 5];
            double var24 = var11[var10 + 6];
            double var26 = var11[var10 + 7];
            double var28 = var11[var10 + 8];
            double var30 = var11[var10 + 9];
            double var32 = var11[var10 + 10];
            double var34 = var11[var10 + 11];
            double var36 = var11[var10 + 12];
            double var38 = var11[var10 + 13];
            double var40 = this.occlusion(var12, var14, var16);
            this.planSeen[var9] = 1.0 - var3 * (1.0 - Math.exp(-var40));
            double var42 = 0.0;
            if (!this.planNear[var9] && this.planFlat[var9] == 0.0) {
               for (int var44 = 0; var44 < 8 && var40 > 2.0; var44++) {
                  double var45 = var36 * RING_X[var44];
                  double var47 = var38 * RING_Y[var44];
                  var40 = Math.min(var40, this.occlusion(var12 + var45 * var26 + var47 * var30, var14 + var47 * var32, var16 + var45 * var28 + var47 * var34));
               }

               var42 = var3 * SmokePuffs.smoothstep(2.0, 3.0, var40);
            }

            if (var42 >= 1.0) {
               this.drop(var9);
               int var143 = this.planOwner[var9];
               if (var143 >= 0) {
                  this.merged[var143] = true;
               } else {
                  this.placeGone[~var143] = true;
               }
            } else {
               if (var42 > 0.0) {
                  double var141 = 1.0 - var42;
                  int var46 = this.planOwner[var9];
                  if (var46 >= 0) {
                     this.held[var46 * 17 + 13] = this.held[var46 * 17 + 13] * var141;
                  } else {
                     this.places[~var46 * 21 + 12] = this.places[~var46 * 21 + 12] * var141;
                  }

                  this.planShown[var9] = this.planShown[var9] * var141;
               }

               if (var36 > 0.0 && var38 > 0.0 && !(this.planFlat[var9] > 0.0)) {
                  double var142 = var18 / var36;
                  double var144 = var18 / var38;
                  double var48 = var142 * var26;
                  double var50 = var142 * var28;
                  double var52 = var144 * var30;
                  double var54 = var144 * var32;
                  double var56 = var144 * var34;
                  double var58 = Math.max(var36, var38);
                  double var60 = (var18 + var58 * var58 / var18) / Math.min(var36, var38) * (2.0 * Math.sqrt(2.0) / this.occlusionCells);
                  if (!(var60 >= 1.0)) {
                     double var62 = -Math.log1p(-Math.min(this.planOpacity[var9], 0.999)) * (1.0 - var42);
                     if (var62 > 0.0) {
                        double var64 = (1.0 - var60) * (1.0 - var60);
                        var58 *= 1.0 - var60;

                        for (int var66 = 0; var66 < 6; var66++) {
                           int var67 = var66 / 2;
                           double var68 = (var66 & 1) == 0 ? 1.0 : -1.0;
                           double var70 = var68 * (var67 == 0 ? var12 : (var67 == 1 ? var14 : var16));
                           if (!(var70 + var58 <= 0.0)) {
                              double var72 = var67 == 0 ? var14 : var12;
                              double var74 = var67 == 2 ? var14 : var16;
                              if (!(Math.abs(var72) - var70 > Math.sqrt(2.0) * var58) && !(Math.abs(var74) - var70 > Math.sqrt(2.0) * var58)) {
                                 double var76 = -1.0;
                                 double var78 = 1.0;
                                 double var80 = -1.0;
                                 double var82 = 1.0;
                                 if (var70 > var58) {
                                    double var84 = var70 - var58;
                                    double var86 = var70 + var58;
                                    var76 = Math.min((var72 - var58) / var84, (var72 - var58) / var86);
                                    var78 = Math.max((var72 + var58) / var84, (var72 + var58) / var86);
                                    var80 = Math.min((var74 - var58) / var84, (var74 - var58) / var86);
                                    var82 = Math.max((var74 + var58) / var84, (var74 + var58) / var86);
                                 }

                                 int var146 = Math.max(0, (int)Math.floor((var76 + 1.0) * 0.5 * this.occlusionCells));
                                 int var85 = Math.min(this.occlusionCells, (int)Math.ceil((var78 + 1.0) * 0.5 * this.occlusionCells));
                                 int var147 = Math.max(0, (int)Math.floor((var80 + 1.0) * 0.5 * this.occlusionCells));
                                 int var87 = Math.min(this.occlusionCells, (int)Math.ceil((var82 + 1.0) * 0.5 * this.occlusionCells));
                                 double var88;
                                 double var90;
                                 double var92;
                                 double var94;
                                 double var96;
                                 double var98;
                                 double var100;
                                 double var102;
                                 double var104;
                                 if (var67 == 0) {
                                    var88 = var20 * var68;
                                    var90 = var22;
                                    var92 = var24;
                                    var94 = var48 * var68;
                                    var96 = 0.0;
                                    var98 = var50;
                                    var100 = var52 * var68;
                                    var102 = var54;
                                    var104 = var56;
                                 } else if (var67 == 1) {
                                    var88 = var22 * var68;
                                    var90 = var20;
                                    var92 = var24;
                                    var94 = 0.0;
                                    var96 = var48;
                                    var98 = var50;
                                    var100 = var54 * var68;
                                    var102 = var52;
                                    var104 = var56;
                                 } else {
                                    var88 = var24 * var68;
                                    var90 = var20;
                                    var92 = var22;
                                    var94 = var50 * var68;
                                    var96 = var48;
                                    var98 = 0.0;
                                    var100 = var56 * var68;
                                    var102 = var52;
                                    var104 = var54;
                                 }

                                 double var106 = var96 * var96 + var102 * var102 - var64 * var90 * var90;
                                 double var108 = var96 * var96
                                    + var102 * var102
                                    + var64 * var90 * var90
                                    + var94 * var94
                                    + var100 * var100
                                    + var64 * var88 * var88
                                    + var98 * var98
                                    + var104 * var104
                                    + var64 * var92 * var92;
                                 boolean var110 = var106 > 1.0E-6 * var108 && var85 - var146 > 3;

                                 for (int var111 = var147; var111 <= var87; var111++) {
                                    int var112 = var146;
                                    int var113 = var85;
                                    if (var110) {
                                       double var114 = 2.0 * var111 / this.occlusionCells - 1.0;
                                       double var116 = var88 + var92 * var114;
                                       double var118 = var94 + var98 * var114;
                                       double var120 = var100 + var104 * var114;
                                       double var122 = 2.0 * (var118 * var96 + var120 * var102 - var64 * var116 * var90);
                                       double var124 = var118 * var118 + var120 * var120 - var64 * var116 * var116;
                                       double var126 = var122 * var122 - 4.0 * var106 * var124;
                                       double var128 = -var122 / (2.0 * var106);
                                       double var130 = var126 > 0.0 ? Math.sqrt(var126) / (2.0 * var106) : 0.0;
                                       double var132 = Math.floor((var128 - var130 + 1.0) * 0.5 * this.occlusionCells) - 1.0;
                                       double var134 = Math.ceil((var128 + var130 + 1.0) * 0.5 * this.occlusionCells) + 1.0;
                                       if (var132 > var146) {
                                          var112 = var132 > var85 ? var85 + 1 : (int)var132;
                                       }

                                       if (var134 < var85) {
                                          var113 = var134 < var146 ? var146 - 1 : (int)var134;
                                       }
                                    }

                                    int var148 = var66 * this.occlusionFace + var111 * this.occlusionSide;
                                    int var115 = var148 + var113;

                                    for (int var149 = this.nextNode(var148 + var112, var115); var149 >= 0; var149 = this.nextNode(var149 + 1, var115)) {
                                       int var117 = 3 * var149;
                                       double var150 = this.occlusionRays[var117];
                                       double var151 = this.occlusionRays[var117 + 1];
                                       double var152 = this.occlusionRays[var117 + 2];
                                       double var153 = var20 * var150 + var22 * var151 + var24 * var152;
                                       if (var153 > 0.0) {
                                          double var154 = var48 * var150 + var50 * var152;
                                          double var155 = var52 * var150 + var54 * var151 + var56 * var152;
                                          double var156 = var154 * var154 + var155 * var155;
                                          double var157 = var153 * var153;
                                          if (!(var156 >= var157 * var64)) {
                                             double var158 = Math.sqrt(var156 / var157) + var60;
                                             double var136 = var158 * var158;
                                             this.occlusion[var149] = this.occlusion[var149]
                                                + (var136 <= var139 ? var62 : var62 * (1.0 - SmokePuffs.smoothstep(var139, 1.0, var136)));
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      private void fit(double var1) {
         int var3 = 0;

         for (int var4 = 0; var4 < this.plans; var4++) {
            if (!this.planDead[var4] && !(this.planVeil[var4] >= 1.0)) {
               if (var3 == this.order.length) {
                  this.order = Arrays.copyOf(this.order, 2 * var3);
               }

               this.order[var3++] = (long)Float.floatToIntBits((float)(2.0 - this.planShown[var4] * this.planSeen[var4])) << 32 | var4;
            }
         }

         Arrays.sort(this.order, 0, var3);
         double var11 = 0.0;
         int var6 = 0;

         while (var6 < var3 && var11 + this.planCover0[(int)this.order[var6]] <= var1) {
            var11 += this.planCover0[(int)this.order[var6++]];
         }

         double var7 = 0.0;

         for (int var9 = 0; var9 < var3; var9++) {
            int var10 = (int)this.order[var9];
            if (var9 >= var6) {
               this.planVeil[var10] = 1.0;
            } else {
               var7 += this.planCover0[var10];
               this.planVeil[var10] = SmokePuffs.smoothstep(0.85 * var1, var1, var7);
            }
         }

         this.floor = var11;
      }

      private double veilShare() {
         int var1 = this.current >= 0 ? this.blobEntry[this.current] : this.placeEntry[~this.current];
         return var1 < 0 ? 0.0 : this.planVeil[var1];
      }

      private boolean mergeable(int var1) {
         return var1 >= 0 && !this.planDead[var1] && !this.planNear[var1] && this.planVeil[var1] == 0.0;
      }

      private int kind(int var1, boolean var2) {
         return 2 * (int)this.held[var1 + 15] + (var2 ? 1 : 0);
      }

      private boolean wet(int var1) {
         return this.ctxSprays[(int)this.held[var1 + 12]]
            && SmokeGrid.DROP_K * this.held[var1 + 7]
               > 10000.0 * this.held[var1 + 5]
                  + SmokeGrid.dustK((float)this.held[var1 + 8], (float)this.held[var1 + 9], (float)this.held[var1 + 10]) * this.held[var1 + 6];
      }

      private void round(int var1) {
         double var2 = Math.sqrt((2.0 * this.held[var1 + 3] * this.held[var1 + 3] + this.held[var1 + 4] * this.held[var1 + 4]) / 3.0);
         this.held[var1 + 3] = var2;
         this.held[var1 + 4] = var2;
      }

      private int dirty(int var1, int var2) {
         if (this.isDirty.length <= var1) {
            this.isDirty = Arrays.copyOf(this.isDirty, 2 * (var1 + 1));
         }

         if (this.isDirty[var1]) {
            return var2;
         } else {
            if (var2 == this.dirty.length) {
               this.dirty = Arrays.copyOf(this.dirty, 2 * var2);
            }

            this.isDirty[var1] = true;
            this.dirty[var2] = var1;
            return var2 + 1;
         }
      }

      private void mergeLevel(int var1) {
         double var2 = 0.5 * (1 << var1);
         int var4 = 0;
         this.cells.clear();

         for (int var5 = 0; var5 < this.holding; var5++) {
            if (!this.merged[var5]) {
               int var6 = this.blobEntry[var5];
               if (this.mergeable(var6)) {
                  int var7 = var5 * 17;
                  boolean var8 = this.wet(var7);
                  long var9 = SmokePuffs.cell(
                     this.held[var7],
                     this.held[var7 + 1],
                     this.held[var7 + 2],
                     Math.max(this.plan[6 * var6 + 3], this.plan[6 * var6 + 4]),
                     var2,
                     this.kind(var7, var8)
                  );
                  int var11 = this.cells.get(var9);
                  if (var11 < 0) {
                     this.cells.put(var9, var5);
                  } else {
                     SmokePuffs.absorb(this.held, var11 * 17, var7, 10000.0, SmokeGrid.DROP_K);
                     if (var8) {
                        this.round(var11 * 17);
                     }

                     this.merged[var5] = true;
                     this.drop(var6);
                     var4 = this.dirty(var11, var4);
                  }
               }
            }
         }

         for (int var16 = 0; var16 < var4; var16++) {
            int var19 = this.dirty[var16];
            this.isDirty[var19] = false;
            this.drop(this.blobEntry[var19]);
            this.blobEntry[var19] = -1;
            this.held(var19);
         }

         var4 = 0;
         this.cells.clear();

         for (int var17 = 0; var17 < this.placeCount; var17++) {
            if (!this.placeGone[var17]) {
               int var20 = this.placeEntry[var17];
               int var22 = var17 * 21;
               if (this.mergeable(var20) && !(this.places[var22 + 19] < 0.0)) {
                  Vec3 var23 = this.placeView[(int)this.places[var22 + 18]].camera();
                  long var24 = SmokePuffs.cell(
                     var23.x + this.places[var22],
                     var23.y + this.places[var22 + 1],
                     var23.z + this.places[var22 + 2],
                     Math.max(this.plan[6 * var20 + 3], this.plan[6 * var20 + 4]),
                     var2,
                     2 + (int)this.places[var22 + 19]
                  );

                  for (int var25 = 0; var25 < 8; var25++) {
                     long var12 = SmokePuffs.mix(var24 + var25);
                     int var14 = this.cells.get(var12);
                     if (var14 < 0) {
                        this.cells.put(var12, var17);
                        break;
                     }

                     if (this.groups.disjoint(var14, var17)) {
                        this.absorbPlace(var14, var17);
                        this.groups.join(var14, var17);
                        this.placeGone[var17] = true;
                        this.drop(var20);
                        var4 = this.dirty(var14, var4);
                        break;
                     }
                  }
               }
            }
         }

         for (int var18 = 0; var18 < var4; var18++) {
            int var21 = this.dirty[var18];
            this.isDirty[var21] = false;
            this.drop(this.placeEntry[var21]);
            this.placeEntry[var21] = -1;
            this.place(var21);
         }
      }

      private void absorbPlace(int var1, int var2) {
         int var3 = var1 * 21;
         int var4 = var2 * 21;
         double var5 = this.placeExt(var3);
         double var7 = this.placeExt(var4);
         double var9 = var5 + var7;
         if (var9 > 0.0) {
            double var11 = var5 / var9;
            double var13 = var7 / var9;
            double var15 = this.places[var3 + 15] * this.places[var4 + 15]
                     + this.places[var3 + 16] * this.places[var4 + 16]
                     + this.places[var3 + 17] * this.places[var4 + 17]
                  < 0.0
               ? -var13
               : var13;
            double var17 = var11 * this.places[var3 + 15] + var15 * this.places[var4 + 15];
            double var19 = var11 * this.places[var3 + 16] + var15 * this.places[var4 + 16];
            double var21 = var11 * this.places[var3 + 17] + var15 * this.places[var4 + 17];
            double var23 = Math.sqrt(var17 * var17 + var19 * var19 + var21 * var21);
            if (var23 > 0.0) {
               var17 /= var23;
               var19 /= var23;
               var21 /= var23;
            }

            double var25 = this.places[var4] - this.places[var3];
            double var27 = this.places[var4 + 1] - this.places[var3 + 1];
            double var29 = this.places[var4 + 2] - this.places[var3 + 2];
            double var31 = var25 * var25 + var27 * var27 + var29 * var29;
            double var33 = Math.abs(var25 * var17 + var27 * var19 + var29 * var21);
            double var35 = Math.max(0.0, var31 - var33 * var33);
            double var37 = this.places[var3 + 3];
            double var39 = this.places[var4 + 3];
            double var41 = this.places[var3 + 6];
            double var43 = this.places[var4 + 6];
            double var45 = Math.sqrt(var11 * (var37 * var37 + 0.5 * var13 * var13 * var35) + var13 * (var39 * var39 + 0.5 * var11 * var11 * var35));
            double var47 = Mth.clamp(var33 + 0.5 * (var41 + var43), Math.max(var41, var43), var41 + var43);
            double var49 = var11 * this.places[var3 + 4] / this.places[var3 + 5] + var13 * this.places[var4 + 4] / this.places[var4 + 5];
            double var51 = var9 / (Math.sqrt(Math.PI * 2) * var45 * var47);
            if (var7 > var5) {
               this.placeSeed[var1] = this.placeSeed[var2];
               this.places[var3 + 18] = this.places[var4 + 18];
            }

            this.places[var3] = this.places[var3] + var13 * var25;
            this.places[var3 + 1] = this.places[var3 + 1] + var13 * var27;
            this.places[var3 + 2] = this.places[var3 + 2] + var13 * var29;
            this.places[var3 + 3] = var45;
            this.places[var3 + 4] = var51;
            this.places[var3 + 5] = var51 / var49;
            this.places[var3 + 6] = var47;
            this.places[var3 + 11] = var11 * this.places[var3 + 11] + var13 * this.places[var4 + 11];
            this.places[var3 + 12] = var11 * this.places[var3 + 12] + var13 * this.places[var4 + 12];
            this.places[var3 + 13] = Math.max(this.places[var3 + 13], this.places[var4 + 13]);
            this.places[var3 + 14] = Math.max(this.places[var3 + 14], this.places[var4 + 14]);
            this.places[var3 + 15] = var17;
            this.places[var3 + 16] = var19;
            this.places[var3 + 17] = var21;
            double var53 = this.places[var3];
            double var55 = this.places[var3 + 1];
            double var57 = this.places[var3 + 2];
            this.places[var3 + 20] = this.placeView[(int)this.places[var3 + 18]].air(Math.sqrt(var53 * var53 + var55 * var55 + var57 * var57), var55);
         }
      }

      private double placeExt(int var1) {
         return this.places[var1 + 4] * Math.sqrt(Math.PI * 2) * this.places[var1 + 3] * this.places[var1 + 6];
      }

      private void held(int var1) {
         int var2 = var1 * 17;
         int var3 = (int)this.held[var2 + 12];
         this.ctx = var3;
         this.source = this.ctxSource[var3];
         this.out = this.ctxOut[var3];
         this.view = this.ctxView[var3];
         this.age = this.ctxAge[var3];
         this.sprayAge = this.ctxSprayAge[var3];
         this.seed = this.ctxSeed[var3];
         this.sprays = this.ctxSprays[var3];
         this.look = SmokePuffs.LOOKS[(int)this.held[var2 + 15]];
         this.lookFrame = this.held[var2 + 16];
         this.current = var1;
         this.blob(
            this.held[var2],
            this.held[var2 + 1],
            this.held[var2 + 2],
            this.held[var2 + 3],
            this.held[var2 + 4],
            this.held[var2 + 5],
            this.held[var2 + 6],
            this.held[var2 + 7],
            (float)this.held[var2 + 8],
            (float)this.held[var2 + 9],
            (float)this.held[var2 + 10],
            (int)this.held[var2 + 11],
            this.held[var2 + 13],
            this.held[var2 + 14] > 0.5
         );
      }

      int holdPlace(
         FarView var1,
         SmokePuffs.Out var2,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         float var17,
         float var18,
         float var19,
         double var20,
         double var22,
         long var24,
         double var26,
         int var28,
         boolean var29,
         double var30,
         double var32,
         double var34,
         long var36
      ) {
         if (1.0 - Math.exp(-var11) < 0.004) {
            return 0;
         } else {
            double var38 = SmokePuffs.edge(var13) * var9;
            double var40 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
            double var42 = var1.air(var40, var5);
            if (var42 < 0.02) {
               return 0;
            } else {
               boolean var44 = var40 < var38;
               if (!var44 && !FarFlightView.inFrame(var1, var3, var5, var7, var40, 2.2 * var38)) {
                  return 0;
               } else {
                  int var45 = this.context(var1, var2);
                  if (this.placeCount == this.placeSeed.length) {
                     int var46 = 2 * this.placeCount;
                     this.places = Arrays.copyOf(this.places, var46 * 21);
                     this.placeSeed = Arrays.copyOf(this.placeSeed, var46);
                     this.placeTube = Arrays.copyOf(this.placeTube, var46);
                     this.placeGone = Arrays.copyOf(this.placeGone, var46);
                  }

                  int var47 = this.placeCount * 21;
                  this.places[var47] = var3;
                  this.places[var47 + 1] = var5;
                  this.places[var47 + 2] = var7;
                  this.places[var47 + 3] = var9;
                  this.places[var47 + 4] = var11;
                  this.places[var47 + 5] = var13;
                  this.places[var47 + 6] = var15;
                  this.places[var47 + 7] = var17;
                  this.places[var47 + 8] = var18;
                  this.places[var47 + 9] = var19;
                  this.places[var47 + 10] = var20;
                  this.places[var47 + 11] = var22;
                  this.places[var47 + 12] = var26;
                  this.places[var47 + 13] = var28;
                  this.places[var47 + 14] = var29 ? 1.0 : 0.0;
                  this.places[var47 + 15] = var30;
                  this.places[var47 + 16] = var32;
                  this.places[var47 + 17] = var34;
                  this.places[var47 + 18] = var45;
                  this.places[var47 + 19] = this.material(var17, var18, var19, var20);
                  this.places[var47 + 20] = var42;
                  this.placeSeed[this.placeCount] = var24;
                  this.placeTube[this.placeCount] = var36;
                  this.placeGone[this.placeCount] = false;
                  this.placeCount++;
                  this.placeMatter = this.placeMatter + var11 * Math.sqrt(Math.PI * 2) * var9 * var15;
                  return var44 ? 2 : 1;
               }
            }
         }
      }

      private int material(float var1, float var2, float var3, double var4) {
         float var6 = (float)var4;

         for (int var7 = 0; var7 < this.materialCount; var7++) {
            int var8 = 4 * var7;
            if (this.materials[var8] == var1 && this.materials[var8 + 1] == var2 && this.materials[var8 + 2] == var3 && this.materials[var8 + 3] == var6) {
               return var7;
            }
         }

         if (this.materialCount == 32) {
            return -1;
         } else {
            int var9 = 4 * this.materialCount;
            this.materials[var9] = var1;
            this.materials[var9 + 1] = var2;
            this.materials[var9 + 2] = var3;
            this.materials[var9 + 3] = var6;
            return this.materialCount++;
         }
      }

      private int context(FarView var1, SmokePuffs.Out var2) {
         if (this.placeContexts == 0 || this.placeView[this.placeContexts - 1] != var1 || this.placeOut[this.placeContexts - 1] != var2) {
            if (this.placeContexts == this.placeView.length) {
               this.placeView = Arrays.copyOf(this.placeView, 2 * this.placeContexts);
               this.placeOut = Arrays.copyOf(this.placeOut, 2 * this.placeContexts);
            }

            this.placeView[this.placeContexts] = var1;
            this.placeOut[this.placeContexts] = var2;
            this.placeContexts++;
         }

         return this.placeContexts - 1;
      }

      boolean holdRibbon(
         FarView var1,
         SmokePuffs.Out var2,
         double var3,
         double var5,
         double var7,
         double var9,
         float var11,
         int var12,
         double var13,
         double var15,
         double var17,
         double var19,
         float var21,
         int var22,
         float var23,
         float var24,
         float var25,
         float[] var26
      ) {
         FarSprites.RibbonShape var27 = this.shape;
         Vector3f var28 = var1.forward();
         boolean var29 = var27.set(var1.far(), var28.x, var28.y, var28.z, var3, var5, var7, var9, var11, var13, var15, var17, var19, var21, var26);
         double var30 = var27.fill(var1, var29);
         if (var30 > 0.0) {
            if ((this.ribbonCount + 1) * 21 > this.ribbons.length) {
               this.ribbons = Arrays.copyOf(this.ribbons, 2 * this.ribbons.length);
            }

            int var32 = this.ribbonCount++ * 21;
            double[] var33 = new double[]{
               var3,
               var5,
               var7,
               var13,
               var15,
               var17,
               var9,
               var19,
               var11,
               var21,
               var12,
               var22,
               var23,
               var24,
               var25,
               var26[0],
               var26[1],
               var26[2],
               this.context(var1, var2),
               var30,
               Math.max(Math.max(var27.alphaA, var27.alphaB), Math.max(var27.capAlpha, var27.veil))
            };
            System.arraycopy(var33, 0, this.ribbons, var32, 21);
         }

         if (var29) {
            var26[0] = var27.nx;
            var26[1] = var27.ny;
            var26[2] = var27.nz;
         } else if (var27.cap) {
            var26[0] = Float.NaN;
         }

         return var29;
      }

      private void planRibbons() {
         if (this.ribbonEntry.length < this.ribbonCount) {
            this.ribbonEntry = new int[2 * this.ribbonCount];
         }

         for (int var1 = 0; var1 < this.ribbonCount; var1++) {
            int var2 = var1 * 21;
            FarView var3 = this.placeView[(int)this.ribbons[var2 + 18]];
            this.current = Integer.MIN_VALUE;
            double var4 = 0.5 * (this.ribbons[var2] + this.ribbons[var2 + 3]);
            double var6 = 0.5 * (this.ribbons[var2 + 1] + this.ribbons[var2 + 4]);
            double var8 = 0.5 * (this.ribbons[var2 + 2] + this.ribbons[var2 + 5]);
            this.ribbonEntry[var1] = this.plans;
            this.planCluster(var3, var4, var6, var8, 0.0, 0.0, 1.0, true, 0.0, this.ribbons[var2 + 20], 0L, 1.0, 0.0, 0.0, false);
            this.floor = this.floor - this.planCover0[this.ribbonEntry[var1]];
            this.planCover0[this.ribbonEntry[var1]] = this.ribbons[var2 + 19];
            this.floor = this.floor + this.ribbons[var2 + 19];
         }
      }

      private void drawRibbons() {
         for (int var1 = 0; var1 < this.ribbonCount; var1++) {
            int var2 = this.ribbonEntry[var1];
            int var3 = var1 * 21;
            if (!(this.planVeil[var2] >= 1.0)) {
               float var4 = (float)(1.0 - this.planVeil[var2]);
               if (this.record != null) {
                  this.record.rank = (float)(this.planShown[var2] * this.planSeen[var2]);
               }

               this.ribbonJoint[0] = (float)this.ribbons[var3 + 15];
               this.ribbonJoint[1] = (float)this.ribbons[var3 + 16];
               this.ribbonJoint[2] = (float)this.ribbons[var3 + 17];
               this.placeOut[(int)this.ribbons[var3 + 18]]
                  .ribbon(
                     this.ribbons[var3],
                     this.ribbons[var3 + 1],
                     this.ribbons[var3 + 2],
                     this.ribbons[var3 + 6],
                     (float)this.ribbons[var3 + 8] * var4,
                     (int)this.ribbons[var3 + 10],
                     this.ribbons[var3 + 3],
                     this.ribbons[var3 + 4],
                     this.ribbons[var3 + 5],
                     this.ribbons[var3 + 7],
                     (float)this.ribbons[var3 + 9] * var4,
                     (int)this.ribbons[var3 + 11],
                     (float)this.ribbons[var3 + 12],
                     (float)this.ribbons[var3 + 13],
                     (float)this.ribbons[var3 + 14],
                     this.ribbonJoint
                  );
            }
         }
      }

      private void rankRecord() {
         if (this.record != null) {
            int var1 = this.current >= 0 ? this.blobEntry[this.current] : this.placeEntry[~this.current];
            this.record.rank = var1 < 0 ? 0.0F : (float)(this.planShown[var1] * this.planSeen[var1]);
         }
      }

      private void place(int var1) {
         int var2 = var1 * 21;
         int var3 = (int)this.places[var2 + 18];
         this.current = ~var1;
         this.club(
            this.placeView[var3],
            this.placeOut[var3],
            this.places[var2],
            this.places[var2 + 1],
            this.places[var2 + 2],
            this.places[var2 + 3],
            this.places[var2 + 4],
            this.places[var2 + 5],
            this.places[var2 + 6],
            (float)this.places[var2 + 7],
            (float)this.places[var2 + 8],
            (float)this.places[var2 + 9],
            this.places[var2 + 10],
            this.places[var2 + 11],
            this.placeSeed[var1],
            this.places[var2 + 12],
            (int)this.places[var2 + 13],
            this.places[var2 + 14] > 0.5,
            this.places[var2 + 20]
         );
      }

      private void club(
         FarView var1,
         SmokePuffs.Out var2,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         float var17,
         float var18,
         float var19,
         double var20,
         double var22,
         long var24,
         double var26,
         int var28,
         boolean var29,
         double var30
      ) {
         double var32 = 1.0 - Math.exp(-var11);
         if (!(var32 < 0.004)) {
            double var34 = SmokePuffs.edge(var13);
            double var36 = var34 * var9;
            double var38 = var34 * var9;
            double var40 = Math.max(var36, var38);
            double var42 = Math.sqrt(var3 * var3 + var5 * var5 + var7 * var7);
            if (!(var30 < 0.02)) {
               double var44 = SmokePuffs.smoothstep(0.5 * var40, var40, var42);
               double var46 = var44 + (1.0 - var44) * SmokePuffs.ahead(var1, var3, var5, var7, var9, var9);
               double var48 = var44 < 1.0 ? 1.0 - SmokePuffs.front(var1, var3, var5, var7) * var46 : 0.0;
               double var50 = this.planning ? 0.0 : this.veilShare();
               if (!this.planning && (var48 > 0.0 || var50 > 0.0)) {
                  double var52 = var11 * Math.sqrt((Math.PI * 2) * var9 * var9) * var15;
                  this.veilAdd(var2, var1, var3, var5, var7, var9, var9, var52, var17, var18, var19, (var48 + (1.0 - var48) * var50) * var26 * var30);
               }

               if (!(var46 <= 0.0) && !(var50 >= 1.0) && FarFlightView.inFrame(var1, var3, var5, var7, var42, 2.2 * var40)) {
                  Sight.point(var36, 1.0, 1.0, var42, var1.pixel(), this.point);
                  double var93 = this.point[0] / var36;
                  double var54 = this.point[0] / Math.max(var42 * var1.pixel(), 1.0E-12);
                  double var56 = var1.edge() / Math.max(var1.pixel(), 1.0E-12);
                  double var58 = Mth.clamp(Math.min(var54 / 40.0, var28 * Math.min(1.0, var56 * var56 / (var54 * var54))), 1.0, var28);
                  if (this.planning) {
                     double var60 = var32 * var26 * this.point[1] * var30 * var46;
                     double var62 = Math.max(1.0, 2.0 * SmokePuffs.puffDisc(SmokePuffs.clubFrame(var22, 0.5, var29)) * this.point[0] / var15);
                     this.planCluster(
                        var1,
                        var3,
                        var5,
                        var7,
                        var36 * var93,
                        var38 * var93,
                        var58,
                        var48 > 0.0,
                        1.0 - Math.pow(1.0 - Math.min(var60, 0.999), 1.0 / var62),
                        var60,
                        var24,
                        var93,
                        var38,
                        0.0,
                        true
                     );
                  } else {
                     float var94 = (float)((0.88 + 0.24 * SmokePuffs.unit(var24)) * var1.skyLight());
                     float var61 = var17 * var94;
                     float var95 = var18 * var94;
                     float var63 = var19 * var94;
                     float var64 = (float)(var32 * var26 * this.point[1] * var30 * var46 * (1.0 - var50));
                     double var65 = 1.0 + (var58 - 1.0) * this.share;
                     int var67 = (int)Math.ceil(var65 - 1.0E-9);
                     double var68 = SmokePuffs.clusterSize(var65);
                     double var70 = SmokePuffs.puffDisc(SmokePuffs.clusterFrame(var22, var24, var65, var29));
                     double var72 = 1.0 - var68;
                     double var74 = SmokePuffs.centreCover(
                           var3, var5, var7, var42, var24, var67, var65, var68, var72, var36, var38, var38, var93, false, var22, var29
                        )
                        * Math.max(1.0, 2.0 * var70 * this.point[0] / var15);
                     float var76 = (float)(1.0 - Math.pow(1.0 - Math.min((double)var64, 0.999), 1.0 / var74));
                     this.rankRecord();

                     for (int var77 = 0; var77 < var67; var77++) {
                        long var78 = SmokePuffs.mix(var24 + var77 * 7146057691288625177L);
                        double var80 = SmokePuffs.clubOffset(var24, var77, 0) * var72 * var36 * 0.5;
                        double var82 = SmokePuffs.clubOffset(var24, var77, 7) * var72 * var38 * 0.5;
                        double var84 = SmokePuffs.clubOffset(var24, var77, 14) * var72 * var36 * 0.5;
                        double var86 = SmokePuffs.clubScale(var65, var78, true);
                        double var88 = SmokePuffs.clusterFrame(var22, var78, var65, var29);
                        int var90 = (int)var88;
                        float var91 = var77 == var67 - 1 ? (float)(var65 - (var67 - 1)) : 1.0F;
                        boolean var92 = var29 ? (var78 >>> 40 & 1L) == 1L : (var77 & 1) == 1;
                        var2.puff6(
                           var3 + var80,
                           var5 + var82,
                           var7 + var84,
                           var36 * var93 * var86,
                           var38 * var93 * var86,
                           FxAtlas.puff6(var90, var92),
                           (float)(var88 - var90),
                           (float)var20,
                           var61,
                           var95,
                           var63,
                           var76 * var91
                        );
                     }
                  }
               }
            }
         }
      }

      boolean veilAdd(
         SmokePuffs.Out var1,
         FarView var2,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         float var15,
         float var16,
         float var17,
         double var18
      ) {
         if (var18 > 0.0 && var13 > 0.0 && var9 > 0.0 && var11 > 0.0) {
            if ((1.0 - Math.exp(-var13 / ((Math.PI * 2) * var9 * Math.min(var9, var11)))) * var18 < 0.004) {
               return false;
            } else {
               if ((this.veilCount + 1) * 10 > this.veils.length) {
                  this.veils = Arrays.copyOf(this.veils, 2 * this.veils.length);
               }

               int var20 = this.veilCount++ * 10;
               this.veils[var20] = var3;
               this.veils[var20 + 1] = var5;
               this.veils[var20 + 2] = var7;
               this.veils[var20 + 3] = var9;
               this.veils[var20 + 4] = var11;
               this.veils[var20 + 5] = var13;
               this.veils[var20 + 6] = var15;
               this.veils[var20 + 7] = var16;
               this.veils[var20 + 8] = var17;
               this.veils[var20 + 9] = Math.min(var18, 1.0);
               this.veilOut = var1;
               this.veilView = var2;
               return true;
            }
         } else {
            return false;
         }
      }

      void veilClear() {
         this.veilCount = 0;
         this.veilOut = null;
         this.veilView = null;
      }

      @Nullable
      FarView frameView() {
         return this.contexts > 0 ? this.ctxView[0] : (this.placeContexts > 0 ? this.placeView[0] : null);
      }

      @Nullable
      SmokePuffs.Out frameOut() {
         return this.contexts > 0 ? this.ctxOut[0] : (this.placeContexts > 0 ? this.placeOut[0] : null);
      }

      void seal(SmokePuffs.Recording var1) {
         this.close();
         var1.clear();
         FarView var2 = this.frameView();
         if (var2 != null) {
            var1.anchor(var2);
         }

         this.record = var1;

         for (int var3 = 0; var3 < this.contexts; var3++) {
            this.ctxOut[var3] = var1;
         }

         for (int var4 = 0; var4 < this.placeContexts; var4++) {
            this.placeOut[var4] = var1;
         }
      }

      void lay(FarView var1, SmokePuffs.Out var2, double[] var3, int var4, double var5, double var7, double var9) {
         if (this.veils.length < var4 * 10) {
            this.veils = new double[Math.max(var4, 2 * this.veils.length / 10) * 10];
         }

         System.arraycopy(var3, 0, this.veils, 0, var4 * 10);

         for (byte var11 = 0; var11 < var4 * 10; var11 += 10) {
            this.veils[var11] = this.veils[var11] + var5;
            this.veils[var11 + 1] = this.veils[var11 + 1] + var7;
            this.veils[var11 + 2] = this.veils[var11 + 2] + var9;
         }

         this.veilCount = var4;
         this.veilOut = var4 > 0 ? var2 : null;
         this.veilView = var1;
         this.veilFlush();
      }

      private void veilFlush() {
         if (this.record != null) {
            int var1 = this.veilOut != null ? this.veilCount : 0;
            this.record.veil(this.veils, var1);
            this.lastVeils = var1;
            this.veilClear();
         } else {
            if (this.veilOut != null && this.veilCount > 0) {
               if (this.veilCount > 48 || this.veilLevel > 0) {
                  this.veilMerge();
               }

               this.veil.fill(this.veilView, this.veils, this.veilCount);
               if (this.veil.any()) {
                  this.veilOut.veil(this.veil, SmokePuffs.OPEN_SKY);
               }
            } else {
               this.veilLevel = 0;
            }

            this.lastVeils = this.veilOut != null ? this.veilCount : 0;
            this.veilClear();
         }
      }

      private void veilMerge() {
         int var1 = this.veilLevel;
         this.veilLevel = 0;

         for (int var2 = 0; this.veilCount > 48 || var2 < var1 && this.veilCount > 38.400000000000006; var2++) {
            int var3 = Math.max(1, 8 >> var2);
            int var4 = Math.max(0, var2 - 1);
            boolean var5 = var2 >= 5;
            if (this.veilGone.length < this.veilCount) {
               this.veilGone = new boolean[2 * this.veilCount];
            }

            Arrays.fill(this.veilGone, 0, this.veilCount, false);
            this.cells.clear();

            for (int var6 = 0; var6 < this.veilCount; var6++) {
               int var7 = var6 * 10;
               double var8 = this.veils[var7];
               double var10 = this.veils[var7 + 1];
               double var12 = this.veils[var7 + 2];
               double var14 = Math.max(this.veils[var7 + 3], this.veils[var7 + 4]);
               double var16 = Math.abs(var8);
               double var18 = Math.abs(var10);
               double var20 = Math.abs(var12);
               double var22 = Math.max(var16, Math.max(var18, var20));
               int var24;
               double var25;
               double var27;
               if (!(var22 > 0.0)) {
                  var24 = 6;
                  var27 = 0.0;
                  var25 = 0.0;
               } else if (var22 == var16) {
                  var24 = var8 > 0.0 ? 0 : 1;
                  var25 = var10 / var22;
                  var27 = var12 / var22;
               } else if (var22 == var18) {
                  var24 = var10 > 0.0 ? 2 : 3;
                  var25 = var8 / var22;
                  var27 = var12 / var22;
               } else {
                  var24 = var12 > 0.0 ? 4 : 5;
                  var25 = var8 / var22;
                  var27 = var10 / var22;
               }

               long var29 = var24;
               if (!var5) {
                  long var31 = (long)Math.min((double)(var3 - 1), Math.floor((var25 + 1.0) * 0.5 * var3));
                  long var33 = (long)Math.min((double)(var3 - 1), Math.floor((var27 + 1.0) * 0.5 * var3));
                  int var35 = Math.getExponent(Math.max(Math.sqrt(var8 * var8 + var10 * var10 + var12 * var12), Math.max(var14, 0.001))) >> var4;
                  int var36 = Math.getExponent(Math.max(var14, 0.001)) >> var4;
                  var29 = SmokePuffs.mix(SmokePuffs.mix(SmokePuffs.mix(SmokePuffs.mix((long)var24) + var31) + var33) + var35) + var36;
               }

               int var39 = this.cells.get(var29);
               if (var39 < 0) {
                  this.cells.put(var29, var6);
               } else {
                  this.absorbVeil(var39 * 10, var7);
                  this.veilGone[var6] = true;
               }
            }

            int var37 = 0;

            for (int var38 = 0; var38 < this.veilCount; var38++) {
               if (!this.veilGone[var38]) {
                  if (var37 != var38) {
                     System.arraycopy(this.veils, var38 * 10, this.veils, var37 * 10, 10);
                  }

                  var37++;
               }
            }

            this.veilCount = var37;
            this.veilLevel = var2 + 1;
         }
      }

      private void absorbVeil(int var1, int var2) {
         double var3 = this.veils[var1 + 5] * this.veils[var1 + 9];
         double var5 = this.veils[var2 + 5] * this.veils[var2 + 9];
         double var7 = var3 + var5;
         double var9 = this.veils[var1 + 5] + this.veils[var2 + 5];
         if (var7 > 0.0) {
            double var11 = var3 / var7;
            double var13 = var5 / var7;
            double var15 = var11 * this.veils[var1] + var13 * this.veils[var2];
            double var17 = var11 * this.veils[var1 + 1] + var13 * this.veils[var2 + 1];
            double var19 = var11 * this.veils[var1 + 2] + var13 * this.veils[var2 + 2];
            double var21 = this.veils[var1] - var15;
            double var23 = this.veils[var1 + 1] - var17;
            double var25 = this.veils[var1 + 2] - var19;
            double var27 = this.veils[var2] - var15;
            double var29 = this.veils[var2 + 1] - var17;
            double var31 = this.veils[var2 + 2] - var19;
            double var33 = var11 * (this.veils[var1 + 3] * this.veils[var1 + 3] + 0.5 * (var21 * var21 + var25 * var25))
               + var13 * (this.veils[var2 + 3] * this.veils[var2 + 3] + 0.5 * (var27 * var27 + var31 * var31));
            double var35 = var11 * (this.veils[var1 + 4] * this.veils[var1 + 4] + var23 * var23)
               + var13 * (this.veils[var2 + 4] * this.veils[var2 + 4] + var29 * var29);
            this.veils[var1] = var15;
            this.veils[var1 + 1] = var17;
            this.veils[var1 + 2] = var19;
            this.veils[var1 + 3] = Math.sqrt(var33);
            this.veils[var1 + 4] = Math.sqrt(var35);
            this.veils[var1 + 5] = var9;

            for (int var37 = 6; var37 <= 8; var37++) {
               this.veils[var1 + var37] = var11 * this.veils[var1 + var37] + var13 * this.veils[var2 + var37];
            }

            this.veils[var1 + 9] = Math.min(1.0, var7 / var9);
         }
      }

      private double blob(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         float var17,
         float var18,
         float var19,
         int var20,
         double var21,
         boolean var23
      ) {
         Vec3 var24 = this.view.camera();
         double var25 = SmokePuffs.projected(var7, var9, var1 - var24.x, var3 - var24.y, var5 - var24.z);
         double var27 = SmokeGrid.SOOT_K * var11;
         double var29 = SmokeGrid.dustK(var17, var18, var19) * var13;
         double var31 = SmokeGrid.DROP_K * var15;
         double var33 = (var27 + var29 + var31) / ((Math.PI * 2) * var7 * var25);
         double var35 = var21 * (1.0 - Math.exp(-var33));
         if (var35 < 0.004) {
            return 0.0;
         } else {
            double var37 = SmokePuffs.edge(var33);
            double var39 = var37 * var7;
            double var41 = var37 * var25;
            double var43 = var37 * var9;
            double var45 = Math.max(var39, var43);
            double var47 = this.source.visible(var3, var45, this.ctxVis, this.ctx);
            if (var47 <= 0.0) {
               return 0.0;
            } else {
               Vec3 var49 = this.view.camera();
               long var50 = SmokePuffs.mix(this.seed * -7046029254386353131L + var20);
               double var52 = var1 - var49.x;
               double var54 = var3 - var49.y;
               double var56 = var5 - var49.z;
               if (var23) {
                  double var58 = SmokePuffs.meander(Math.min(var7, var9), var33);
                  var52 += var58 * SmokePuffs.gauss(var50 >>> 3);
                  var54 += var58 * SmokePuffs.gauss(var50 >>> 11);
                  var56 += var58 * SmokePuffs.gauss(var50 >>> 19);
               }

               double var132 = Math.sqrt(var52 * var52 + var54 * var54 + var56 * var56);
               double var60 = this.view.air(var132, var54);
               if (var60 < 0.02) {
                  return 0.0;
               } else {
                  double var62 = Math.sqrt((var52 * var52 + var56 * var56) / (var39 * var39) + var54 * var54 / (var43 * var43));
                  double var64 = SmokePuffs.lyingShare(var7, var9, var54, var132);
                  double var66 = SmokePuffs.smoothstep(0.5, 1.0, var62);
                  double var68 = var66 + (1.0 - var66) * SmokePuffs.ahead(this.view, var52, var54, var56, var7, var9);
                  double var70 = var64 * var66 + (1.0 - var64) * var68;
                  double var72 = var64 * (1.0 - var66) + (1.0 - var64) * (var66 < 1.0 ? 1.0 - SmokePuffs.front(this.view, var52, var54, var56) * var68 : 0.0);
                  double var74 = this.planning ? 0.0 : this.veilShare();
                  if (!this.planning && (var72 > 0.0 || var74 > 0.0)) {
                     SmokePuffs.veil(
                        this,
                        var52,
                        var54,
                        var56,
                        var7,
                        var9,
                        var27 + var29 + var31,
                        var27,
                        var29,
                        var31,
                        var17,
                        var18,
                        var19,
                        (var72 + (1.0 - var72) * var74) * var47 * var60 * var21
                     );
                  }

                  if (!(var70 <= 0.0) && !(var74 >= 1.0)) {
                     if (!FarFlightView.inFrame(this.view, var52, var54, var56, var132, 2.2 * var45)) {
                        return 0.0;
                     } else {
                        Sight.point(var39, 1.0, 1.0, var132, this.view.pixel(), this.point);
                        double var76 = this.point[0] / var39;
                        float var78 = (float)((0.88 + 0.24 * SmokePuffs.unit(var50)) * this.view.skyLight());
                        float var79 = SmokePuffs.thick(var27, var29, var31, var17) * var78;
                        float var80 = SmokePuffs.thick(var27, var29, var31, var18) * var78;
                        float var81 = SmokePuffs.thick(var27, var29, var31, var19) * var78;
                        double var82 = SmokePuffs.shade(var27, var29, var31, var18);
                        float var84 = (float)(var82 / SmokePuffs.BAKED_K);
                        float var85 = (float)(var82 / SmokePuffs.SPRAY_K);
                        float var86 = (float)(var35 * var47 * this.point[1] * var60 * var70 * (1.0 - var74));
                        double var87 = this.point[0] / Math.max(var132 * this.view.pixel(), 1.0E-12);
                        double var89 = this.view.edge() / Math.max(this.view.pixel(), 1.0E-12);
                        double var91 = Mth.clamp(Math.min(var87 / 40.0, 12.0 * Math.min(1.0, var89 * var89 / (var87 * var87))), 1.0, 12.0);
                        double var93 = 1.0 + (var91 - 1.0) * this.share;
                        int var95 = (int)Math.ceil(var93 - 1.0E-9);
                        double var96 = SmokePuffs.clusterSize(var93);
                        double var98 = Math.max(1.0, var93 * var96 * var96);
                        double var100 = 1.0 + (1.0 - var96) * 0.5;
                        double var102 = var39 * var76;
                        double var104 = var41 * var76;
                        if (this.planning) {
                           this.planCluster(this.view, var52, var54, var56, var102, var104, var91, var72 > 0.0, var86, var86, var50, var76, var43, var64, false);
                           return 0.0;
                        } else {
                           double var106 = var98 * SmokePuffs.cover(this.view, var52, var54, var56, var102 * var100, var104 * var100);
                           double var108 = 1.0 - var96;
                           boolean var110 = this.look != SmokeGrid.Look.SMOKE;
                           boolean var111 = !var110 && this.sprays && var31 > var27 + var29;
                           double var112 = var110 ? this.lookFrame : (var111 ? this.sprayAge : this.age);
                           float var114 = (float)(1.0 - Math.pow(1.0 - Math.min((double)var86, 0.999), 1.0 / var98));
                           this.rankRecord();

                           for (int var115 = 0; var115 < var95; var115++) {
                              long var116 = SmokePuffs.mix(var50 + var115 * 7146057691288625177L);
                              double var118 = SmokePuffs.clubOffset(var50, var115, 0) * var108 * var39 * 0.5;
                              double var120 = (1.0 - var64) * SmokePuffs.clubOffset(var50, var115, 7) * var108 * var43 * 0.5;
                              double var122 = SmokePuffs.clubOffset(var50, var115, 14) * var108 * var39 * 0.5;
                              double var124 = SmokePuffs.clubScale(var93, var116, false);
                              double var126 = SmokePuffs.clubFrame(var112, SmokePuffs.unit(var116 >>> 28), true);
                              int var128 = (int)var126;
                              float var129 = var115 == var95 - 1 ? (float)(var93 - (var95 - 1)) : 1.0F;
                              boolean var130 = (var116 >>> 40 & 1L) == 1L;
                              FxAtlas.Sprite var131 = var111 ? FxAtlas.spray6(var128, var130) : FxAtlas.club(this.look, var128, var130);
                              if (var64 > 0.0) {
                                 this.out
                                    .puff6Flat(
                                       var52 + var118,
                                       var54 + var120,
                                       var56 + var122,
                                       var39 * var76 * var124,
                                       var39 * var76 * var124,
                                       Math.min(var39, var43 * var132 / Math.max(Math.abs(var54), 0.001)) * 0.5,
                                       SmokePuffs.clubAngle(var116),
                                       var131,
                                       (float)(var126 - var128),
                                       var54 < 0.0 ? 0.0F : (var111 ? var85 : var84),
                                       var79,
                                       var80,
                                       var81,
                                       SmokePuffs.opticalShare(var114 * var129, var64)
                                    );
                              }

                              if (var64 < 1.0) {
                                 this.out
                                    .puff6(
                                       var52 + var118,
                                       var54 + var120,
                                       var56 + var122,
                                       var39 * var76 * var124,
                                       var41 * var76 * var124,
                                       var131,
                                       (float)(var126 - var128),
                                       var111 ? var85 : var84,
                                       var79,
                                       var80,
                                       var81,
                                       SmokePuffs.opticalShare(var114 * var129, 1.0 - var64)
                                    );
                              }
                           }

                           return var106;
                        }
                     }
                  } else {
                     return 0.0;
                  }
               }
            }
         }
      }

      private static final class Merged {
         double[] in = new double[0];
         double[] out = new double[0];
         boolean[] gone = new boolean[0];
         int count;
         long frame;
      }
   }

   interface Out {
      void puff6(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         FxAtlas.Sprite var11,
         float var12,
         float var13,
         float var14,
         float var15,
         float var16,
         float var17
      );

      void puff6Flat(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         FxAtlas.Sprite var15,
         float var16,
         float var17,
         float var18,
         float var19,
         float var20,
         float var21
      );

      void veil(SmokePuffs.Veil var1, int var2);

      boolean ribbon(
         double var1,
         double var3,
         double var5,
         double var7,
         float var9,
         int var10,
         double var11,
         double var13,
         double var15,
         double var17,
         float var19,
         int var20,
         float var21,
         float var22,
         float var23,
         float[] var24
      );
   }

   interface Planner {
      void start(Runnable var1);

      boolean await(long var1);

      void stop();
   }

   private static final class PolygonScratch {
      double[] a = new double[48];
      double[] b = new double[48];

      void reserve(int var1) {
         if (3 * var1 > this.a.length) {
            this.a = new double[3 * var1];
            this.b = new double[3 * var1];
         }
      }
   }

   static final class Recording implements SmokePuffs.Out {
      private static final int PUFF = 0;
      private static final int FLAT = 1;
      private static final int RIBBON = 2;
      private static final int STRIDE = 20;
      static final double PROJECTION = 0.03;
      static final double STEP = 1.0;
      private double[] calls = new double[1280];
      private FxAtlas.Sprite[] sprites = new FxAtlas.Sprite[64];
      private int count;
      private double[] veils = new double[80];
      private int veilCount;
      private double ex;
      private double ey;
      private double ez;
      private double pixel;
      private double edge;
      private float fx;
      private float fy;
      private float fz;
      private boolean anchored;
      float rank;
      private double[] fills = new double[64];
      private long[] order = new long[64];
      private boolean[] left = new boolean[64];
      int trimmed;
      private final double[] corners = new double[12];
      private final FarSprites.RibbonShape shape = new FarSprites.RibbonShape();
      volatile boolean complete;
      long nanos;
      private final float[] joint = new float[3];

      void clear() {
         this.count = this.veilCount = this.trimmed = 0;
         this.anchored = this.complete = false;
         Arrays.fill(this.sprites, null);
      }

      void anchor(FarView var1) {
         Vec3 var2 = var1.camera();
         this.ex = var2.x;
         this.ey = var2.y;
         this.ez = var2.z;
         this.pixel = var1.pixel();
         this.edge = var1.edge();
         Vector3f var3 = var1.forward();
         this.fx = var3.x;
         this.fy = var3.y;
         this.fz = var3.z;
         this.anchored = true;
      }

      boolean trim(FarView var1, double var2) {
         this.trimmed = 0;
         if (!this.anchored) {
            return true;
         } else {
            Vec3 var4 = var1.camera();
            Vector3f var5 = var1.forward();
            if (var4.x == this.ex
               && var4.y == this.ey
               && var4.z == this.ez
               && var5.x == this.fx
               && var5.y == this.fy
               && var5.z == this.fz
               && var1.pixel() == this.pixel
               && var1.edge() == this.edge) {
               return true;
            } else {
               double var6 = this.ex - var4.x;
               double var8 = this.ey - var4.y;
               double var10 = this.ez - var4.z;
               double var12 = 0.0;
               double[] var14 = this.calls;

               for (int var15 = 0; var15 < this.count; var15++) {
                  int var16 = var15 * 20;
                  int var17 = (int)var14[var16];
                  double var18 = 0.0;
                  if (var17 == 2) {
                     this.joint[0] = (float)var14[var16 + 16];
                     this.joint[1] = (float)var14[var16 + 17];
                     this.joint[2] = (float)var14[var16 + 18];
                     boolean var20 = this.shape
                        .set(
                           var1.far(),
                           var5.x,
                           var5.y,
                           var5.z,
                           var14[var16 + 1] + var6,
                           var14[var16 + 2] + var8,
                           var14[var16 + 3] + var10,
                           var14[var16 + 4],
                           (float)var14[var16 + 5],
                           var14[var16 + 7] + var6,
                           var14[var16 + 8] + var8,
                           var14[var16 + 9] + var10,
                           var14[var16 + 10],
                           (float)var14[var16 + 11],
                           this.joint
                        );
                     var18 = this.shape.fill(var1, var20);
                  } else if ((float)var14[var16 + 11] >= 0.002F) {
                     if (var17 == 0) {
                        PuffGeometry.face(
                           var14[var16 + 1] + var6, var14[var16 + 2] + var8, var14[var16 + 3] + var10, var14[var16 + 4], var14[var16 + 5], this.corners
                        );
                     } else {
                        PuffGeometry.flat(
                           var14[var16 + 1] + var6,
                           var14[var16 + 2] + var8,
                           var14[var16 + 3] + var10,
                           var14[var16 + 4],
                           var14[var16 + 5],
                           var14[var16 + 13],
                           this.corners
                        );
                     }

                     var18 = SmokePuffs.polygonFill(var1, this.corners);
                  }

                  this.fills[var15] = var18;
                  var12 += var18;
               }

               if (var12 <= var2) {
                  return true;
               } else if (var12 > 1.15 * var2) {
                  return false;
               } else {
                  for (int var21 = 0; var21 < this.count; var21++) {
                     this.order[var21] = (long)Float.floatToIntBits(2.0F - (float)var14[var21 * 20 + 19]) << 32 | var21;
                  }

                  Arrays.sort(this.order, 0, this.count);
                  double var22 = 0.0;

                  for (int var23 = 0; var23 < this.count; var23++) {
                     int var24 = (int)this.order[var23];
                     this.left[var24] = var22 + this.fills[var24] > var2;
                     if (this.left[var24]) {
                        this.trimmed++;
                     } else {
                        var22 += this.fills[var24];
                     }
                  }

                  return true;
               }
            }
         }
      }

      boolean fits(FarView var1) {
         if (!this.anchored) {
            return true;
         } else {
            Vec3 var2 = var1.camera();
            double var3 = var2.x - this.ex;
            double var5 = var2.y - this.ey;
            double var7 = var2.z - this.ez;
            return Math.abs(var1.pixel() / this.pixel - 1.0) <= 0.03
               && Math.abs(var1.edge() / this.edge - 1.0) <= 0.03
               && var3 * var3 + var5 * var5 + var7 * var7 <= 1.0;
         }
      }

      private int next(FxAtlas.Sprite var1) {
         if (this.count == this.sprites.length) {
            this.sprites = Arrays.copyOf(this.sprites, 2 * this.count);
            this.calls = Arrays.copyOf(this.calls, 2 * this.count * 20);
            this.fills = new double[2 * this.count];
            this.order = new long[2 * this.count];
            this.left = new boolean[2 * this.count];
         }

         this.sprites[this.count] = var1;
         this.calls[this.count * 20 + 19] = this.rank;
         return this.count++ * 20;
      }

      @Override
      public void puff6(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         FxAtlas.Sprite var11,
         float var12,
         float var13,
         float var14,
         float var15,
         float var16,
         float var17
      ) {
         int var18 = this.next(var11);
         double[] var19 = this.calls;
         var19[var18] = 0.0;
         var19[var18 + 1] = var1;
         var19[var18 + 2] = var3;
         var19[var18 + 3] = var5;
         var19[var18 + 4] = var7;
         var19[var18 + 5] = var9;
         var19[var18 + 6] = var12;
         var19[var18 + 7] = var13;
         var19[var18 + 8] = var14;
         var19[var18 + 9] = var15;
         var19[var18 + 10] = var16;
         var19[var18 + 11] = var17;
      }

      @Override
      public void puff6Flat(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         FxAtlas.Sprite var15,
         float var16,
         float var17,
         float var18,
         float var19,
         float var20,
         float var21
      ) {
         int var22 = this.next(var15);
         double[] var23 = this.calls;
         var23[var22] = 1.0;
         var23[var22 + 1] = var1;
         var23[var22 + 2] = var3;
         var23[var22 + 3] = var5;
         var23[var22 + 4] = var7;
         var23[var22 + 5] = var9;
         var23[var22 + 6] = var16;
         var23[var22 + 7] = var17;
         var23[var22 + 8] = var18;
         var23[var22 + 9] = var19;
         var23[var22 + 10] = var20;
         var23[var22 + 11] = var21;
         var23[var22 + 12] = var11;
         var23[var22 + 13] = var13;
      }

      @Override
      public boolean ribbon(
         double var1,
         double var3,
         double var5,
         double var7,
         float var9,
         int var10,
         double var11,
         double var13,
         double var15,
         double var17,
         float var19,
         int var20,
         float var21,
         float var22,
         float var23,
         float[] var24
      ) {
         int var25 = this.next((FxAtlas.Sprite)null);
         double[] var26 = this.calls;
         var26[var25] = 2.0;
         var26[var25 + 1] = var1;
         var26[var25 + 2] = var3;
         var26[var25 + 3] = var5;
         var26[var25 + 4] = var7;
         var26[var25 + 5] = var9;
         var26[var25 + 6] = var10;
         var26[var25 + 7] = var11;
         var26[var25 + 8] = var13;
         var26[var25 + 9] = var15;
         var26[var25 + 10] = var17;
         var26[var25 + 11] = var19;
         var26[var25 + 12] = var20;
         var26[var25 + 13] = var21;
         var26[var25 + 14] = var22;
         var26[var25 + 15] = var23;
         var26[var25 + 16] = var24[0];
         var26[var25 + 17] = var24[1];
         var26[var25 + 18] = var24[2];
         return true;
      }

      @Override
      public void veil(SmokePuffs.Veil var1, int var2) {
         throw new IllegalStateException("veil is laid at replay");
      }

      void veil(double[] var1, int var2) {
         if (this.veils.length < var2 * 10) {
            this.veils = new double[Math.max(var2, 2 * this.veils.length / 10) * 10];
         }

         System.arraycopy(var1, 0, this.veils, 0, var2 * 10);
         this.veilCount = var2;
      }

      void replay(FarView var1, SmokePuffs.Out var2, SmokePuffs.Draw var3) {
         if (this.anchored) {
            Vec3 var4 = var1.camera();
            double var5 = this.ex - var4.x;
            double var7 = this.ey - var4.y;
            double var9 = this.ez - var4.z;
            double[] var11 = this.calls;

            for (int var12 = 0; var12 < this.count; var12++) {
               if (this.trimmed <= 0 || !this.left[var12]) {
                  int var13 = var12 * 20;
                  int var14 = (int)var11[var13];
                  if (var14 == 0) {
                     var2.puff6(
                        var11[var13 + 1] + var5,
                        var11[var13 + 2] + var7,
                        var11[var13 + 3] + var9,
                        var11[var13 + 4],
                        var11[var13 + 5],
                        this.sprites[var12],
                        (float)var11[var13 + 6],
                        (float)var11[var13 + 7],
                        (float)var11[var13 + 8],
                        (float)var11[var13 + 9],
                        (float)var11[var13 + 10],
                        (float)var11[var13 + 11]
                     );
                  } else if (var14 == 1) {
                     var2.puff6Flat(
                        var11[var13 + 1] + var5,
                        var11[var13 + 2] + var7,
                        var11[var13 + 3] + var9,
                        var11[var13 + 4],
                        var11[var13 + 5],
                        var11[var13 + 12],
                        var11[var13 + 13],
                        this.sprites[var12],
                        (float)var11[var13 + 6],
                        (float)var11[var13 + 7],
                        (float)var11[var13 + 8],
                        (float)var11[var13 + 9],
                        (float)var11[var13 + 10],
                        (float)var11[var13 + 11]
                     );
                  } else {
                     this.joint[0] = (float)var11[var13 + 16];
                     this.joint[1] = (float)var11[var13 + 17];
                     this.joint[2] = (float)var11[var13 + 18];
                     var2.ribbon(
                        var11[var13 + 1] + var5,
                        var11[var13 + 2] + var7,
                        var11[var13 + 3] + var9,
                        var11[var13 + 4],
                        (float)var11[var13 + 5],
                        (int)var11[var13 + 6],
                        var11[var13 + 7] + var5,
                        var11[var13 + 8] + var7,
                        var11[var13 + 9] + var9,
                        var11[var13 + 10],
                        (float)var11[var13 + 11],
                        (int)var11[var13 + 12],
                        (float)var11[var13 + 13],
                        (float)var11[var13 + 14],
                        (float)var11[var13 + 15],
                        this.joint
                     );
                  }
               }
            }

            var3.lay(var1, var2, this.veils, this.veilCount, var5, var7, var9);
         }
      }
   }

   static final class TubeGroups {
      private long[] tube = new long[64];
      private int[] next = new int[64];
      private int[] tail = new int[64];
      private final SmokePuffs.Cells owners = new SmokePuffs.Cells();

      void reset() {
         this.owners.clear();
      }

      void add(int var1, long var2) {
         if (var1 >= this.tube.length) {
            int var4 = Math.max(2 * this.tube.length, var1 + 1);
            this.tube = Arrays.copyOf(this.tube, var4);
            this.next = Arrays.copyOf(this.next, var4);
            this.tail = Arrays.copyOf(this.tail, var4);
         }

         this.tube[var1] = var2;
         this.next[var1] = -1;
         this.tail[var1] = var1;
         this.owners.put(key(var1, var2), var1);
      }

      boolean disjoint(int var1, int var2) {
         int var3 = var2;

         while (var3 >= 0) {
            if (this.owners.get(key(var1, this.tube[var3])) >= 0) {
               return false;
            }

            var3 = this.next[var3];
         }

         return true;
      }

      void join(int var1, int var2) {
         int var3 = var2;

         while (var3 >= 0) {
            this.owners.put(key(var1, this.tube[var3]), var1);
            var3 = this.next[var3];
         }

         this.next[this.tail[var1]] = var2;
         this.tail[var1] = this.tail[var2];
      }

      private static long key(int var0, long var1) {
         return SmokePuffs.mix(SmokePuffs.mix(var0 + 6364136223846793005L) ^ var1);
      }
   }

   static final class Veil {
      static final int N = 13;
      double extent;
      final double[] tau = new double[169];
      final float[] r = new float[169];
      final float[] g = new float[169];
      final float[] b = new float[169];
      final float[] soft = new float[169];
      final float[] depth = new float[169];
      final Vector3f forward = new Vector3f();
      final Vector3f left = new Vector3f();
      final Vector3f up = new Vector3f();
      private final double[] moments = new double[2];

      static double half(double var0, double var2, double var4) {
         double var6 = Math.max(0.0, var2 - Math.sqrt(3.0) * var4);
         double var8 = Math.max(var6, var2 + Math.sqrt(3.0) * var4);
         double var10 = var0 > 1.0E-6 ? -Math.log(1.0 - 0.5 * -Math.expm1(-var0)) / var0 : 0.5;
         return var6 + var10 * (var8 - var6);
      }

      double at(int var1) {
         return this.extent * (2.0 * var1 / 12.0 - 1.0);
      }

      static int index(int var0, int var1) {
         return var1 * 13 + var0;
      }

      float alpha(int var1) {
         return (float)(1.0 - Math.exp(-this.tau[var1]));
      }

      SmokePuffs.Veil copy() {
         SmokePuffs.Veil var1 = new SmokePuffs.Veil();
         var1.extent = this.extent;
         System.arraycopy(this.tau, 0, var1.tau, 0, this.tau.length);
         System.arraycopy(this.r, 0, var1.r, 0, this.r.length);
         System.arraycopy(this.g, 0, var1.g, 0, this.g.length);
         System.arraycopy(this.b, 0, var1.b, 0, this.b.length);
         System.arraycopy(this.soft, 0, var1.soft, 0, this.soft.length);
         System.arraycopy(this.depth, 0, var1.depth, 0, this.depth.length);
         var1.forward.set(this.forward);
         var1.left.set(this.left);
         var1.up.set(this.up);
         return var1;
      }

      boolean any() {
         for (double var4 : this.tau) {
            if (-Math.expm1(-var4) >= 0.002) {
               return true;
            }
         }

         return false;
      }

      float depth() {
         double var1 = 0.0;
         double var3 = 0.0;

         for (int var5 = 0; var5 < this.depth.length; var5++) {
            double var6 = this.alpha(var5);
            var1 += var6;
            var3 += var6 * this.depth[var5];
         }

         return var1 > 0.0 ? (float)(var3 / var1) : 2.0F;
      }

      double place(int var1, int var2, int var3) {
         double var4 = this.at(var1);
         double var6 = this.at(var2);

         return switch (var3) {
            case 0 -> 2.0 * (this.forward.x + var4 * this.left.x + var6 * this.up.x);
            case 1 -> 2.0 * (this.forward.y + var4 * this.left.y + var6 * this.up.y);
            default -> 2.0 * (this.forward.z + var4 * this.left.z + var6 * this.up.z);
         };
      }

      double through(double var1, double var3) {
         double var5 = Mth.clamp((var1 + this.extent) / (2.0 * this.extent) * 12.0, 0.0, 11.999999999);
         double var7 = Mth.clamp((var3 + this.extent) / (2.0 * this.extent) * 12.0, 0.0, 11.999999999);
         int var9 = (int)var5;
         int var10 = (int)var7;
         double var11 = var5 - var9;
         double var13 = var7 - var10;
         double var15 = var11 >= var13
            ? (1.0 - var11) * this.alpha(index(var9, var10))
               + (var11 - var13) * this.alpha(index(var9 + 1, var10))
               + var13 * this.alpha(index(var9 + 1, var10 + 1))
            : (1.0 - var13) * this.alpha(index(var9, var10))
               + (var13 - var11) * this.alpha(index(var9, var10 + 1))
               + var11 * this.alpha(index(var9 + 1, var10 + 1));
         return 1.0 - var15;
      }

      void fill(FarView var1, double[] var2, int var3) {
         this.forward.set(var1.forward());
         this.left.set(var1.left());
         this.up.set(var1.up());
         this.extent = Math.min(Math.tan(Math.min(var1.edge(), 1.45)) * 1.2, 8.0);
         Arrays.fill(this.tau, 0.0);
         Arrays.fill(this.r, 0.0F);
         Arrays.fill(this.g, 0.0F);
         Arrays.fill(this.b, 0.0F);
         Arrays.fill(this.soft, 0.0F);
         Arrays.fill(this.depth, 0.0F);

         for (int var4 = 0; var4 < 13; var4++) {
            for (int var5 = 0; var5 < 13; var5++) {
               double var6 = this.at(var5);
               double var8 = this.at(var4);
               double var10 = this.forward.x + var6 * this.left.x + var8 * this.up.x;
               double var12 = this.forward.y + var6 * this.left.y + var8 * this.up.y;
               double var14 = this.forward.z + var6 * this.left.z + var8 * this.up.z;
               double var16 = Math.sqrt(var10 * var10 + var12 * var12 + var14 * var14);
               var10 /= var16;
               var12 /= var16;
               var14 /= var16;
               int var18 = index(var5, var4);
               double var19 = 0.0;
               double var21 = 0.0;
               double var23 = 0.0;
               double var25 = 0.0;
               double var27 = 0.0;
               double var29 = 0.0;

               for (int var31 = 0; var31 < var3; var31++) {
                  int var32 = var31 * 10;
                  double var33 = SmokePuffs.sightDepth(
                     var2[var32], var2[var32 + 1], var2[var32 + 2], var2[var32 + 3], var2[var32 + 4], var2[var32 + 5], var10, var12, var14
                  );
                  double var35 = -Math.expm1(-var33) * var2[var32 + 9];
                  if (var35 > 1.0E-6) {
                     double var37 = -Math.log1p(-Math.min(var35, 0.999));
                     var25 += var37;
                     var19 += var37 * var2[var32 + 6];
                     var21 += var37 * var2[var32 + 7];
                     var23 += var37 * var2[var32 + 8];
                     SmokePuffs.sightMoments(var2[var32], var2[var32 + 1], var2[var32 + 2], var2[var32 + 3], var2[var32 + 4], var10, var12, var14, this.moments);
                     var27 += var37 * this.moments[0];
                     var29 += var37 * (this.moments[1] + this.moments[0] * this.moments[0]);
                  }
               }

               this.tau[var18] = var25;
               if (var25 > 0.0) {
                  this.r[var18] = (float)(var19 / var25);
                  this.g[var18] = (float)(var21 / var25);
                  this.b[var18] = (float)(var23 / var25);
                  double var42 = var27 / var25;
                  double var43 = Math.sqrt(Math.max(0.0, var29 / var25 - var42 * var42));
                  double var44 = half(var25, var42, var43);
                  this.depth[var18] = (float)Math.max(2.0, var44);
                  this.soft[var18] = (float)Math.max(1.0, 2.0 * (var44 - 2.0 * var16));
               }
            }
         }
      }
   }

   static final class Worker implements SmokePuffs.Planner {
      private final String name;
      private final Object lock = new Object();
      @Nullable
      private Thread thread;
      @Nullable
      private Runnable task;
      private boolean busy;
      private boolean warned;

      Worker(String var1) {
         this.name = var1;
      }

      @Override
      public void start(Runnable var1) {
         synchronized (this.lock) {
            this.task = var1;
            this.busy = true;
            if (this.thread == null) {
               Thread var3 = new Thread(this::loop, this.name);
               var3.setDaemon(true);
               this.thread = var3;
               var3.start();
            }

            this.lock.notifyAll();
         }
      }

      private void loop() {
         Thread var1 = Thread.currentThread();

         while (true) {
            Runnable var2;
            synchronized (this.lock) {
               while (this.task == null && this.thread == var1) {
                  try {
                     this.lock.wait();
                  } catch (InterruptedException var19) {
                     return;
                  }
               }

               if (this.thread != var1) {
                  return;
               }

               var2 = this.task;
               this.task = null;
            }

            try {
               var2.run();
            } catch (Throwable var20) {
               if (!this.warned) {
                  this.warned = true;
                  Inbound.LOG.error("Smoke plan failed; the frame keeps the previous plan", var20);
               }
            } finally {
               synchronized (this.lock) {
                  this.busy = false;
                  this.lock.notifyAll();
               }
            }
         }
      }

      @Override
      public boolean await(long var1) {
         synchronized (this.lock) {
            long var4 = System.nanoTime() + var1;

            while (this.busy) {
               long var6 = var4 - System.nanoTime();
               if (var6 <= 0L) {
                  return false;
               }

               try {
                  this.lock.wait(var6 / 1000000L, (int)(var6 % 1000000L));
               } catch (InterruptedException var10) {
                  Thread.currentThread().interrupt();
                  return false;
               }
            }

            return true;
         }
      }

      @Override
      public void stop() {
         boolean var1 = false;
         Thread var2;
         synchronized (this.lock) {
            while (this.busy) {
               try {
                  this.lock.wait();
               } catch (InterruptedException var7) {
                  var1 = true;
               }
            }

            var2 = this.thread;
            this.thread = null;
            this.task = null;
            this.lock.notifyAll();
         }

         if (var2 != null) {
            try {
               var2.join(1000L);
            } catch (InterruptedException var6) {
               var1 = true;
            }
         }

         if (var1) {
            Thread.currentThread().interrupt();
         }
      }
   }
}
