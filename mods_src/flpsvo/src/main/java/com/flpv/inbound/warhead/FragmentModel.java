package com.flpv.inbound.warhead;

import com.flpv.inbound.nuclear.model.Fragility;
import com.flpv.inbound.strike.Article;
import com.flpv.inbound.strike.WeaponSpec;
import java.util.SplittableRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record FragmentModel(double count, double mu, double speed, double taylor, double impactSpeed, double wall, double inner, double length) {
   public static final double STEEL = 7850.0;
   public static final double AREA_SHAPE = 1.75;
   public static final double CD = 1.21;
   public static final double AIR = 1.225;
   public static final double BELT_SIGMA = Math.toRadians(10.0);
   static final double GURNEY_TNT = 2440.0;
   static final double GURNEY_COMP_B = 2700.0;
   static final double MOTT_TNT = 3.31;
   static final double MOTT_COMP_B = 2.7;
   static final double DETONATION_TNT = 6900.0;
   static final double DETONATION_COMP_B = 7980.0;
   static final double DENSITY_TNT = 1650.0;
   static final double DENSITY_COMP_B = 1720.0;
   static final double RE_COMP_B = 1.33;
   public static final double STOP_J = 3.0;
   public static final double GLASS_J = 3.0;
   public static final double HAZARD_J = 79.0;
   public static final double HAZARD_BETA = 0.5;
   public static final double VITAL_SHARE = 0.45;
   public static final double DEEP_J = 150.0;
   public static final double DEEP_BETA = 0.5;
   public static final double CHIP_J_PER_M2 = 500000.0;
   public static final int MAX_TRACED = 8192;
   public static final double MAX_RANGE = 1000.0;
   public static final double HAZARD_DENSITY = 0.017953321364452424;

   @Nullable
   public static FragmentModel of(WeaponSpec var0) {
      if (var0.charge() <= 0.0) {
         return null;
      } else {
         Article var1 = var0.striker().article();
         Article.Charge var2 = var1.warhead();
         return var2 != null && !(var2.caseMass() <= 0.0) && !(var2.explosive() <= 0.0) ? of(var2, var1.impact() == null ? 0.0 : var1.impact().speed()) : null;
      }
   }

   public static FragmentModel of(Article.Charge var0, double var1) {
      double var3 = Mth.clamp((var0.tnt() / var0.explosive() - 1.0) / 0.33000000000000007, 0.0, 1.0);
      double var5 = lerp(var3, 2440.0, 2700.0);
      double var7 = lerp(var3, 3.31, 2.7);
      double var9 = lerp(var3, 6900.0, 7980.0);
      double var11 = lerp(var3, 1650.0, 1720.0);
      double var13 = var0.explosive() / var11;
      double var15 = var0.caseMass() / 7850.0;
      double var17 = var0.diameter() / 2.0;
      double var19 = var17 / Math.sqrt(1.0 + var15 / var13);
      double var21 = var17 - var19;
      double var23 = 2.0 * var19;
      double var25 = var13 / (Math.PI * var19 * var19);
      double var27 = var0.explosive() / var0.caseMass();
      double var29 = var5 * Math.sqrt(var27 / (1.0 + var27 / 2.0));
      double var31 = var7 * StrictMath.pow(var21, 0.8333333333333334) * StrictMath.cbrt(var23) * (1.0 + var21 / var23);
      double var33 = var31 * var31;
      return new FragmentModel(var0.caseMass() / (2.0 * var33), var33, var29, var29 / (2.0 * var9), var1, var21, var23, var25);
   }

   private static double lerp(double var0, double var2, double var4) {
      return var2 + (var4 - var2) * var0;
   }

   public double meanMass() {
      return 2.0 * this.mu;
   }

   public double shareAbove(double var1) {
      return StrictMath.exp(-Math.sqrt(Math.max(0.0, var1) / this.mu));
   }

   public static double area(double var0) {
      return 1.75 * StrictMath.pow(var0 / 7850.0, 0.6666666666666666);
   }

   public static double dragLength(double var0) {
      return 2.0 * var0 / (1.48225 * area(var0));
   }

   public static double speedAt(double var0, double var2, double var4) {
      return var0 * StrictMath.exp(-var4 / dragLength(var2));
   }

   public static double timeTo(double var0, double var2, double var4) {
      double var6 = dragLength(var2);
      return var6 / var0 * StrictMath.expm1(var4 / var6);
   }

   public static double rangeTo(double var0, double var2, double var4) {
      double var6 = Math.sqrt(2.0 * var4 / var2);
      return var0 <= var6 ? 0.0 : dragLength(var2) * StrictMath.log(var0 / var6);
   }

   public static double energy(double var0, double var2) {
      return 0.5 * var0 * var2 * var2;
   }

   public static boolean chips(double var0, double var2) {
      return energy(var0, var2) / area(var0) >= 500000.0;
   }

   public static double injury(double var0) {
      return Fragility.probability(var0, 79.0, 0.5);
   }

   public static double death(double var0) {
      return 0.45 * Fragility.probability(var0, 150.0, 0.5);
   }

   public int traced() {
      return (int)Math.min(8192.0, Math.ceil(this.count));
   }

   public double weight() {
      return this.count / this.traced();
   }

   public double reach() {
      double var1 = StrictMath.log(Math.max(2.0, this.count));
      double var3 = this.mu * var1 * var1;
      return Math.min(1000.0, rangeTo(this.speed + this.impactSpeed, var3, 3.0));
   }

   public double peakDensity(double var1, double var3) {
      double var5 = 1.0 / (BELT_SIGMA * Math.sqrt(Math.PI * 2)) / (Math.PI * 2);
      return this.count * this.shareAbove(this.lightest(var1, var3)) * var5 / (var1 * var1);
   }

   double lightest(double var1, double var3) {
      double var5 = 1.0E-9;
      double var7 = 10000.0 * this.mu;
      if (energy(var7, speedAt(this.speed, var7, var1)) < var3) {
         return var7;
      } else {
         for (int var9 = 0; var9 < 80; var9++) {
            double var10 = Math.sqrt(var5 * var7);
            if (energy(var10, speedAt(this.speed, var10, var1)) >= var3) {
               var7 = var10;
            } else {
               var5 = var10;
            }
         }

         return var7;
      }
   }

   public double hazardDistance() {
      double var1 = 1.0;
      double var3 = 1000.0;
      if (this.peakDensity(var3, 79.0) >= 0.017953321364452424) {
         return var3;
      } else {
         for (int var5 = 0; var5 < 60; var5++) {
            double var6 = (var1 + var3) / 2.0;
            if (this.peakDensity(var6, 79.0) >= 0.017953321364452424) {
               var1 = var6;
            } else {
               var3 = var6;
            }
         }

         return var1;
      }
   }

   public FragmentModel.Fragment fragment(long var1, int var3, Vec3 var4) {
      SplittableRandom var5 = new SplittableRandom(var1 ^ -7046029254386353131L * (var3 + 1));
      double var6 = 1.0 - var5.nextDouble();
      double var8 = -StrictMath.log(var6);
      double var10 = this.mu * var8 * var8;
      double var12 = (Math.PI / 2) + this.taylor + BELT_SIGMA * gaussian(var5);
      double var14 = var5.nextDouble() * 2.0 * Math.PI;
      Vec3 var16 = var4.lengthSqr() < 1.0E-12 ? new Vec3(0.0, -1.0, 0.0) : var4.normalize();
      Vec3 var17 = Math.abs(var16.y) < 0.9 ? var16.cross(new Vec3(0.0, 1.0, 0.0)).normalize() : var16.cross(new Vec3(1.0, 0.0, 0.0)).normalize();
      Vec3 var18 = var16.cross(var17);
      Vec3 var19 = var17.scale(StrictMath.cos(var14)).add(var18.scale(StrictMath.sin(var14)));
      Vec3 var20 = var16.scale(this.speed * StrictMath.cos(var12) + this.impactSpeed).add(var19.scale(this.speed * StrictMath.sin(var12)));
      double var21 = var20.length();
      return new FragmentModel.Fragment(var20.scale(1.0 / var21), var10, var21);
   }

   private static double gaussian(SplittableRandom var0) {
      double var1 = 1.0 - var0.nextDouble();
      double var3 = var0.nextDouble();
      return Math.sqrt(-2.0 * StrictMath.log(var1)) * StrictMath.cos((Math.PI * 2) * var3);
   }

   public record Fragment(Vec3 dir, double mass, double speed) {
      public double range() {
         return Math.min(1000.0, FragmentModel.rangeTo(this.speed, this.mass, 3.0));
      }

      public double speedAt(double var1) {
         return FragmentModel.speedAt(this.speed, this.mass, var1);
      }

      public double energyAt(double var1) {
         return FragmentModel.energy(this.mass, this.speedAt(var1));
      }
   }
}
