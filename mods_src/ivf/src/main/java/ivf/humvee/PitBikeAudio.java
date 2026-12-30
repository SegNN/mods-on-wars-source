package ivf.humvee;

import java.util.List;

public final class PitBikeAudio {
   public static final double IDLE_RPM = 1700.0;
   public static final double LIMITER_RPM = 10500.0;
   public static final double BRIGHTNESS = 1.12;
   public static final List<PitBikeAudio.Layer> LAYERS = List.of(
      new PitBikeAudio.Layer("pitbike.engine_low", 0.0, 0.0, 2600.0, 5200.0, 0.9, 0.3, 3.0),
      new PitBikeAudio.Layer("pitbike.engine_mid", 2600.0, 5200.0, 7000.0, 9500.0, 1.0, 0.0, 1.5),
      new PitBikeAudio.Layer("pitbike.engine_high", 7000.0, 9500.0, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 1.0, 0.0, 1.1)
   );

   private PitBikeAudio() {
   }

   public static double loudness(double rpm) {
      double t = Math.max(0.0, Math.min(1.0, (rpm - 1700.0) / 8800.0));
      return 0.55 + 0.45 * t;
   }

   public record Layer(String sound, double inFrom, double inTo, double outFrom, double outTo, double level, double base, double slope) implements EngineLayer {
      @Override
      public double loudness(double rpm) {
         return PitBikeAudio.loudness(rpm);
      }

      @Override
      public double gain(double rpm) {
         return this.level * Math.sin((Math.PI / 2) * ramp(rpm, this.inFrom, this.inTo)) * Math.cos((Math.PI / 2) * ramp(rpm, this.outFrom, this.outTo));
      }

      @Override
      public float pitch(double rpm) {
         return (float)Math.max(0.5, Math.min(2.0, (this.base + this.slope * rpm / 10500.0) * 1.12));
      }

      private static double ramp(double rpm, double from, double to) {
         if (!(to > from)) {
            return rpm >= from ? 1.0 : 0.0;
         } else {
            double x = Math.max(0.0, Math.min(1.0, (rpm - from) / (to - from)));
            return x * x * (3.0 - 2.0 * x);
         }
      }
   }
}
