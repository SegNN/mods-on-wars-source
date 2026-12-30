package ivf.humvee;

import java.util.List;

public interface EngineLayer {
   String sound();

   double gain(double var1);

   float pitch(double var1);

   double loudness(double var1);

   static double ramp(double rpm, double from, double to) {
      if (!(to > from)) {
         return rpm >= from ? 1.0 : 0.0;
      } else {
         double x = Math.max(0.0, Math.min(1.0, (rpm - from) / (to - from)));
         return x * x * (3.0 - 2.0 * x);
      }
   }

   static List<? extends EngineLayer> of(VehicleAcoustics.Kind kind) {
      return switch (kind) {
         case BIKE_ENGINE -> PitBikeAudio.LAYERS;
         case BRADLEY_ENGINE -> TrackedAudio.BRADLEY;
         default -> null;
      };
   }
}
