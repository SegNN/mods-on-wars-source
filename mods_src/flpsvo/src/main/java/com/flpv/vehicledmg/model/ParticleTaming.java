package com.flpv.vehicledmg.model;

import java.util.Locale;

public final class ParticleTaming {
   public static final String DESTROYED_VARIABLE = "damage_totaled";

   private ParticleTaming() {
   }

   public static ParticleTaming.Category categorize(String var0) {
      String var1 = var0 == null ? "" : var0.toLowerCase(Locale.ROOT);
      if (var1.contains("smoke") || var1.contains("cloud") || var1.contains("steam") || var1.contains("dust") || var1.contains("mist")) {
         return ParticleTaming.Category.SMOKE;
      } else {
         return !var1.contains("fire") && !var1.contains("flame") && !var1.contains("burn") && !var1.contains("blaze") && !var1.contains("ember")
            ? ParticleTaming.Category.DEBRIS
            : ParticleTaming.Category.FLAME;
      }
   }

   public static boolean isExplosionSound(String var0, boolean var1) {
      if (!var1 && var0 != null) {
         String var2 = var0.toLowerCase(Locale.ROOT);
         return var2.contains("explosion") || var2.contains("explode") || var2.contains("blast") || var2.contains("detonat") || var2.contains("boom");
      } else {
         return false;
      }
   }

   public static boolean isContinuousFlame(ParticleTaming.Params var0) {
      return categorize(var0.texture) == ParticleTaming.Category.FLAME && var0.spawnEveryTick;
   }

   public static void tame(ParticleTaming.Params var0, ParticleTaming.Hull var1, boolean var2) {
      ParticleTaming.Category var3 = categorize(var0.texture);
      if (var3 == ParticleTaming.Category.FLAME && var0.spawnEveryTick && var2) {
         var0.quantity = 0;
      } else {
         clampPos(var0, var1);
         switch (var3) {
            case FLAME:
               var0.spread = new double[]{0.5, 0.15, 0.5};
               var0.initial = new double[]{0.0, 0.6, 0.0};
               var0.movement = new double[]{0.0, 6.0E-4, 0.0};
               var0.terminal = new double[]{0.01, 0.035, 0.01};
               var0.movementDuration = 24;
               var0.stopsOnGround = false;
               var0.duration = var0.duration <= 0 ? 40 : Math.min(var0.duration, 45);
               var0.scale = capScale(var0.scale, 2.2F);
               var0.toScale = var0.toScale > 0.0F ? Math.min(var0.toScale, var0.scale > 0.0F ? var0.scale : 2.2F) : var0.toScale;
               break;
            case SMOKE:
               var0.spread = new double[]{clamp(get(var0.spread, 0), 0.8), clamp(get(var0.spread, 1), 0.4), clamp(get(var0.spread, 2), 0.8)};
               var0.initial = new double[]{
                  clamp(get(var0.initial, 0), 0.4), Math.max(var0.spread[1], Math.min(1.2, get(var0.initial, 1))), clamp(get(var0.initial, 2), 0.4)
               };
               var0.movement = new double[]{
                  clamp(get(var0.movement, 0), 0.001), Math.max(0.0, Math.min(8.0E-4, get(var0.movement, 1))), clamp(get(var0.movement, 2), 0.001)
               };
               var0.terminal = new double[]{0.015, 0.045, 0.015};
               if (var0.movementDuration <= 0 || var0.movementDuration > 40) {
                  var0.movementDuration = 40;
               }

               var0.duration = var0.duration <= 0 ? 80 : Math.min(var0.duration, var0.spawnEveryTick ? 60 : 300);
               var0.scale = capScale(var0.scale, 6.0F);
               var0.toScale = capScale(var0.toScale, 8.0F);
               break;
            default:
               if (var0.spread != null) {
                  var0.spread = new double[]{
                     Math.min(Math.abs(var0.spread[0]), 0.6), Math.min(Math.abs(var0.spread[1]), 1.2), Math.min(Math.abs(var0.spread[2]), 0.6)
                  };
               }

               if (var0.initial != null) {
                  var0.initial = new double[]{clamp(var0.initial[0], 0.3), Math.min(var0.initial[1], 2.5), clamp(var0.initial[2], 0.3)};
               }

               if (!var0.ignoreCollision) {
                  var0.stopsOnGround = true;
               }

               if (var0.duration > 0) {
                  var0.duration = Math.min(var0.duration, 200);
               }

               var0.scale = capScale(var0.scale, 8.0F);
               var0.toScale = capScale(var0.toScale, 8.0F);
         }
      }
   }

   private static double get(double[] var0, int var1) {
      return var0 == null ? 0.0 : var0[var1];
   }

   private static double clamp(double var0, double var2) {
      return Math.max(-var2, Math.min(var2, var0));
   }

   private static float capScale(float var0, float var1) {
      return var0 > var1 ? var1 : var0;
   }

