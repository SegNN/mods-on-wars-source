package ivf.humvee;

import ivf.humvee.acoustics.Directivity;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.UUID;

public final class Ah1zAudio {
   public static final double ROTOR_RANGE = 800.0;
   public static final double TAIL_RANGE = 350.0;
   public static final double AIR_RANGE = 120.0;
   public static final List<Ah1zAudio.Layer> ROTOR_LAYERS = List.of(
      Ah1zAudio.Layer.CHOP, Ah1zAudio.Layer.SLAP, Ah1zAudio.Layer.WASH, Ah1zAudio.Layer.ROTOR_CABIN
   );
   public static final List<Ah1zAudio.Layer> TAIL_LAYERS = List.of(Ah1zAudio.Layer.TAIL);
   public static final List<Ah1zAudio.Layer> AIR_LAYERS = List.of(
      Ah1zAudio.Layer.WIND_LOW, Ah1zAudio.Layer.WIND_HIGH, Ah1zAudio.Layer.WIND_CABIN, Ah1zAudio.Layer.SKID
   );
   private static final double SKIDS = 1000.0;
   public static final int ROTOR = 0;
   public static final int TAIL = 1;
   public static final int AIR = 2;
   public static final int ENGINE = 4;

   private Ah1zAudio() {
   }

   public static float pitch(double speed) {
      return (float)Math.max(0.5, Math.min(2.0, 1.15 * speed));
   }

   public static double loudness(double speed) {
      return Math.max(0.0, Math.min(1.0, speed - 0.1));
   }

