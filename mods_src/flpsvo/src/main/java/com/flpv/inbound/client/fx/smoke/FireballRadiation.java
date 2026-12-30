package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.nuclear.model.FuelFireball;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.util.Mth;

record FireballRadiation(double heJoules, double heTimeScale, double fuel, double cooling) {
   static final double VISIBLE_SHARE = 0.0024;
   static final double PULSE_END = 0.2;
   static final double PULSE_PEAK = 0.06666666666666662;
   static final double TNT_J_PER_KG = 4184000.0;
   static final double SIGMA = 5.670374419E-8;
   static final double C2 = 0.014387768775039339;
   private static final int STEPS = 128;

   static FireballRadiation of(CloudModel var0) {
      double var1 = integrate(0.0, var0.fuelBallSeconds, var1x -> area(var0.fuelBallRadius(var1x)) * totalExitance(CloudModel.FUEL_BALL_K));
      boolean var3 = var0.source.fuelKg() > 0.0 && var0.fuelBallSeconds >= var0.heBallSeconds;
      if (var3) {
         var1 += integrate(var0.burnSeconds, var0.fireSeconds, var1x -> area(var0.ballRadius(var1x)) * totalExitance(var0.coolKelvin(var1x)));
      }

      double var4 = var0.source.chargeKg();
      double var6 = Math.min(Math.cbrt(var4), var0.heBallSeconds / 0.2);
      double var8 = emissivity(0.3 * FuelFireball.ballKg(var0.source.fuelKg()) * var0.source.fuel().heatJPerKg, var1);
      return new FireballRadiation(10041.599999999999 * var4, var6, var8, var3 ? var8 : 0.0);
   }

   static double pulse(double var0) {
      return !(var0 < 0.0) && !(var0 >= 0.2) ? 10.0 * Math.min(var0 / 0.06666666666666662, (0.2 - var0) / 0.1333333333333334) : 0.0;
   }

   double he(double var1, double var3, double var5) {
      if (!(this.heTimeScale <= 0.0) && !(var3 <= 0.0)) {
         double var7 = pulse(var1 / this.heTimeScale);
         return var7 <= 0.0 ? 0.0 : this.heJoules * var7 / (this.heTimeScale * area(var3) * visibleExitance(var5));
      } else {
         return 0.0;
      }
   }

   private static double emissivity(double var0, double var2) {
      return var2 > 0.0 ? Mth.clamp(var0 / var2, 0.0, 1.0) : 0.0;
   }

   private static double area(double var0) {
      return (Math.PI * 4) * var0 * var0;
   }

   private static double integrate(double var0, double var2, DoubleUnaryOperator var4) {
      double var5 = (var2 - var0) / 128.0;
      double var7 = 0.0;
      if (var5 <= 0.0) {
         return 0.0;
      } else {
         for (int var9 = 0; var9 < 128; var9++) {
            var7 += var4.applyAsDouble(var0 + (var9 + 0.5) * var5) * var5;
         }

         return var7;
      }
   }

   static double totalExitance(double var0) {
      return 5.670374419E-8 * Math.pow(Math.max(0.0, var0), 4.0);
   }

   static double visibleExitance(double var0) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var2 = 0.014387768775039339 / (7.0E-7 * var0);
         double var4 = 0.014387768775039339 / (4.0E-7 * var0);
         double var6 = 0.0;

         for (int var8 = 1; var8 <= 6; var8++) {
            var6 += tail(var2, var8) - tail(var4, var8);
         }

         return totalExitance(var0) * (15.0 / Math.pow(Math.PI, 4.0)) * var6;
      }
   }

   private static double tail(double var0, int var2) {
      double var3 = 1.0 / var2;
      return Math.exp(-var2 * var0) * var3 * (var0 * var0 * var0 + var3 * (3.0 * var0 * var0 + var3 * (6.0 * var0 + 6.0 * var3)));
   }
}
