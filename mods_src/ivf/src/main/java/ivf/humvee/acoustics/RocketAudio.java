package ivf.humvee.acoustics;

import ivf.humvee.AircraftVoiceLayer;
import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import java.util.List;

public final class RocketAudio {
   public static final List<RocketAudio.Layer> ROCKET = List.of(RocketAudio.Layer.ROCKET_MOTOR, RocketAudio.Layer.ROCKET_FAR, RocketAudio.Layer.ROCKET_COAST);
   public static final List<RocketAudio.Layer> MISSILE = List.of(
      RocketAudio.Layer.MISSILE_MOTOR, RocketAudio.Layer.MISSILE_FAR, RocketAudio.Layer.MISSILE_COAST
   );
   public static final double RANGE = 1800.0;

   private RocketAudio() {
   }

   public static float pack(double speed, boolean burning) {
      return Su25Audio.pack(speed, burning);
   }

   public static double speed(double packed) {
      return Su25Audio.speed(packed);
   }

   public static boolean burning(double packed) {
      return Su25Audio.onWheels(packed);
   }

   public static float size(double calibre) {
      return (float)Propagation.clamp(Math.pow(80.0 / Math.max(40.0, calibre), 0.45), 0.7, 1.3);
   }

   public static enum Layer implements AircraftVoiceLayer {
      ROCKET_MOTOR("acoustics.rocket_motor", false, true),
      ROCKET_FAR("acoustics.rocket_motor_far", false, true),
      ROCKET_COAST("acoustics.rocket_coast", false, false),
      MISSILE_MOTOR("acoustics.missile_motor", true, true),
      MISSILE_FAR("acoustics.rocket_motor_far", true, true),
      MISSILE_COAST("acoustics.rocket_coast", true, false);

      private final String sound;
      private final boolean missile;
      private final boolean motor;

      private Layer(String sound, boolean missile, boolean motor) {
         this.sound = sound;
         this.missile = missile;
         this.motor = motor;
      }

      @Override
      public String sound() {
         return this.sound;
      }

      @Override
      public boolean cockpit() {
         return false;
      }

      @Override
      public boolean packed() {
         return true;
      }

      public boolean missile() {
         return this.missile;
      }

      @Override
      public Directivity.Pattern pattern() {
         return this.motor ? Directivity.Pattern.ROCKET : Directivity.Pattern.OMNI;
      }

      @Override
      public double gain(double value, double distance, double cabin) {
         double speed = RocketAudio.speed(value);
         boolean burning = RocketAudio.burning(value);

         return switch (this) {
            case ROCKET_MOTOR -> burning ? 0.95 * VehicleAcoustics.sourceGain(distance, 0.0, 60.0, 700.0, 1.0, 0.3, 0.0) : 0.0;
            case ROCKET_FAR -> burning ? 0.8 * VehicleAcoustics.sourceGain(distance, 0.0, 180.0, 1800.0, 0.12, 0.75, 0.0) : 0.0;
            case MISSILE_MOTOR -> burning ? 0.85 * VehicleAcoustics.sourceGain(distance, 0.0, 50.0, 600.0, 1.0, 0.3, 0.0) : 0.0;
            case MISSILE_FAR -> burning ? 0.6 * VehicleAcoustics.sourceGain(distance, 0.0, 150.0, 1400.0, 0.1, 0.6, 0.0) : 0.0;
            case ROCKET_COAST, MISSILE_COAST -> 0.9
               * VehicleAcoustics.sourceGain(distance, 0.0, 40.0, 700.0, 1.0, 0.3, 0.0)
               * Propagation.smooth(speed, 60.0, 320.0)
               * (burning ? 0.2 : 1.0);
         };
      }

      @Override
      public float pitch(double value) {
         return this.pitch(value, 1.0);
      }

      @Override
      public float pitch(double value, double size) {
         double s = Propagation.clamp(size, 0.6, 1.6);

         double p = switch (this) {
            case ROCKET_MOTOR, MISSILE_MOTOR -> s;
            case ROCKET_FAR -> 0.95 * s;
            case MISSILE_FAR -> 1.12 * s;
            case ROCKET_COAST, MISSILE_COAST -> 0.8 + 0.45 * Math.min(1.0, RocketAudio.speed(value) / 700.0);
         };
         return (float)Propagation.clamp(p, 0.5, 2.0);
      }
   }
}