   public static double engineInside(double cabin) {
      return 1.0 - 0.5 * Math.max(0.0, Math.min(1.0, cabin));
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

   public static double slap(Vec3 velocity) {
      double ahead = smooth(horizontal(velocity), 5.0, 18.0) * (1.0 - smooth(horizontal(velocity), 40.0, 80.0));
      double down = smooth(-velocity.y(), 0.8, 4.5);
      return 0.3 + 0.7 * Math.max(ahead, down);
   }

   public static float pack(double speed, boolean onSkids) {
      return (float)(Math.max(0.0, Math.min(999.0, speed)) + (onSkids ? 1000.0 : 0.0));
   }

   public static double speed(double packed) {
      return packed >= 1000.0 ? packed - 1000.0 : packed;
   }

   public static boolean onSkids(double packed) {
      return packed >= 1000.0;
   }

   public static UUID voice(UUID aircraft, int index) {
      if (index >= 0 && index <= 7) {
         return new UUID(aircraft.getMostSignificantBits(), aircraft.getLeastSignificantBits() & -8L | index);
      } else {
         throw new IllegalArgumentException("AH-1Z voice");
      }
   }

   public static boolean belongs(UUID voice, UUID aircraft) {
      return voice.getMostSignificantBits() == aircraft.getMostSignificantBits()
         && voice.getLeastSignificantBits() >> 3 == aircraft.getLeastSignificantBits() >> 3;
   }

   public static int period(double speed) {
      return speed > 8.0 ? 3 : 5;
   }

   public static enum Group {
      ROTOR,
      TAIL,
      AIR;
   }

   public static enum Layer implements AircraftVoiceLayer {
      CHOP("ah1z.rotor_chop", Ah1zAudio.Group.ROTOR),
      SLAP("ah1z.rotor_slap", Ah1zAudio.Group.ROTOR),
      WASH("ah1z.rotor_wash", Ah1zAudio.Group.ROTOR),
      ROTOR_CABIN("ah1z.rotor_cabin", Ah1zAudio.Group.ROTOR),
      TAIL("ah1z.tail", Ah1zAudio.Group.TAIL),
      WIND_LOW("ah1z.wind_low", Ah1zAudio.Group.AIR),
      WIND_HIGH("ah1z.wind_high", Ah1zAudio.Group.AIR),
      WIND_CABIN("ah1z.wind_cabin", Ah1zAudio.Group.AIR),
      SKID("ah1z.skid_slide", Ah1zAudio.Group.AIR);

      private final String sound;
      private final Ah1zAudio.Group group;

      private Layer(String sound, Ah1zAudio.Group group) {
         this.sound = sound;
         this.group = group;
      }

      @Override
      public String sound() {
         return this.sound;
      }

      public Ah1zAudio.Group group() {
         return this.group;
      }

      @Override
      public boolean packed() {
         return this.group == Ah1zAudio.Group.AIR;
      }

      @Override
      public boolean cockpit() {
         return this == ROTOR_CABIN || this == WIND_CABIN;
      }

      @Override
      public Directivity.Pattern pattern() {
         return this == SLAP ? Directivity.Pattern.SLAP : Directivity.Pattern.OMNI;
      }

      @Override
      public double gain(double value, double distance, double cabin) {
         return this.gain(value, distance, cabin, Vec3.ZERO);
      }

      @Override
      public double gain(double value, double distance, double cabin, Vec3 velocity) {
         cabin = Math.max(0.0, Math.min(1.0, cabin));
         double spin = Ah1zAudio.smooth(value, 0.08, 0.55);
         double v = Ah1zAudio.speed(value);

         return switch (this) {
            case CHOP -> VehicleAcoustics.sourceGain(distance, 0.0, 60.0, 800.0, 1.0, 0.4, 0.0)
               * spin
               * (0.65 + 0.35 * Ah1zAudio.smooth(value, 0.45, 1.0))
               * (1.0 - 0.12 * Ah1zAudio.smooth(Ah1zAudio.horizontal(velocity), 20.0, 60.0))
               * Ah1zAudio.shrink(cabin, 0.17);
            case SLAP -> 0.9
               * VehicleAcoustics.sourceGain(distance, 0.0, 40.0, 500.0, 1.0, 0.3, 0.0)
               * spin
               * Ah1zAudio.smooth(value, 0.5, 0.95)
               * Ah1zAudio.slap(velocity)
               * Ah1zAudio.shrink(cabin, 0.05);
            case WASH -> 0.3
               * VehicleAcoustics.sourceGain(distance, 0.0, 30.0, 250.0, 1.0, 0.35, 0.0)
               * spin
               * spin
               * (0.5 + 0.5 * Ah1zAudio.smooth(value, 0.5, 1.0))
               * Ah1zAudio.shrink(cabin, 0.3);
            case ROTOR_CABIN -> 0.85 * cabin * spin * (0.55 + 0.45 * Ah1zAudio.smooth(value, 0.5, 1.0));
            case TAIL -> 0.8
               * VehicleAcoustics.sourceGain(distance, 0.0, 25.0, 350.0, 1.0, 0.3, 0.0)
               * Ah1zAudio.smooth(value, 0.2, 0.8)
               * Ah1zAudio.shrink(cabin, 0.04);
            case WIND_LOW -> 0.5
               * VehicleAcoustics.sourceGain(distance, 0.0, 30.0, 120.0, 1.0, 0.45, 0.0)
               * Ah1zAudio.smooth(v, 4.0, 50.0)
               * Ah1zAudio.shrink(cabin, 0.3);
            case WIND_HIGH -> 0.35
               * VehicleAcoustics.sourceGain(distance, 0.0, 30.0, 120.0, 1.0, 0.45, 0.0)
               * Ah1zAudio.smooth(v, 35.0, 95.0)
               * Ah1zAudio.shrink(cabin, 0.15);
            case WIND_CABIN -> 0.6 * cabin * Ah1zAudio.smooth(v, 3.0, 60.0);
            case SKID -> Ah1zAudio.onSkids(value)
               ? 0.55
                  * VehicleAcoustics.sourceGain(distance, 0.0, 15.0, 100.0, 1.0, 0.4, 0.0)
                  * Ah1zAudio.smooth(v, 0.3, 6.0)
                  * (0.5 + 0.5 * Ah1zAudio.smooth(v, 6.0, 25.0))
                  * (1.0 - 0.5 * cabin)
               : 0.0;
         };
      }

      @Override
      public float pitch(double value) {
         double v = Ah1zAudio.speed(value);

         double p = switch (this) {
            case CHOP, SLAP, WASH, ROTOR_CABIN, TAIL -> value;
            case WIND_LOW -> 0.75 + 0.6 * Math.min(1.0, v / 110.0);
            case WIND_HIGH -> 0.8 + 0.5 * Math.min(1.0, v / 110.0);
            case WIND_CABIN -> 0.7 + 0.5 * Math.min(1.0, v / 110.0);
            case SKID -> 0.8 + 0.4 * Math.min(1.0, v / 20.0);
         };
         return (float)Math.max(0.5, Math.min(2.0, p));
      }
   }
}
