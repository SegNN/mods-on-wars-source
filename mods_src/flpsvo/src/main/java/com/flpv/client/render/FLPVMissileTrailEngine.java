package com.flpv.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class FLPVMissileTrailEngine {
   public static final int FP5_TRAIL_SPAWN_INTERVAL = 1;
   public static final int FP5_TRAIL_MAX_PARTICLES_PER_TICK = 2;
   public static final int FP5_TRAIL_LIFETIME = 55;
   public static final float FP5_TRAIL_SCALE = 1.4F;
   public static final float FP5_TRAIL_SPREAD = 0.1F;
   public static final float FP5_TRAIL_TURBULENCE = 0.02F;
   public static final double FP5_NOZZLE_OFFSET = 1.45;
   public static final double FP5_TRAIL_LOD_DISTANCE_FAR = 350.0;
   public static final double FP5_TRAIL_LOD_DISTANCE_MID = 160.0;
   public static final int X101_TRAIL_SPAWN_INTERVAL = 1;
   public static final int X101_TRAIL_MAX_PARTICLES_PER_TICK = 2;
   public static final int X101_TRAIL_LIFETIME = 65;
   public static final float X101_TRAIL_SCALE = 1.1F;
   public static final float X101_TRAIL_SPREAD = 0.06F;
   public static final float X101_TRAIL_TURBULENCE = 0.012F;
   public static final double X101_NOZZLE_OFFSET = 1.9;
   public static final double X101_TRAIL_LOD_DISTANCE_FAR = 380.0;
   public static final double X101_TRAIL_LOD_DISTANCE_MID = 180.0;

   private FLPVMissileTrailEngine() {
   }

   public static void spawnTrail(Level var0, Vec3 var1, Vec3 var2, Vec3 var3, boolean var4) {
      if (var0 != null && var0.isClientSide) {
         Minecraft var5 = Minecraft.getInstance();
         if (var5.player != null) {
            double var6 = var5.player.getX();
            double var8 = var5.player.getEyeY();
            double var10 = var5.player.getZ();
            double var12 = var2.x - var6;
            double var14 = var2.y - var8;
            double var16 = var2.z - var10;
            double var18 = var12 * var12 + var14 * var14 + var16 * var16;
            double var20 = var4 ? 350.0 : 380.0;
            if (!(var18 > var20 * var20)) {
               double var22 = Math.sqrt(var18);
               if (var22 > 50.0) {
                  Vec3 var24 = var5.player.getViewVector(1.0F);
                  double var25 = 1.0 / var22;
                  double var27 = var24.x * (var12 * var25) + var24.y * (var14 * var25) + var24.z * (var16 * var25);
                  if (var27 < -0.35) {
                     return;
                  }
               }

               double var119 = var4 ? 160.0 : 180.0;
               long var26 = var0.getGameTime();
               if (!(var22 > var119) || (var26 & 1L) != 0L) {
                  double var28 = var3 != null ? var3.x : var2.x - var1.x;
                  double var30 = var3 != null ? var3.y : var2.y - var1.y;
                  double var32 = var3 != null ? var3.z : var2.z - var1.z;
                  double var34 = var28 * var28 + var30 * var30 + var32 * var32;
                  if (var34 < 1.0E-6) {
                     var28 = 0.0;
                     var30 = -1.0;
                     var32 = 0.0;
                  } else {
                     double var36 = 1.0 / Math.sqrt(var34);
                     var28 *= var36;
                     var30 *= var36;
                     var32 *= var36;
                  }

                  double var123 = var4 ? 1.45 : 1.9;
                  double var38 = var4 ? 0.1F : 0.06F;
                  double var40 = var4 ? 0.02F : 0.012F;
                  double var42 = var1.x - var28 * var123;
                  double var44 = var1.y - var30 * var123;
                  double var46 = var1.z - var32 * var123;
                  double var48 = var2.x - var28 * var123;
                  double var50 = var2.y - var30 * var123;
                  double var52 = var2.z - var32 * var123;
                  byte var54 = 1;
                  if (var22 <= var119 && (var4 || (var26 & 1L) == 1L)) {
                     var54 = 2;
                  }

                  double var55 = Math.abs(var30) < 0.92 ? 0.0 : 1.0;
                  double var57 = Math.abs(var30) < 0.92 ? 1.0 : 0.0;
                  double var59 = 0.0;
                  double var61 = var30 * var59 - var32 * var57;
                  double var63 = var32 * var55 - var28 * var59;
                  double var65 = var28 * var57 - var30 * var55;
                  double var67 = Math.sqrt(var61 * var61 + var63 * var63 + var65 * var65);
                  if (var67 > 1.0E-6) {
                     var61 /= var67;
                     var63 /= var67;
                     var65 /= var67;
                  } else {
                     var61 = 1.0;
                     var63 = 0.0;
                     var65 = 0.0;
                  }

                  double var69 = var30 * var65 - var32 * var63;
                  double var71 = var32 * var61 - var28 * var65;
                  double var73 = var28 * var63 - var30 * var61;
                  RandomSource var75 = var0.random;

                  for (int var76 = 0; var76 < var54; var76++) {
                     double var77 = var54 == 1 ? 0.5 : (var76 == 0 ? 0.25 : 0.85);
                     double var79 = var42 + (var48 - var42) * var77;
                     double var81 = var44 + (var50 - var44) * var77;
                     double var83 = var46 + (var52 - var46) * var77;
                     double var85 = var75.nextDouble() * (Math.PI * 2);
                     double var87 = (0.2 + var75.nextDouble() * 0.8) * var38;
                     double var89 = Math.cos(var85);
                     double var91 = Math.sin(var85);
                     double var93 = (var61 * var89 + var69 * var91) * var87;
                     double var95 = (var63 * var89 + var71 * var91) * var87;
                     double var97 = (var65 * var89 + var73 * var91) * var87;
                     double var99 = (var75.nextDouble() - 0.5) * var40;
                     double var101 = (var75.nextDouble() - 0.5) * var40;
                     double var103 = (var75.nextDouble() - 0.5) * var40;
                     double var105 = var79 + var93 + var99;
                     double var107 = var81 + var95 + var101;
                     double var109 = var83 + var97 + var103;
                     double var111 = var4 ? 0.02 : 0.015;
                     double var113 = -var28 * var111 + var93 * 0.05;
                     double var115 = -var30 * var111 + var95 * 0.05 + (0.003 + var75.nextDouble() * 0.003);
                     double var117 = -var32 * var111 + var97 * 0.05;
                     var0.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, var105, var107, var109, var113, var115, var117);
                  }
               }
            }
         }
      }
   }
}
