package com.flpv.inbound.guidance;

import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.util.Relief;
import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Autopilot {
   private static final double HOLD_COURSE = 8.0;
   static final double DIVE_MARGIN = 1.5;
   static final int SIGHT_RECHECK = 4;
   static final double CORRIDOR_HALF_WIDTH = 1.5;
   static final int TRACK_TICKS = 64;
   private static final int TRACK_STEP = 4;
   static final double CLIMB_SHARE = 0.5;
   static final int REACTION_TICKS = 30;
   static final int REFRESH_TICKS = 4;

   public static double cruiseAltitude(double var0, double var2, int var4, double var5, boolean var7) {
      if (var4 <= 0) {
         return var0;
      } else {
         double var8 = var7 ? Mth.clamp((var5 - 280.0) / (180.0 + var4 * 3.0), 0.0, 1.0) : 1.0;
         var8 *= var8 * (3.0 - 2.0 * var8);
         return var0 + Math.max(0.0, var2 + var4 - var0) * var8;
      }
   }

   private Autopilot() {
   }

   public static boolean insideTurn(Vec3 var0, Vec3 var1, double var2, Vec3 var4, double var5) {
      double var7 = Math.sqrt(var1.x * var1.x + var1.z * var1.z);
      if (!(var7 < 1.0E-6) && !(var2 <= 0.0)) {
         double var9 = var1.x / var7;
         double var11 = var1.z / var7;
         double var13 = var4.x - var0.x;
         double var15 = var4.z - var0.z;
         double var17 = WeaponSpec.turnRadius(var2 * var7, var5) * 1.2;
         double var19 = -var11;
         double var21 = var9;
         if (var19 * var13 + var9 * var15 < 0.0) {
            var19 = -var19;
            var21 = -var9;
         }

         double var23 = var13 - var19 * var17;
         double var25 = var15 - var21 * var17;
         return var23 * var23 + var25 * var25 < var17 * var17;
      } else {
         return false;
      }
   }

   public static boolean outOfTurn(Craft var0, Vec3 var1, Bearing var2, double var3, double var5) {
      return outOfTurn(var0.position(), var0.flight().forward(), var0.speed(), var1, var2, var3, var5);
   }

   static boolean outOfTurn(Vec3 var0, Vec3 var1, double var2, Vec3 var4, Bearing var5, double var6, double var8) {
      return var5.horizontal() > var6 && insideTurn(var0, var1, var2, var4, var8);
   }

   public static void steer(Craft var0, boolean var1, Bearing var2, Autopilot.Turn var3) {
      steer(var0.flight(), var1, var2, var3);
   }

   static void steer(FlightController var0, boolean var1, Bearing var2, Autopilot.Turn var3) {
      if (var1) {
         var0.settleYaw(var3.settle());
      } else if (var2.horizontal() > 8.0) {
         var0.steerYaw(var2.yaw(), var3.gain(), var3.rate(), var3.accel());
      }
   }

   public static double turnDistance(Craft var0, Vec3 var1, Bearing var2, double var3, double var5) {
      Vec3 var7 = var0.position();
      Vec3 var8 = var0.flight().forward();
      boolean var9 = (var1.x - var7.x) * var8.x + (var1.z - var7.z) * var8.z < 0.0;
      double var10 = var9 ? 180.0F - var2.pitch() : var2.pitch();
      double var12 = Math.max(0.0, var10 - var0.flight().pitch());
      double var14 = var12 <= var3 * var3 / var5 ? 2.0 * Math.sqrt(var12 / var5) : var12 / var3 + var3 / var5;
      return var0.speed() * var14;
   }

   static double gradient(double var0) {
      return Math.tan(Math.toRadians(var0 * 0.5));
   }

   public static double reliefAhead(Craft var0, Vec3 var1, Autopilot.Turn var2, WeaponSpec.Airframe var3) {
      return climbOver(
         track(var0, var1, var2, var3.attack().reattackMin(), var3.reliefLookahead()), var0.speed(), var3.handling().climbAngle(), var0.reliefSurvey()
      );
   }

   public static double climbOver(double[] var0, double var1, double var3, Relief var5) {
      return Corridor.highest(var0, 1.5, climb(var1, var3), var5);
   }

   static Corridor.Climb climb(double var0, double var2) {
      return new Corridor.Climb(30.0 * var0, gradient(var2));
   }

   public static double reliefAlong(double[] var0, Relief var1) {
      return Corridor.highest(var0, 1.5, Corridor.Climb.NONE, var1);
   }

   static double[] track(Craft var0, Vec3 var1, Autopilot.Turn var2, double var3, double var5) {
      Vec3 var7 = var0.position();
      double[] var8 = new double[38];
      int var9 = 0;
      var8[var9++] = var7.x;
      var8[var9++] = var7.z;
      if (var5 <= 0.0) {
         return Arrays.copyOf(var8, var9);
      } else {
         FlightController var10 = var0.flight().copy();
         double var11 = Math.max(0.5, var0.speed());
         double var13 = var7.x;
         double var15 = var7.z;
         double var17 = 0.0;

         for (int var19 = 1; var19 <= 64 && var17 < var5; var19++) {
            Vec3 var20 = new Vec3(var13, var7.y, var15);
            Bearing var21 = Bearing.of(var20, var1);
            steer(var10, outOfTurn(var20, var10.forward(), var11, var1, var21, var3, var2.rate()), var21, var2);
            double var22 = Math.toRadians(var10.yaw());
            double var24 = Math.min(var11, var5 - var17);
            var13 -= Math.sin(var22) * var24;
            var15 += Math.cos(var22) * var24;
            var17 += var24;
            if (var19 % 4 == 0 || var17 >= var5) {
               var8[var9++] = var13;
               var8[var9++] = var15;
            }
         }

         if (var17 < var5) {
            double var30 = Math.toRadians(var10.yaw());
            double var31 = var5 - var17;
            var8[var9++] = var13 - Math.sin(var30) * var31;
            var8[var9++] = var15 + Math.cos(var30) * var31;
         }

         return Arrays.copyOf(var8, var9);
      }
   }

   public static final class ReliefSensor {
      private double value;
      private Vec3 at;
      private int age;

      public double reliefAhead(Craft var1, Vec3 var2, Autopilot.Turn var3, WeaponSpec.Airframe var4) {
         Vec3 var5 = var1.position();
         if (this.at == null || this.age >= 4) {
            this.value = Autopilot.reliefAhead(var1, var2, var3, var4);
            this.at = var5;
            this.age = 0;
         }

         this.age++;
         return this.value + Autopilot.gradient(var4.handling().climbAngle()) * Math.hypot(var5.x - this.at.x, var5.z - this.at.z);
      }
   }

   public static final class Sightline {
      private boolean blocked;
      private boolean committed;
      private int wait;

      public boolean masked(Craft var1, Vec3 var2, Bearing var3, double var4, double var6, double var8) {
         if (this.committed) {
            return false;
         } else if (var3.distance() <= Autopilot.turnDistance(var1, var2, var3, var6, var8) * 1.5) {
            this.committed = true;
            return false;
         } else if (this.wait > 0) {
            this.wait--;
            return this.blocked;
         } else {
            this.blocked = var1.clearAlong(var2, var4) != Double.POSITIVE_INFINITY;
            this.wait = 3;
            return this.blocked;
         }
      }

      public boolean forced() {
         return this.committed && this.blocked;
      }

      public void forget() {
         this.wait = 0;
         this.blocked = false;
         this.committed = false;
      }
   }

   public record Turn(double gain, double rate, double accel, double settle) {
      public static Autopilot.Turn of(double var0, WeaponSpec.Agility var2) {
         return new Autopilot.Turn(var0, var2.turnRate(), var2.turnAccel(), var2.turnAccel());
      }
   }
}
