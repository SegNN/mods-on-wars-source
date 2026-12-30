package ivf.aircraft.crew;

import java.util.Arrays;
import java.util.Locale;

public final class AircraftAlerts {
   public static final int ALL = (1 << AircraftAlerts.Alert.values().length) - 1;

   private AircraftAlerts() {
   }

   public static int flight(AircraftAlerts.Flight f, int previous) {
      int out = 0;
      if (f.leftFire()) {
         out |= AircraftAlerts.Alert.FIRE_LEFT.bit();
      }

      if (f.rightFire()) {
         out |= AircraftAlerts.Alert.FIRE_RIGHT.bit();
      }

      if (f.airborne()) {
         if (f.helicopter()) {
            if (f.rotor() < (has(previous, AircraftAlerts.Alert.ROTOR_LOW) ? 0.96 : 0.93)) {
               out |= AircraftAlerts.Alert.ROTOR_LOW.bit();
            }
         } else {
            if (f.airspeed() > 40.0 && Math.abs(f.aoa()) > Math.toRadians(has(previous, AircraftAlerts.Alert.MAX_AOA) ? 13.0 : 16.0)) {
               out |= AircraftAlerts.Alert.MAX_AOA.bit();
            }

            if (f.g() > (has(previous, AircraftAlerts.Alert.MAX_G) ? 5.8 : 6.3) || f.g() < (has(previous, AircraftAlerts.Alert.MAX_G) ? -2.0 : -2.5)) {
               out |= AircraftAlerts.Alert.MAX_G.bit();
            }
         }

         if (f.leftOut()) {
            out |= AircraftAlerts.Alert.ENGINE_LEFT_OUT.bit();
         }

         if (f.rightOut()) {
            out |= AircraftAlerts.Alert.ENGINE_RIGHT_OUT.bit();
         }

         if (f.fuelFraction() < 0.12) {
            out |= AircraftAlerts.Alert.FUEL_LOW.bit();
         }

         if (Double.isFinite(f.height())
            && f.height() > 0.0
            && f.sink() > (f.helicopter() ? 5 : 3)
            && f.height() < Math.max(8.0, f.sink() * 2.0)
            && (!f.gearDown() || f.sink() > 7.0)) {
            out |= AircraftAlerts.Alert.TERRAIN.bit();
         }

         if (f.damaged()) {
            out |= AircraftAlerts.Alert.STRUCTURE.bit();
         }
      }

      return out;
   }

   public static boolean has(int flags, AircraftAlerts.Alert a) {
      return (flags & a.bit()) != 0;
   }

   public static AircraftAlerts.Alert tone(int flags) {
      AircraftAlerts.Alert out = null;

      for (AircraftAlerts.Alert a : AircraftAlerts.Alert.values()) {
         if (has(flags, a) && (out == null || a.priority > out.priority)) {
            out = a;
         }
      }

      return out;
   }

   public static enum Alert {
      MISSILE(100, 5.0, 2.5),
      FIRE_LEFT(95, 10.0, 2.4),
      FIRE_RIGHT(95, 10.0, 2.4),
      ROTOR_LOW(90, 8.0, 2.4),
      TERRAIN(85, 7.0, 2.2),
      MAX_AOA(80, 8.0, 3.0),
      MAX_G(80, 8.0, 3.0),
      ENGINE_LEFT_OUT(70, 15.0, 2.4),
      ENGINE_RIGHT_OUT(70, 15.0, 2.4),
      STRUCTURE(65, 15.0, 2.5),
      FUEL_LOW(40, 30.0, 2.4),
      RADAR_LAUNCH(105, 5.0, 2.5),
      RADAR_LOCK(55, 10.0, 2.3),
      RADAR_SEARCH(20, 20.0, 2.0);

      public final int priority;
      public final double repeat;
      public final double duration;

      private Alert(int priority, double repeat, double duration) {
         this.priority = priority;
         this.repeat = repeat;
         this.duration = Math.max(4.0, duration);
      }

      public int bit() {
         return 1 << this.ordinal();
      }

      public String sound() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public record Flight(
      boolean helicopter,
      boolean airborne,
      double airspeed,
      double aoa,
      double g,
      double rotor,
      boolean leftOut,
      boolean rightOut,
      boolean leftFire,
      boolean rightFire,
      double fuelFraction,
      double height,
      double sink,
      boolean gearDown,
      boolean damaged
   ) {
   }

   public static final class Voice {
      private final double[] last = new double[AircraftAlerts.Alert.values().length];
      private double clock;
      private double remaining;
      private AircraftAlerts.Alert current;

      public Voice() {
         Arrays.fill(this.last, -1.0E9);
      }

      public AircraftAlerts.Alert update(double dt, int flags) {
         this.clock += dt;
         this.remaining = Math.max(0.0, this.remaining - dt);
         AircraftAlerts.Alert next = null;

         for (AircraftAlerts.Alert a : AircraftAlerts.Alert.values()) {
            if (AircraftAlerts.has(flags, a) && this.clock - this.last[a.ordinal()] >= a.repeat && (next == null || a.priority > next.priority)) {
               next = a;
            }
         }

         if (next != null && (!(this.remaining > 0.0) || this.current == null || next.priority > this.current.priority)) {
            this.current = next;
            this.last[next.ordinal()] = this.clock;
            this.remaining = next.duration;
            return next;
         } else {
            return null;
         }
      }

      public AircraftAlerts.Alert current() {
         return this.remaining > 0.0 ? this.current : null;
      }
   }
}
