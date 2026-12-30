package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.flight.FlightTrack;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectrum;
import com.flpv.inbound.strike.Hearing;
import net.minecraft.world.phys.Vec3;

record Emission(
   double time,
   double x,
   double y,
   double z,
   double distance,
   double nx,
   double ny,
   double nz,
   Vec3 velocity,
   double radial,
   double doppler,
   int phase,
   double phaseAge,
   double height,
   Propagation.Weather weather,
   boolean onboard,
   Emission.Heard[] parts
) {
   static final double AHEAD_DEG = 45.0;
   static final double BEHIND_DEG = 100.0;
   private static final double AHEAD_COS = Math.cos(Math.toRadians(45.0));
   private static final double BEHIND_COS = Math.cos(Math.toRadians(100.0));

   static Emission at(FlightTrack var0, double var1, Vec3 var3, boolean var4, Propagation.Weather var5) {
      double[] var6 = new double[3];
      var0.at(var1, var6);
      double var7 = var3.x - var6[0];
      double var9 = var3.y - var6[1];
      double var11 = var3.z - var6[2];
      double var13 = Math.max(0.5, Math.sqrt(var7 * var7 + var9 * var9 + var11 * var11));
      double var15 = var7 / var13;
      double var17 = var9 / var13;
      double var19 = var11 / var13;
      Vec3 var21 = var0.velocity(var1);
      return new Emission(
         var1,
         var6[0],
         var6[1],
         var6[2],
         var13,
         var15,
         var17,
         var19,
         var21,
         var21.x * var15 + var21.y * var17 + var21.z * var19,
         Acoustics.doppler(var21.x, var21.y, var21.z, var15, var17, var19),
         var0.phase(var1),
         var0.phaseAge(var1),
         Hearing.height(new Vec3(var6[0], var6[1], var6[2]), var3),
         var5,
         var4,
         new Emission.Heard[Noise.Part.values().length]
      );
   }

   Propagation.Path path(double var1) {
      return Propagation.Path.over(var1, this.height, this.weather);
   }

   Emission.Heard heard(Noise var1, Noise.Part var2, boolean var3) {
      Emission.Heard var4 = this.parts[var2.ordinal()];
      if (var4 != null) {
         return var4;
      } else {
         double var5 = var1.power(var2, FlightPhase.byId(this.phase), this.phaseAge, this.velocity.length(), var3);
         if (var5 == Double.NEGATIVE_INFINITY) {
            var4 = Emission.Heard.SILENT;
         } else {
            Spectrum var7 = var1.spectrum(var2);
            double[] var8 = new double[Propagation.BANDS];
            double var9 = Propagation.level(var5, var7, this.path(this.distance), var8);
            var4 = new Emission.Heard(var5, var9, Propagation.margin(var8, this.weather), highs(var5, var7, this.path(this.distance)));
         }

         this.parts[var2.ordinal()] = var4;
         return var4;
      }
   }

   double heardAt(Noise var1, Noise.Part var2, boolean var3, double var4) {
      double var6 = var1.power(var2, FlightPhase.byId(this.phase), this.phaseAge, this.velocity.length(), var3);
      return var6 == Double.NEGATIVE_INFINITY ? 1.0 : highs(var6, var1.spectrum(var2), Propagation.Path.over(var4, this.height, this.weather.recorded()));
   }

   static double highs(double var0, Spectrum var2, Propagation.Path var3) {
      double[] var4 = new double[Propagation.BANDS];
      double var5 = Propagation.level(var0, var2, var3, var4);
      int var7 = Propagation.BANDS - 2;
      double var8 = var0 + var2.aWeighting();
      double var10 = var0 + var2.z(var7) + Propagation.aWeight(var7) - var4[var7];
      return Math.min(1.0, Math.pow(10.0, -(var10 - (var8 - var5)) / 20.0));
   }

   double ahead() {
      double var1 = this.velocity.length();
      return var1 < 1.0E-6 ? 0.0 : Acoustics.smoothstep(BEHIND_COS, AHEAD_COS, this.radial / var1);
   }

   Vec3 position() {
      return new Vec3(this.x, this.y, this.z);
   }

   boolean approaching() {
      return this.radial > 0.0;
   }

   record Heard(double power, double level, double margin, double highs) {
      static final Emission.Heard SILENT = new Emission.Heard(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, 1.0);
   }
}
