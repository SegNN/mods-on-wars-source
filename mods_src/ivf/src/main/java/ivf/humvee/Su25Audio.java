package ivf.humvee;

import ivf.humvee.acoustics.Directivity;
import java.util.List;
import java.util.UUID;

public final class Su25Audio {
   public static final double IDLE = 0.33;
   public static final double IDLE_RANGE = 180.0;
   public static final double EXTERIOR_RANGE = 500.0;
   private static final double WHINE_INSIDE = 0.12;
   private static final double ROAR_INSIDE = 0.2;
   private static final double WIND_INSIDE = 0.25;
   public static final double MUFFLED = 0.2;
   public static final float WARNING_VOICE = 1.0F;
   public static final float WARNING_TONE = 0.75F;
   public static final float WARNING_TONE_WITH_VOICE = 0.3F;
   public static final List<Su25Audio.Layer> ENGINE_LAYERS = List.of(Su25Audio.Layer.WHINE, Su25Audio.Layer.ROAR, Su25Audio.Layer.RUMBLE, Su25Audio.Layer.CABIN);
   public static final List<Su25Audio.Layer> AIR_LAYERS = List.of(
      Su25Audio.Layer.WIND_LOW, Su25Audio.Layer.WIND_HIGH, Su25Audio.Layer.WIND_CABIN, Su25Audio.Layer.ROLL
   );
   private static final double WHEELS = 1000.0;
   public static final double CABIN_TIME = 0.3;

   public static double intercomDuck(double current, boolean voice, boolean tone, double dt) {
      double target = voice ? 0.2 : (tone ? 0.65 : 1.0);
      current = Math.max(0.2, Math.min(1.0, current));
      return target + (current - target) * Math.exp(-Math.max(0.0, dt) / (target < current ? 0.08 : 0.6));
   }

   private Su25Audio() {
   }

   public static double power(double spool) {
      return Math.max(0.0, Math.min(1.0, (spool - 0.33) / 0.6699999999999999));
   }

   public static double engineRange(double spool) {
      return 180.0 + 320.0 * power(spool);
   }

   private static double smooth(double x, double from, double to) {
      double t = Math.max(0.0, Math.min(1.0, (x - from) / (to - from)));
      return t * t * (3.0 - 2.0 * t);
   }

   private static double shrink(double cabin, double inside) {
      return 1.0 - cabin * (1.0 - inside);
   }

   public static float pack(double speed, boolean onWheels) {
      return (float)(Math.max(0.0, Math.min(999.0, speed)) + (onWheels ? 1000.0 : 0.0));
   }

   public static double speed(double packed) {
      return packed >= 1000.0 ? packed - 1000.0 : packed;
   }

   public static boolean onWheels(double packed) {
      return packed >= 1000.0;
   }

   public static UUID voice(UUID aircraft, int index) {
      if (index >= 0 && index <= 3) {
         return new UUID(aircraft.getMostSignificantBits(), aircraft.getLeastSignificantBits() & -4L | index);
      } else {
         throw new IllegalArgumentException("Su-25 voice");
      }
   }

   public static boolean belongs(UUID voice, UUID aircraft) {
      return voice.getMostSignificantBits() == aircraft.getMostSignificantBits()
         && voice.getLeastSignificantBits() >> 2 == aircraft.getLeastSignificantBits() >> 2;
   }

   public static double cabin(double cabin, boolean inside, double dt) {
      double target = inside ? 1.0 : 0.0;
      return Math.max(0.0, Math.min(1.0, target + (cabin - target) * Math.exp(-Math.max(0.0, dt) / 0.3)));
   }

   public static double doppler(double vSource, double vListener) {
      double c = 343.0;
      return Math.max(0.6, Math.min(1.7, (c + vListener) / Math.max(0.2 * c, c + vSource)));
   }

   public static double dopplerWeight(double distance) {
      return smooth(distance, 10.0, 50.0);
   }

   public static int period(double speed) {
      return speed > 30.0 ? 3 : 5;
   }

   public static enum Group {
      ENGINE,
      AIR;
   }

   public static enum Layer implements AircraftVoiceLayer {
      WHINE("su25.whine", Su25Audio.Group.ENGINE),
      ROAR("su25.roar", Su25Audio.Group.ENGINE),
      RUMBLE("su25.rumble", Su25Audio.Group.ENGINE),
      CABIN("su25.cabin", Su25Audio.Group.ENGINE),
      WIND_LOW("su25.wind_low", Su25Audio.Group.AIR),
      WIND_HIGH("su25.wind_high", Su25Audio.Group.AIR),
      WIND_CABIN("su25.wind_cabin", Su25Audio.Group.AIR),
      ROLL("su25.roll", Su25Audio.Group.AIR);

