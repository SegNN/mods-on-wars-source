package ivf.humvee;

import ivf.humvee.acoustics.Directivity;
import ivf.physics.math.Vec3;
import java.util.List;

public final class F16Audio {
   public static final double IDLE = 0.68;
   public static final double IDLE_RANGE = 200.0;
   public static final double MILITARY_RANGE = 550.0;
   public static final double EXTERIOR_RANGE = 900.0;
   private static final double WHINE_INSIDE = 0.12;
   private static final double ROAR_INSIDE = 0.18;
   private static final double GROWL_INSIDE = 0.25;
   public static final List<F16Audio.Layer> ENGINE_LAYERS = List.of(
      F16Audio.Layer.WHINE, F16Audio.Layer.ROAR, F16Audio.Layer.RUMBLE, F16Audio.Layer.CABIN, F16Audio.Layer.GROWL
   );

   private F16Audio() {
   }

   public static float aux(double afterburner) {
      return (float)(1.0 + Math.max(0.0, Math.min(1.0, afterburner)));
   }

   public static double afterburner(double aux) {
      return Math.max(0.0, Math.min(1.0, aux - 1.0));
   }

   public static double power(double rpm) {
      return Math.max(0.0, Math.min(1.0, (rpm - 0.68) / 0.31999999999999995));
   }

   public static double range(double rpm, double afterburner) {
      double ab = Math.max(0.0, Math.min(1.0, afterburner));
      return 200.0 + 350.0 * power(rpm) + 350.0 * ab;
   }

   private static double smooth(double x, double from, double to) {
      double t = Math.max(0.0, Math.min(1.0, (x - from) / (to - from)));
      return t * t * (3.0 - 2.0 * t);
   }

   private static double shrink(double cabin, double inside) {
      return 1.0 - cabin * (1.0 - inside);
   }

   public static enum Layer implements AircraftVoiceLayer {
      WHINE("f16.whine"),
      ROAR("f16.roar"),
      RUMBLE("f16.rumble"),
      CABIN("f16.cabin"),
      GROWL("f16.growl");

      private final String sound;

      private Layer(String sound) {
         this.sound = sound;
      }

      @Override
      public String sound() {
         return this.sound;
      }

      @Override
      public boolean packed() {
         return false;
      }

      @Override
      public boolean cockpit() {
         return this == CABIN;
      }

      @Override
      public Directivity.Pattern pattern() {
         return switch (this) {
            case WHINE -> Directivity.Pattern.INTAKE;
            case ROAR, GROWL -> Directivity.Pattern.EXHAUST;
            case RUMBLE -> Directivity.Pattern.EXHAUST_LOW;
            default -> Directivity.Pattern.OMNI;
         };
      }

      @Override
      public double gain(double rpm, double distance, double cabin) {
         return this.gain(rpm, distance, cabin, Vec3.ZERO, F16Audio.aux(0.0));
      }

      @Override
      public double gain(double rpm, double distance, double cabin, Vec3 velocity, double aux) {
         cabin = Math.max(0.0, Math.min(1.0, cabin));
         double p = F16Audio.power(rpm);
         double ab = F16Audio.afterburner(aux);
         double far = distance * 900.0 / F16Audio.range(rpm, ab);

         return switch (this) {
            case WHINE -> 0.4
               * VehicleAcoustics.sourceGain(far, 0.0, 45.0, 220.0, 1.0, 0.55, 0.0)
               * F16Audio.smooth(rpm, 0.05, 0.45)
               * (0.55 + 0.45 * p)
               * F16Audio.shrink(cabin, 0.12);
            case ROAR -> 0.5
               * VehicleAcoustics.sourceGain(far, 0.0, 90.0, 500.0, 1.0, 0.35, 0.0)
               * F16Audio.smooth(rpm, 0.1, 0.6)
               * (0.25 + 0.6 * Math.pow(p, 1.3) + 0.15 * ab)
               * F16Audio.shrink(cabin, 0.18);
            case GROWL -> 0.6
               * VehicleAcoustics.sourceGain(far, 0.0, 120.0, 700.0, 1.0, 0.3, 0.0)
               * F16Audio.smooth(ab, 0.02, 0.3)
               * F16Audio.shrink(cabin, 0.25);
            case RUMBLE -> 0.22
               * VehicleAcoustics.sourceGain(far, 0.0, 140.0, 900.0, 1.0, 0.18, 0.0)
               * F16Audio.smooth(rpm, 0.2, 0.7)
               * (0.5 + 0.3 * p + 0.2 * ab)
               * (1.0 - cabin);
            case CABIN -> 0.8 * cabin * F16Audio.smooth(rpm, 0.05, 0.5) * (0.6 + 0.3 * p + 0.1 * ab);
         };
      }

      @Override
      public float pitch(double rpm) {
         double s = Math.max(0.0, rpm);

         double p = switch (this) {
            case WHINE -> 0.3 + 1.25 * s;
            case ROAR -> 0.55 + 0.5 * s;
            case GROWL -> 0.8 + 0.25 * F16Audio.power(s);
            case RUMBLE -> 0.5 + 0.55 * s;
            case CABIN -> 0.45 + 0.95 * s;
         };
         return (float)Math.max(0.5, Math.min(2.0, p));
      }
   }
}
