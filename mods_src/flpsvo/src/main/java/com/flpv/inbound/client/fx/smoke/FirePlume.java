package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.client.fx.plume.FlameModel;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.util.Stability;

public final class FirePlume {
   public static final double BLOCK_WATTS = 175000.0;
   public static final double CONVECTIVE = 0.7;
   public static final double SOOT_PER_JOULE = 1.2096774193548386E-9;
   public static final double FLAME_K = Math.pow(1.322664078242458E12, 0.25);
   public static final double LUMINOUS_K = Math.pow(2.4689729460525884E12, 0.25);
   public static final double FLUCTUATION_K = 200.0;
   private static final double[] FLAME_LIGHT = visibleFlame();
   public static final double FLAME_LUMINANCE = FLAME_LIGHT[3];
   public static final int FLAME_COLOR = pack(FLAME_LIGHT);
   public static final double CALM = 1.0;
   static final double SEEN = 0.02;
   public final double watts;
   public final double flux;
   public final double wind;
   public final double stability;
   public final double s;
   public final double size;
   public final double sootPerJoule;
   public final double finalRise;
   public final double finalX;

   public static void flameLight(double[] var0) {
      System.arraycopy(FLAME_LIGHT, 0, var0, 0, 4);
   }

   private static double[] visibleFlame() {
      double[] var0 = new double[4];
      double[] var1 = new double[4];
      double var2 = 0.0;

      for (int var4 = -40; var4 <= 40; var4++) {
         double var5 = var4 / 10.0;
         double var7 = Math.exp(-var5 * var5 / 2.0);
         double var9 = LUMINOUS_K + 200.0 * var5;
         BlackBody.light(var9, var1);

         for (int var11 = 0; var11 < 4; var11++) {
            var0[var11] += var7 * var1[var11];
         }

         var2 += var7;
      }

      for (int var12 = 0; var12 < 4; var12++) {
         var0[var12] /= var2;
      }

      return var0;
   }

   private static int pack(double[] var0) {
      double var1 = Math.max(var0[0], Math.max(var0[1], var0[2]));
      int var3 = 0;

      for (int var4 = 0; var4 < 3; var4++) {
         var3 = var3 << 8 | (int)Math.round(255.0 * FlameModel.srgb(var0[var4] / var1));
      }

      return var3;
   }

   public FirePlume(double var1, double var3, double var5) {
      this(var1 * 175000.0, Math.sqrt(var1 / Math.PI), 1.2096774193548386E-9, var3, var5);
   }

   public FirePlume(double var1, double var3, double var5, double var7, double var9) {
      this.watts = var1;
      this.sootPerJoule = var5;
      this.flux = 6.864654999999999 * var1 / 1114475.811615759;
      this.wind = Math.max(1.0, var7);
      this.stability = var9;
      double var11 = Stability.brunt(var9);
      this.s = var11 * var11;
      this.size = 0.5 * var3;
      this.finalRise = finalRise(this.flux, this.wind, var9, this.s);
      this.finalX = Math.pow(this.finalRise * this.wind / (1.6 * Math.cbrt(this.flux)), 1.5);
   }

   static double finalRise(double var0, double var2, double var4, double var6) {
      double var8 = var0 < 55.0 ? 21.425 * Math.pow(var0, 0.75) / var2 : 38.71 * Math.pow(var0, 0.6) / var2;
      double var10 = Math.min(2.6 * Math.cbrt(var0 / (var2 * var6)), 5.0 * Math.pow(var0, 0.25) * Math.pow(var6, -0.375));
      double var12 = Math.max(0.0, Math.min(1.0, var4 - 3.0));
      return var8 + (var10 - var8) * var12;
   }

   public double rise(double var1) {
      return var1 >= this.finalX ? this.finalRise : 1.6 * Math.cbrt(this.flux) * Math.pow(Math.max(0.0, var1), 0.6666666666666666) / this.wind;
   }

   public double riseSpeed(double var1) {
      return !(var1 >= this.finalX) && !(var1 <= 0.0) ? 1.0666666666666667 * Math.cbrt(this.flux) * Math.pow(var1, -0.3333333333333333) : 0.0;
   }

   public double sigmaY(double var1) {
      double var3 = this.rise(var1) / 3.5;
      double var5 = Stability.sigmaY(this.stability, var1);
      return Math.sqrt(var5 * var5 + var3 * var3 + this.size * this.size);
   }

   public double sigmaZ(double var1) {
      double var3 = this.rise(var1) / 3.5;
      double var5 = Stability.sigmaZ(this.stability, var1);
      return Math.sqrt(var5 * var5 + var3 * var3 + this.size * this.size);
   }

   public double sootPerMetre() {
      return this.watts * this.sootPerJoule / this.wind;
   }

   public double tau(double var1) {
      return 10000.0 * this.sootPerMetre() / (Math.sqrt(Math.PI * 2) * Math.sqrt(this.sigmaY(var1) * this.sigmaZ(var1)));
   }

   public double visible(double var1) {
      if (this.tau(var1) >= 0.02) {
         return var1;
      } else {
         double var3 = 0.0;
         double var5 = var1;

         for (int var7 = 0; var7 < 40; var7++) {
            double var8 = 0.5 * (var3 + var5);
            if (this.tau(var8) >= 0.02) {
               var3 = var8;
            } else {
               var5 = var8;
            }
         }

         return var3;
      }
   }

   public double excess(double var1) {
      double var3 = 9.1 * Math.cbrt(1.938624278824047E-5);
      double var5 = var3 * Math.pow(0.7 * this.watts, 0.6666666666666666) * Math.pow(Math.max(var1, 0.1), -1.6666666666666667);
      return Math.min(var5, FLAME_K - 288.15);
   }

   public double axisSpeed(double var1) {
      double var3 = 3.4 * Math.cbrt(2.7643937423514294E-5);
      return var3 * Math.cbrt(0.7 * this.watts) * Math.pow(Math.max(var1, 0.1), -0.3333333333333333);
   }

   public double flameHeight() {
      return Math.max(0.5, 0.235 * Math.pow(this.watts / 1000.0, 0.4) - 4.08 * this.size);
   }
}
