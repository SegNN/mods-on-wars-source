package com.flpv.inbound.client.fx.plume;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.strike.ThrustCurve;
import java.util.Arrays;

public final class NozzleGlow {
   static final double SIGMA = 5.670374E-8;
   static final double VIEW_OUT = 0.5;
   static final double AIR_H = 25.0;
   static final double CONE_HALF_ANGLE = Math.toRadians(15.0);
   static final double INSERT = 1.0;
   static final double LINER = 0.4;
   static final double SAMPLE = 0.05;
   static final double AFTER = 60.0;
   static final int CELLS_LINER = 80;
   static final int CELLS_INSERT = 40;
   private final Motor motor;
   private final ThrustCurve curve;
   private final double burn;
   private final double exitRadius;
   private final double throatRadius;
   private final double depth;
   private final double[] cone;
   private final double[] throat;
   final NozzleGlow.Wall throatWall;
   final NozzleGlow.Wall coneWall;
   final double tail;
   private static final double FROM_K = 500.0;
   private static final double STEP_K = 5.0;
   private static final int TO = 600;
   private static final double[] LUM = new double[601];
   private static final int[] COLOR = new int[601];

   static double lens(double var0, double var2, double var4) {
      if (var4 >= var0 + var2) {
         return 0.0;
      } else {
         double var6 = Math.min(var0, var2);
         if (var4 <= Math.abs(var2 - var0)) {
            return Math.PI * var6 * var6;
         } else {
            double var8 = Math.acos(Math.max(-1.0, Math.min(1.0, (var4 * var4 + var0 * var0 - var2 * var2) / (2.0 * var4 * var0))));
            double var10 = Math.acos(Math.max(-1.0, Math.min(1.0, (var4 * var4 + var2 * var2 - var0 * var0) / (2.0 * var4 * var2))));
            double var12 = (-var4 + var0 + var2) * (var4 + var0 - var2) * (var4 - var0 + var2) * (var4 + var0 + var2);
            return var0 * var0 * var8 + var2 * var2 * var10 - 0.5 * Math.sqrt(Math.max(0.0, var12));
         }
      }
   }

   public NozzleGlow(Motor var1, ThrustCurve var2, double var3) {
      this.motor = var1;
      this.curve = var2;
      this.burn = var3;
      this.exitRadius = var1.exitRadius();
      this.throatRadius = throatRadius(var1);
      this.depth = Math.max(0.0, this.exitRadius - this.throatRadius) / Math.tan(CONE_HALF_ANGLE);
      double var5 = Math.max(1.0, this.exitRadius * this.exitRadius / (this.throatRadius * this.throatRadius));
      double var7 = (1.0 + var5) / 2.0;
      Flame var9 = FlameModel.at(var1, 0.0);
      double var10 = var9 == null ? 0.0 : var9.emissivity();
      this.throatWall = new NozzleGlow.Wall(NozzleGlow.Material.GRAPHITE, 1.0 * this.throatRadius, bartz(var1, 1.0), recovery(var1, 1.0), var10);
      this.coneWall = new NozzleGlow.Wall(
         NozzleGlow.Material.CARBON_PHENOLIC, 0.4 * this.throatRadius, bartz(var1, var7), recovery(var1, mach(var1.gamma(), var7)), var10
      );
      this.tail = var2.tail() / 20.0;
      this.throat = surface(this.throatWall, var3, this.tail, 60.0, 1.0, 1);
      this.cone = surface(this.coneWall, var3, this.tail, 60.0, 1.0, 1);
   }

   public Motor motor() {
      return this.motor;
   }

   public double burn() {
      return this.burn;
   }

   public double seconds(FlightPhase var1, double var2) {
      double var4 = 0.3;
      if (var1 == FlightPhase.IGNITION) {
         return Math.min(Math.max(var2, 0.0), 6.0) / 20.0;
      } else if (var1 != FlightPhase.BOOST) {
         return 0.0;
      } else {
         double var6 = this.curve.burn() - this.curve.tail();
         double var8 = Math.max(0.0, this.burn - this.curve.tail() / 20.0 - var4);
         double var10 = Math.max(0.0, var2);
         return var10 < var6 ? var4 + var10 / var6 * var8 : var4 + var8 + Math.min(var10 - var6, this.curve.tail()) / 20.0;
      }
   }

   public NozzleGlow.Shine at(double var1) {
      return new NozzleGlow.Shine(this.exitRadius, this.throatRadius, this.depth, sample(this.cone, var1), sample(this.throat, var1));
   }

   public NozzleGlow.Shine spent(double var1) {
      return this.at(this.burn + Math.max(0.0, var1) / 20.0);
   }

   static double table(double[] var0, double[] var1, double var2) {
      if (var2 <= var0[0]) {
         return var1[0];
      } else {
         for (int var4 = 1; var4 < var0.length; var4++) {
            if (var2 <= var0[var4]) {
               return var1[var4 - 1] + (var1[var4] - var1[var4 - 1]) * (var2 - var0[var4 - 1]) / (var0[var4] - var0[var4 - 1]);
            }
         }

         return var1[var1.length - 1];
      }
   }