      private final String sound;
      private final Su25Audio.Group group;

      private Layer(String sound, Su25Audio.Group group) {
         this.sound = sound;
         this.group = group;
      }

      @Override
      public String sound() {
         return this.sound;
      }

      public Su25Audio.Group group() {
         return this.group;
      }

      @Override
      public boolean packed() {
         return this.group == Su25Audio.Group.AIR;
      }

      @Override
      public boolean cockpit() {
         return this == CABIN || this == WIND_CABIN;
      }

      @Override
      public Directivity.Pattern pattern() {
         return switch (this) {
            case WHINE -> Directivity.Pattern.INTAKE;
            case ROAR -> Directivity.Pattern.EXHAUST;
            case RUMBLE -> Directivity.Pattern.EXHAUST_LOW;
            default -> Directivity.Pattern.OMNI;
         };
      }

      @Override
      public double gain(double value, double distance, double cabin) {
         cabin = Math.max(0.0, Math.min(1.0, cabin));
         double power = Su25Audio.power(value);
         double outsideDistance = distance * 500.0 / Su25Audio.engineRange(value);

         return switch (this) {
            case WHINE -> 0.4
               * VehicleAcoustics.sourceGain(outsideDistance, 0.0, 40.0, 180.0, 1.0, 0.55, 0.0)
               * Su25Audio.smooth(value, 0.03, 0.25)
               * (0.55 + 0.45 * power)
               * Su25Audio.shrink(cabin, 0.12);
            case ROAR -> 0.45
               * VehicleAcoustics.sourceGain(outsideDistance, 0.0, 70.0, 350.0, 1.0, 0.35, 0.0)
               * Su25Audio.smooth(value, 0.05, 0.33)
               * (0.3 + 0.7 * Math.pow(power, 1.2))
               * Su25Audio.shrink(cabin, 0.2);
            case RUMBLE -> 0.18
               * VehicleAcoustics.sourceGain(outsideDistance, 0.0, 100.0, 500.0, 1.0, 0.18, 0.0)
               * Su25Audio.smooth(value, 0.1, 0.4)
               * (0.6 + 0.4 * power)
               * (1.0 - cabin);
            case CABIN -> 0.8 * cabin * Su25Audio.smooth(value, 0.02, 0.3) * (0.6 + 0.4 * power);
            case WIND_LOW -> 0.45
               * VehicleAcoustics.sourceGain(distance, 0.0, 30.0, 160.0, 1.0, 0.45, 0.0)
               * Su25Audio.smooth(Su25Audio.speed(value), 8.0, 140.0)
               * Su25Audio.shrink(cabin, 0.25);
            case WIND_HIGH -> 0.4
               * VehicleAcoustics.sourceGain(distance, 0.0, 30.0, 160.0, 1.0, 0.45, 0.0)
               * Su25Audio.smooth(Su25Audio.speed(value), 90.0, 260.0)
               * Su25Audio.shrink(cabin, 0.15);
            case WIND_CABIN -> 0.6 * cabin * Su25Audio.smooth(Su25Audio.speed(value), 6.0, 200.0);
            case ROLL -> Su25Audio.onWheels(value)
               ? 0.5
                  * VehicleAcoustics.sourceGain(distance, 0.0, 25.0, 120.0, 1.0, 0.4, 0.0)
                  * Su25Audio.smooth(Su25Audio.speed(value), 1.5, 25.0)
                  * (0.5 + 0.5 * Su25Audio.smooth(Su25Audio.speed(value), 25.0, 90.0))
                  * (1.0 - 0.6 * cabin)
               : 0.0;
         };
      }

      @Override
      public float pitch(double value) {
         double v = Math.min(1.0, Su25Audio.speed(value) / 250.0);

         double p = switch (this) {
            case WHINE -> 0.4 + 1.2 * value;
            case ROAR -> 0.6 + 0.55 * value;
            case RUMBLE -> 0.55 + 0.6 * value;
            case CABIN -> 0.5 + 1.0 * value;
            case WIND_LOW -> 0.75 + 0.6 * v;
            case WIND_HIGH -> 0.8 + 0.5 * v;
            case WIND_CABIN -> 0.7 + 0.5 * v;
            case ROLL -> 0.6 + 0.7 * Math.min(1.0, Su25Audio.speed(value) / 90.0);
         };
         return (float)Math.max(0.5, Math.min(2.0, p));
      }
   }
}
