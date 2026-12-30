package ivf.humvee;

import ivf.humvee.acoustics.Directivity;
import ivf.physics.math.Vec3;
import java.util.List;

public final class Mi8Audio {
   public static final double ROTOR_RANGE = 1600.0;
   public static final double TAIL_RANGE = 500.0;
   public static final double NG_REF = 0.92;
   public static final double HOVER = 1.0;
   public static final List<Mi8Audio.Layer> ROTOR_LAYERS = List.of(
      Mi8Audio.Layer.CHOP,
      Mi8Audio.Layer.SLOW,
      Mi8Audio.Layer.FAR,
      Mi8Audio.Layer.SLAP,
      Mi8Audio.Layer.WASH,
      Mi8Audio.Layer.GEARBOX,
      Mi8Audio.Layer.ROTOR_CABIN
   );
   public static final List<Mi8Audio.Layer> TAIL_LAYERS = List.of(Mi8Audio.Layer.TAIL);

   private Mi8Audio() {
   }

   public static float pitch(double ng) {
      return (float)Math.max(0.5, Math.min(2.0, ng / 0.92));
   }

   public static double loudness(double ng) {
      return smooth(ng, 0.3, 0.72) * (0.72 + 0.28 * smooth(ng, 0.72, 0.98));
   }

   public static double engineInside(double cabin) {
      return 1.0 - 0.55 * Math.max(0.0, Math.min(1.0, cabin));
   }

   public static float loadCue(double thrustFraction) {
      double f = Double.isFinite(thrustFraction) ? Math.max(0.0, Math.min(3.5, thrustFraction)) : 0.0;
      return (float)(0.25 + f);
   }

   public static double load(double aux) {
      return Double.isFinite(aux) ? Math.max(0.0, Math.min(3.5, aux - 0.25)) : 0.0;
   }

   public static double slap(Vec3 velocity, double load) {
      double h = horizontal(velocity);
      double ahead = 0.8 * smooth(h, 6.0, 20.0) * (1.0 - 0.6 * smooth(h, 45.0, 85.0));
      double down = smooth(-velocity.y(), 1.0, 5.0);
      double heavy = smooth(load, 1.1, 1.4);
      return 0.22 + 0.78 * Math.max(ahead, Math.max(down, heavy));
   }

   private static double smooth(double x, double from, double to) {
      double t = Math.max(0.0, Math.min(1.0, (x - from) / (to - from)));
      return t * t * (3.0 - 2.0 * t);
   }

   private static double shrink(double cabin, double inside) {
      return 1.0 - cabin * (1.0 - inside);
   }

   private static double horizontal(Vec3 v) {
      return Math.hypot(v.x(), v.z());
   }

   public static enum Layer implements AircraftVoiceLayer {
      CHOP("mi8.rotor_chop"),
      SLOW("mi8.rotor_slow"),
      FAR("mi8.rotor_far"),
      SLAP("mi8.rotor_slap"),
      WASH("mi8.rotor_wash"),
      GEARBOX("mi8.gearbox"),
      ROTOR_CABIN("mi8.rotor_cabin"),
      TAIL("mi8.tail");

      private final String sound;

      private Layer(String sound) {
         this.sound = sound;
      }

      @Override
      public String sound() {
         return this.sound;
      }

      @Override
      public boolean cockpit() {
         return this == ROTOR_CABIN;
      }

      @Override
      public Directivity.Pattern pattern() {
         return this == SLAP ? Directivity.Pattern.SLAP : Directivity.Pattern.OMNI;
      }

      @Override
      public boolean packed() {
         return false;
      }

      @Override
      public double gain(double value, double distance, double cabin) {
         return this.gain(value, distance, cabin, Vec3.ZERO);
      }

      @Override
      public double gain(double value, double distance, double cabin, Vec3 velocity) {
         return this.gain(value, distance, cabin, velocity, Mi8Audio.loadCue(1.0));
      }

      @Override
      public double gain(double value, double distance, double cabin, Vec3 velocity, double aux) {
         cabin = Math.max(0.0, Math.min(1.0, cabin));
         double nr = Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
         double load = Mi8Audio.smooth(Mi8Audio.load(aux), 0.1, 1.0);
         double spin = Mi8Audio.smooth(nr, 0.08, 0.55);

         double g = switch (this) {
            case CHOP -> VehicleAcoustics.sourceGain(distance, 0.0, 80.0, 1000.0, 1.0, 0.32, 0.0)
               * Mi8Audio.smooth(nr, 0.42, 0.6)
               * (0.55 + 0.45 * Mi8Audio.smooth(nr, 0.6, 1.0))
               * (0.62 + 0.38 * load)
               * (1.0 - 0.1 * Mi8Audio.smooth(Mi8Audio.horizontal(velocity), 25.0, 65.0))
               * Mi8Audio.shrink(cabin, 0.14);
            case SLOW -> 0.85
               * VehicleAcoustics.sourceGain(distance, 0.0, 60.0, 600.0, 1.0, 0.3, 0.0)
               * Mi8Audio.smooth(nr, 0.03, 0.18)
               * (1.0 - Mi8Audio.smooth(nr, 0.42, 0.6))
               * Mi8Audio.shrink(cabin, 0.25);
            case FAR -> 0.9
               * VehicleAcoustics.sourceGain(distance, 0.0, 350.0, 1600.0, 0.12, 0.75, 0.0)
               * Mi8Audio.smooth(nr, 0.45, 0.85)
               * (0.6 + 0.4 * load)
               * Mi8Audio.shrink(cabin, 0.1);
            case SLAP -> 0.85
               * VehicleAcoustics.sourceGain(distance, 0.0, 60.0, 900.0, 1.0, 0.4, 0.0)
               * Mi8Audio.smooth(nr, 0.6, 0.95)
               * Mi8Audio.slap(velocity, Mi8Audio.load(aux))
               * Mi8Audio.shrink(cabin, 0.06);
            case WASH -> 0.32
               * VehicleAcoustics.sourceGain(distance, 0.0, 35.0, 300.0, 1.0, 0.35, 0.0)
               * spin
               * spin
               * (0.45 + 0.55 * load)
               * Mi8Audio.shrink(cabin, 0.25);
            case GEARBOX -> Mi8Audio.smooth(nr, 0.06, 0.4)
               * (cabin * 0.62 + (1.0 - cabin) * 0.5 * VehicleAcoustics.sourceGain(distance, 0.0, 12.0, 140.0, 1.0, 0.22, 0.0));
            case ROTOR_CABIN -> 0.9 * cabin * spin * (0.55 + 0.45 * Mi8Audio.smooth(nr, 0.5, 1.0)) * (0.8 + 0.2 * load);
            case TAIL -> 0.85
               * VehicleAcoustics.sourceGain(distance, 0.0, 30.0, 500.0, 1.0, 0.3, 0.0)
               * Mi8Audio.smooth(nr, 0.2, 0.8)
               * (0.75 + 0.25 * load)
               * Mi8Audio.shrink(cabin, 0.05);
         };
         return Math.max(0.0, Math.min(1.0, g));
      }

      @Override
      public float pitch(double value) {
         double nr = Double.isFinite(value) ? value : 0.0;
         return (float)Math.max(0.5, Math.min(2.0, this == SLOW ? 2.0 * nr : nr));
      }
   }
}
