package ivf.humvee;

import java.util.List;

public final class TrackedAudio {
   public static final double BRADLEY_IDLE = 700.0;
   public static final double BRADLEY_MAX = 2600.0;
   public static final List<TrackedAudio.Layer> BRADLEY = List.of(
      new TrackedAudio.Layer("bradley.idle", 0.0, 0.0, 900.0, 1400.0, 1.0, 0.85, 0.557, 700.0, 2600.0),
      new TrackedAudio.Layer("bradley.low", 900.0, 1400.0, 1900.0, 2300.0, 1.0, 0.7, 0.4875, 700.0, 2600.0),
      new TrackedAudio.Layer("bradley.high", 1900.0, 2300.0, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 1.0, 0.65, 0.35, 700.0, 2600.0)
   );

   private TrackedAudio() {
   }

   public record Layer(String sound, double inFrom, double inTo, double outFrom, double outTo, double level, double base, double slope, double idle, double max)
      implements EngineLayer {
      @Override
      public double gain(double rpm) {
         return this.level
            * Math.sin((Math.PI / 2) * EngineLayer.ramp(rpm, this.inFrom, this.inTo))
            * Math.cos((Math.PI / 2) * EngineLayer.ramp(rpm, this.outFrom, this.outTo));
      }

      @Override
      public float pitch(double rpm) {
         return (float)Math.max(0.5, Math.min(2.0, this.base + this.slope * rpm / this.max));
      }

      @Override
      public double loudness(double rpm) {
         return 0.8 + 0.2 * Math.max(0.0, Math.min(1.0, (rpm - this.idle) / (this.max - this.idle)));
      }
   }
}