   private static void clampPos(ParticleTaming.Params var0, ParticleTaming.Hull var1) {
      if (var0.pos != null) {
         if (var1 == null) {
            var0.pos = new double[]{clamp(var0.pos[0], 1.2), Math.max(0.2, Math.min(2.2, var0.pos[1])), clamp(var0.pos[2], 2.5)};
         } else {
            double var2 = var1.maxY - var1.minY;
            var0.pos = new double[]{
               Math.max(var1.minX * 0.8, Math.min(var1.maxX * 0.8, var0.pos[0])),
               Math.max(var1.minY + 0.15 * var2, Math.min(var1.minY + 0.85 * var2, var0.pos[1])),
               Math.max(var1.minZ * 0.8, Math.min(var1.maxZ * 0.8, var0.pos[2]))
            };
         }
      }
   }

   public static ParticleTaming.Flight simulate(ParticleTaming.Params var0, double var1, double var3, double var5, double var7) {
      double[] var9 = new double[3];
      double[] var10 = new double[]{var3, var5, var7};
      int var11 = var0.duration > 0 ? var0.duration : 20;
      if (var0.initial != null) {
         for (int var12 = 0; var12 < 3; var12++) {
            if (var0.spread != null) {
               var9[var12] = 2.0 * var0.spread[var12] * var10[var12] - var0.spread[var12] + var0.initial[var12];
            } else {
               var9[var12] = var0.initial[var12] + 0.2 - var10[var12] * 0.4;
            }

            var9[var12] *= 0.1;
         }
      }

      double[] var22 = (double[])var9.clone();
      double[] var13 = new double[3];
      ParticleTaming.Flight var14 = new ParticleTaming.Flight();
      boolean var15 = false;

      for (int var16 = 1; var16 <= var11; var16++) {
         var14.ticks = var16;
         if (var0.stopsOnGround && var15) {
            break;
         }

         if (var0.movementDuration != 0 && var16 <= var0.movementDuration) {
            double var17 = (double)(var0.movementDuration - var16) / var0.movementDuration;

            for (int var19 = 0; var19 < 3; var19++) {
               double var20 = Math.abs(var22[var19] * var17);
               if (Math.abs(var9[var19]) > var20) {
                  var9[var19] = Math.signum(var9[var19]) * var20;
               }
            }
         }

         if (var0.movement != null) {
            for (int var23 = 0; var23 < 3; var23++) {
               var9[var23] += var0.movement[var23];
            }
         }

         if (var0.terminal != null) {
            for (int var24 = 0; var24 < 3; var24++) {
               var9[var24] = Math.max(-var0.terminal[var24], Math.min(var0.terminal[var24], var9[var24]));
            }
         }

         for (int var25 = 0; var25 < 3; var25++) {
            var13[var25] += var9[var25];
         }

         if (!var0.ignoreCollision && var13[1] <= -var1 && var9[1] < 0.0) {
            var13[1] = -var1;
            var15 = true;
         }

         var14.maxSideways = Math.max(var14.maxSideways, Math.hypot(var13[0], var13[2]));
         var14.maxUp = Math.max(var14.maxUp, var13[1]);
         var14.maxDown = Math.min(var14.maxDown, var13[1]);
      }

      return var14;
   }

   public static enum Category {
      FLAME,
      SMOKE,
      DEBRIS;
   }

   public static final class Flight {
      public double maxSideways;
      public double maxUp;
      public double maxDown;
      public int ticks;
   }

   public static final class Hull {
      public final double minX;
      public final double maxX;
      public final double minY;
      public final double maxY;
      public final double minZ;
      public final double maxZ;

      public Hull(double var1, double var3, double var5, double var7, double var9, double var11) {
         this.minX = var1;
         this.maxX = var3;
         this.minY = var5;
         this.maxY = var7;
         this.minZ = var9;
         this.maxZ = var11;
      }
   }

   public static final class Params {
      public double[] pos;
      public double[] spread;
      public double[] initial;
      public double[] movement;
      public double[] terminal;
      public int duration;
      public int movementDuration;
      public int quantity = 1;
      public float scale;
      public float toScale;
      public boolean stopsOnGround;
      public boolean ignoreCollision;
      public boolean spawnEveryTick;
      public String texture = "";

      public ParticleTaming.Params copy() {
         ParticleTaming.Params var1 = new ParticleTaming.Params();
         var1.pos = this.pos == null ? null : (double[])this.pos.clone();
         var1.spread = this.spread == null ? null : (double[])this.spread.clone();
         var1.initial = this.initial == null ? null : (double[])this.initial.clone();
         var1.movement = this.movement == null ? null : (double[])this.movement.clone();
         var1.terminal = this.terminal == null ? null : (double[])this.terminal.clone();
         var1.duration = this.duration;
         var1.movementDuration = this.movementDuration;
         var1.quantity = this.quantity;
         var1.scale = this.scale;
         var1.toScale = this.toScale;
         var1.stopsOnGround = this.stopsOnGround;
         var1.ignoreCollision = this.ignoreCollision;
         var1.spawnEveryTick = this.spawnEveryTick;
         var1.texture = this.texture;
         return var1;
      }
   }
}