   private static double sample(double[] var0, double var1) {
      double var3 = Math.max(0.0, var1) / 0.05;
      int var5 = (int)Math.floor(var3);
      if (var5 >= var0.length - 1) {
         return var0[var0.length - 1];
      } else {
         double var6 = var3 - var5;
         return var0[var5] * (1.0 - var6) + var0[var5 + 1] * var6;
      }
   }

   static double throatRadius(Motor var0) {
      double var1 = var0.exhaust() * cStar(var0) / var0.chamberPressure();
      return Math.sqrt(var1 / (var0.nozzles() * Math.PI));
   }

   static double cStar(Motor var0) {
      double var1 = var0.gamma();
      double var3 = Math.sqrt(var1) * Math.pow(2.0 / (var1 + 1.0), (var1 + 1.0) / (2.0 * (var1 - 1.0)));
      return Math.sqrt(8.31446 * var0.temperature() / var0.molarMass()) / var3;
   }

   static double viscosity(Motor var0) {
      return 4.66E-9 * Math.sqrt(var0.molarMass() * 1000.0) * Math.pow(var0.temperature() * 1.8, 0.6) * 0.45359237 / 0.0254;
   }

   static double prandtl(Motor var0) {
      return 4.0 * var0.gamma() / (9.0 * var0.gamma() - 5.0);
   }

   static double bartz(Motor var0, double var1) {
      double var3 = 2.0 * throatRadius(var0);
      return 0.026
         / Math.pow(var3, 0.2)
         * Math.pow(viscosity(var0), 0.2)
         * var0.cp()
         / Math.pow(prandtl(var0), 0.6)
         * Math.pow(var0.chamberPressure() / cStar(var0), 0.8)
         * Math.pow(1.0 / var1, 0.9);
   }

   static double recovery(Motor var0, double var1) {
      double var3 = (var0.gamma() - 1.0) / 2.0 * var1 * var1;
      return var0.temperature() * (1.0 + Math.cbrt(prandtl(var0)) * var3) / (1.0 + var3);
   }

   static double mach(double var0, double var2) {
      double var4 = 1.0;
      double var6 = 30.0;

      for (int var8 = 0; var8 < 80; var8++) {
         double var9 = (var4 + var6) / 2.0;
         if (areaRatio(var0, var9) < var2) {
            var4 = var9;
         } else {
            var6 = var9;
         }
      }

      return (var4 + var6) / 2.0;
   }

   static double areaRatio(double var0, double var2) {
      return Math.pow(2.0 / (var0 + 1.0) * (1.0 + (var0 - 1.0) / 2.0 * var2 * var2), (var0 + 1.0) / (2.0 * (var0 - 1.0))) / var2;
   }

   static double[] surface(NozzleGlow.Wall var0, double var1, double var3, double var5, double var7, int var9) {
      NozzleGlow.Material var10 = var0.material();
      int var11 = var0.cells() * var9 + 1;
      double var12 = var0.thickness() / (var11 - 1);
      double var14 = 288.15;
      double[] var16 = new double[var11];
      double[] var17 = new double[var11];
      Arrays.fill(var16, var14);
      double var18 = Math.min(0.2 * var12 * var12 / var10.maxDiffusivity(), Math.min(0.0125, var3 / 10.0)) / var7;
      ThrustCurve var20 = new ThrustCurve(6.0, var1 * 20.0 - 6.0, var3 * 20.0);
      int var21 = (int)Math.ceil((var1 + var5) / 0.05) + 1;
      double[] var22 = new double[var21];
      double var23 = 0.0;
      int var25 = 0;
      var22[var25++] = var14;

      while (var25 < var21) {
         double var28 = flux(var0, var16[0], share(var20, var1, var23), var14);

         for (int var30 = 0; var30 < var11; var30++) {
            double var31 = var30 == 0 ? var28 : var10.conductivity((var16[var30 - 1] + var16[var30]) / 2.0) * (var16[var30 - 1] - var16[var30]) / var12;
            double var33 = var30 == var11 - 1 ? 0.0 : var10.conductivity((var16[var30] + var16[var30 + 1]) / 2.0) * (var16[var30] - var16[var30 + 1]) / var12;
            double var35 = var30 != 0 && var30 != var11 - 1 ? var12 : var12 / 2.0;
            var17[var30] = var16[var30] + var18 * (var31 - var33) / (var10.density * var10.heat(var16[var30]) * var35);
         }

         double var26 = var23 + var18;

         while (var25 < var21 && var25 * 0.05 <= var26) {
            double var38 = (var25 * 0.05 - var23) / var18;
            var22[var25++] = var16[0] + (var17[0] - var16[0]) * var38;
         }

         double[] var32 = var16;
         var16 = var17;
         var17 = var32;
         var23 = var26;
      }

      return var22;
   }

