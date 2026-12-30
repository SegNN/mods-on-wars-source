package com.flpv.inbound.sound;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.strike.ThrustCurve;
import org.jetbrains.annotations.Nullable;

public record Noise(@Nullable Noise.Engine engine, @Nullable Noise.Rocket motor, @Nullable Noise.Body body, double drill, double catapult, double separation) {
   public static final double SOUND = 343.0;
   static final double PW = 1.0E-12;
   public static final double SILENT = Double.NEGATIVE_INFINITY;

   public static double fromMeasured(double var0, Spectrum var2, Propagation.Path var3) {
      return var0 - Propagation.level(0.0, var2, var3, (double[])null) + var2.aWeighting();
   }

   public double power(Noise.Part var1, FlightPhase var2, double var3, double var5, boolean var7) {
      return switch (var1) {
         case ENGINE -> this.engine != null && !var7 ? this.engine.power(var2, var3, var5) : Double.NEGATIVE_INFINITY;
         case MOTOR -> this.motor != null && !var7 ? this.motor.power(var2, var3) : Double.NEGATIVE_INFINITY;
         case BODY -> this.body != null && !var7 ? this.body.power(var5) : Double.NEGATIVE_INFINITY;
         case DRILL -> var7 && !Double.isNaN(this.drill) ? this.drill - Spectra.BOMB_DRILL.aWeighting() : Double.NEGATIVE_INFINITY;
      };
   }

   public Spectrum spectrum(Noise.Part var1) {
      return switch (var1) {
         case ENGINE -> this.engine == null ? Spectra.DRONE_ENGINE : this.engine.spectrum();
         case MOTOR -> this.motor == null ? Spectra.BOOSTER_ENGINE : this.motor.spectrum();
         case BODY -> this.body == null ? Spectra.BOMB_FALL : this.body.spectrum();
         case DRILL -> Spectra.BOMB_DRILL;
      };
   }

   public double hear(FlightPhase var1, double var2, double var4, boolean var6, Propagation.Path var7, double[] var8) {
      double[] var9 = new double[Propagation.BANDS];
      double[] var10 = new double[Propagation.BANDS];
      boolean var11 = false;

      for (Noise.Part var15 : Noise.Part.values()) {
         double var16 = this.power(var15, var1, var2, var4, var6);
         if (var16 != Double.NEGATIVE_INFINITY) {
            var11 = true;
            Propagation.level(var16, this.spectrum(var15), var7, var10);

            for (int var18 = 0; var18 < var9.length; var18++) {
               var9[var18] += Math.pow(10.0, var10[var18] / 10.0);
            }
         }
      }

      double var19 = 0.0;

      for (int var20 = 0; var20 < var9.length; var20++) {
         var8[var20] = var9[var20] > 0.0 ? 10.0 * Math.log10(var9[var20]) : Double.NEGATIVE_INFINITY;
         var19 += var9[var20];
      }

      return var11 ? 10.0 * Math.log10(var19) : Double.NEGATIVE_INFINITY;
   }

   public double margin(FlightPhase var1, double var2, double var4, boolean var6, Propagation.Path var7) {
      double var8 = 0.0;

      for (Noise.Part var13 : Noise.Part.values()) {
         double var14 = this.power(var13, var1, var2, var4, var6);
         if (var14 != Double.NEGATIVE_INFINITY) {
            var8 += Math.pow(10.0, var14 / 10.0);
         }
      }

      if (var8 <= 0.0) {
         return Double.NEGATIVE_INFINITY;
      } else {
         double var16 = 10.0 * Math.log10(var8) - Propagation.divergence(var7.d()) + 7.2 - Propagation.quietest(var7.weather());
         if (var16 <= 0.0) {
            return var16;
         } else {
            double[] var17 = new double[Propagation.BANDS];
            return this.hear(var1, var2, var4, var6, var7, var17) == Double.NEGATIVE_INFINITY
               ? Double.NEGATIVE_INFINITY
               : Propagation.margin(var17, var7.weather());
         }
      }
   }

   public record Body(double diameter, double length, double reference, Spectrum spectrum) {
      static final double CURLE = 8.224670334241134E-5;

      public double area() {
         return Math.PI * this.diameter * this.diameter / 4.0;
      }

      public double power(double var1) {
         double var3 = var1 * 20.0;
         if (var3 <= 0.0) {
            return Double.NEGATIVE_INFINITY;
         } else {
            double var5 = 9.902503082426325E-5 * Math.pow(var3, 6.0) * this.area() / 4.0353607E7;
            return 10.0 * Math.log10(var5 / 1.0E-12);
         }
      }

      public double pitch(double var1) {
         return var1 * 20.0 / this.reference;
      }
   }

   public sealed interface Engine permits Noise.Propeller, Noise.Jet {
      double power(FlightPhase var1, double var2, double var4);

      double revs(FlightPhase var1, double var2, double var4);

      Spectrum spectrum();
   }

   public record Jet(double thrust, double jet, int count, double idle, double spool, Spectrum spectrum) implements Noise.Engine {
      static final double LIGHTHILL = 1.0E-4;

      @Override
      public double revs(FlightPhase var1, double var2, double var4) {
         if (var1.launching()) {
            return 0.0;
         } else {
            return var1 == FlightPhase.CLIMB ? this.idle + (1.0 - this.idle) * Propagation.smoothstep(0.0, this.spool, var2) : 1.0;
         }
      }

      @Override
      public double power(FlightPhase var1, double var2, double var4) {
         double var6 = this.revs(var1, var2, var4);
         double var8 = this.jet * var6 - var4 * 20.0;
         if (!(var6 <= 0.0) && !(var8 <= 0.0)) {
            double var10 = this.thrust / this.jet;
            double var12 = this.count * 1.0E-4 * Math.pow(var8 / 343.0, 5.0) * 0.5 * var10 * var8 * var8;
            return 10.0 * Math.log10(var12 / 1.0E-12);
         } else {
            return Double.NEGATIVE_INFINITY;
         }
      }
   }

   public static enum Part {
      ENGINE,
      MOTOR,
      BODY,
      DRILL;
   }

   public record Propeller(double power, double rpm, int blades, double speed, double idle, double limit, double refA, double refPower, Spectrum spectrum)
      implements Noise.Engine {
      @Override
      public double revs(FlightPhase var1, double var2, double var4) {
         return var1.onLauncher() ? this.idle : Math.max(this.idle, Math.min(this.limit, var4 * 20.0 / this.speed));
      }

      @Override
      public double power(FlightPhase var1, double var2, double var4) {
         double var6 = this.revs(var1, var2, var4);
         return this.refA + 10.0 * Math.log10(this.power * var6 * var6 * var6 / this.refPower) - this.spectrum.aWeighting();
      }
   }

   public record Rocket(double thrust, double exhaust, Spectrum spectrum, @Nullable ThrustCurve curve) {
      static final double EFFICIENCY = 0.005;

      public Rocket(double var1, double var3, Spectrum var5) {
         this(var1, var3, var5, (ThrustCurve)null);
      }

      public double power(FlightPhase var1, double var2) {
         if (!var1.boosterLit()) {
            return Double.NEGATIVE_INFINITY;
         } else {
            double var4 = this.curve != null ? this.curve.share(var1, var2) : (var1 == FlightPhase.IGNITION ? ThrustCurve.ignition(var2) : 1.0);
            return var4 <= 0.0 ? Double.NEGATIVE_INFINITY : 10.0 * Math.log10(0.0025 * this.thrust * var4 * this.exhaust / 1.0E-12);
         }
      }
   }
}
