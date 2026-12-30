package com.flpv.inbound.util;

import com.flpv.inbound.sound.Propagation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public record Air(Wind wind, double stability, double humidity) {
   public static final double SURFACE_CLEAR = 0.7;
   public static final int SEA = 63;
   static final double U10 = 10.0;
   public static final Air CALM = new Air(new Wind(0.0, 0.0), 3.0, 0.5);

   public static Air of(long var0, double var2, double var4, double var6) {
      Wind var8 = Wind.at(var0);
      double var9 = Math.max(var4, var6);
      double var11 = 3.0;

      for (int var13 = 0; var13 < 2; var13++) {
         var11 = Stability.of(var8.at(10.0, Stability.alpha(var11)), var2, var9);
      }

      return new Air(var8, var11, 0.5 + 0.5 * Math.min(1.0, var9));
   }

   public static Air of(Level var0) {
      return of(var0.getGameTime(), sun(var0), var0.getRainLevel(1.0F), var0.getThunderLevel(1.0F));
   }

   public static Propagation.Weather weather(Level var0) {
      Air var1 = of(var0);
      return new Propagation.Weather(
         Propagation.day(sun(var0)),
         var0.getRainLevel(1.0F),
         var0.getThunderLevel(1.0F),
         var0.dimensionType().hasSkyLight() ? Propagation.refraction(var1.stability()) : 0.0,
         var1.surfaceHumidity()
      );
   }

   public static double sun(Level var0) {
      DimensionType var1 = var0.dimensionType();
      return var1.hasSkyLight() && !var1.hasFixedTime() ? Mth.cos(var0.getTimeOfDay(1.0F) * (float) (Math.PI * 2)) : -1.0;
   }

   public double surfaceHumidity() {
      double var1 = Math.max(0.0, Math.min(1.0, 2.0 * this.humidity - 1.0));
      return 0.7 + 0.30000000000000004 * var1;
   }

   public double speed(double var1) {
      return this.wind.at(var1 - 63.0, Stability.alpha(this.stability));
   }

   public double windX(double var1) {
      return this.speed(var1) * this.wind.x();
   }

   public double windZ(double var1) {
      return this.speed(var1) * this.wind.z();
   }

   public double brunt() {
      return Stability.brunt(this.stability);
   }
}