   static double share(ThrustCurve var0, double var1, double var3) {
      if (var3 >= var1) {
         return 0.0;
      } else {
         return var3 < 0.3 ? ThrustCurve.ignition(var3 * 20.0) : var0.share(FlightPhase.BOOST, var3 * 20.0 - 6.0);
      }
   }

   static double flux(NozzleGlow.Wall var0, double var1, double var3, double var5) {
      NozzleGlow.Material var7 = var0.material();
      double var8 = var3 > 0.0 ? var0.gas() * Math.pow(var3, 0.8) : 0.0;
      double var10 = var7.emissivity * 5.670374E-8 * 0.5 * Math.pow(1.0 - var0.gasEmissivity(), var3);
      double var12 = 25.0 * (1.0 - var3);
      return var8 * (var0.recovery() - var1) - var10 * (Math.pow(var1, 4.0) - Math.pow(var5, 4.0)) - var12 * (var1 - var5);
   }

   public static double luminance(double var0) {
      if (var0 <= 500.0) {
         return 0.0;
      } else {
         double var2 = Math.min((var0 - 500.0) / 5.0, 600.0);
         int var4 = Math.min((int)var2, 599);
         double var5 = var2 - var4;
         return Math.exp(Math.log(LUM[var4] + 1.0E-300) * (1.0 - var5) + Math.log(LUM[var4 + 1] + 1.0E-300) * var5);
      }
   }

   public static int color(double var0) {
      int var2 = (int)Math.round(Math.max(0.0, Math.min(600.0, (var0 - 500.0) / 5.0)));
      return COLOR[var2];
   }

   static {
      double[] var0 = new double[4];

      for (int var1 = 0; var1 <= 600; var1++) {
         BlackBody.light(500.0 + var1 * 5.0, var0);
         LUM[var1] = var0[3];
         COLOR[var1] = FlameModel.pack(var0);
      }
   }

   public static enum Material {
      GRAPHITE(
         1760.0,
         0.85,
         new double[]{250.0, 298.15, 300.0, 400.0, 500.0, 600.0, 700.0, 800.0, 900.0, 1000.0, 1500.0, 2000.0, 2500.0, 3000.0, 3500.0},
         massHeat(6.816, 8.517, 8.581, 11.817, 14.623, 16.844, 18.537, 19.827, 20.824, 21.61, 23.904, 25.094, 25.926, 26.611, 27.225),
         new double[]{300.0, 1000.0, 1500.0, 2000.0, 2500.0, 3000.0},
         new double[]{125.0, 60.0, 45.0, 38.0, 33.0, 30.0}
      ),
      CARBON_PHENOLIC(1300.0, 0.85, new double[]{298.0, 3000.0}, new double[]{1500.0, 1500.0}, new double[]{298.0, 3000.0}, new double[]{1.0, 1.0});

      final double density;
      final double emissivity;
      private final double[] heatT;
      private final double[] heat;
      private final double[] conductT;
      private final double[] conduct;

      private Material(double var3, double var5, double[] var7, double[] var8, double[] var9, double[] var10) {
         this.density = var3;
         this.emissivity = var5;
         this.heatT = var7;
         this.heat = var8;
         this.conductT = var9;
         this.conduct = var10;
      }

      double heat(double var1) {
         return NozzleGlow.table(this.heatT, this.heat, var1);
      }

      private static double[] massHeat(double... var0) {
         for (int var1 = 0; var1 < var0.length; var1++) {
            var0[var1] /= 0.012011;
         }

         return var0;
      }

      double conductivity(double var1) {
         return NozzleGlow.table(this.conductT, this.conduct, var1);
      }

      double maxDiffusivity() {
         double var1 = 0.0;

         for (double var3 = 250.0; var3 <= 3500.0; var3 += 25.0) {
            var1 = Math.max(var1, this.conductivity(var3) / (this.density * this.heat(var3)));
         }

         return var1;
      }
   }

   public record Shine(double exitRadius, double throatRadius, double depth, double coneKelvin, double throatKelvin) {
      public double coneLuminance() {
         return NozzleGlow.Material.CARBON_PHENOLIC.emissivity * NozzleGlow.luminance(this.coneKelvin);
      }

      public double throatLuminance() {
         return NozzleGlow.Material.GRAPHITE.emissivity * NozzleGlow.luminance(this.throatKelvin);
      }

      public double throatSeen(double var1) {
         if (var1 <= 0.0) {
            return 0.0;
         } else {
            double var3 = Math.sqrt(Math.max(0.0, 1.0 - var1 * var1)) / var1;
            return NozzleGlow.lens(this.throatRadius, this.exitRadius, this.depth * var3) / (Math.PI * this.throatRadius * this.throatRadius);
         }
      }
   }

   record Wall(NozzleGlow.Material material, double thickness, double gas, double recovery, double gasEmissivity) {
      int cells() {
         return this.material == NozzleGlow.Material.GRAPHITE ? 40 : 80;
      }
   }
}
