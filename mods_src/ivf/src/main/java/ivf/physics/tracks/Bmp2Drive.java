package ivf.physics.tracks;

import ivf.physics.vehicle.Fuel;
import ivf.physics.vehicle.FuelSpec;

public final class Bmp2Drive {
   public static final double FORWARD = 18.055555555555554;
   public static final double REVERSE = 2.944444444444444;
   public static final double ENGINE_POWER = 221000.0;
   public static final double EFFICIENCY = 0.8;
   public static final double POWER = 176800.0;
   public static final double LAUNCH_FORCE = 45000.0;
   public static final double TURN_RADIUS = 7.063;
   public static final double LATERAL_ACCEL = 4.0;
   public static final double PIVOT_RATE = 0.4;
   public static final FuelSpec FUEL = new FuelSpec(Fuel.DIESEL, 462.0, 0.4, 5.0, 83.77580409572782, 0.0);
   public static final double ENGINE_MAX_RPM = 2800.0;
   public static final double TRACK_ROLLING = 0.045;
   public static final double TRAVEL_BLEND = 0.5;

   public static double engineRpm(double speed) {
      return 800.0 + Math.min(1.0, Math.abs(speed) / 18.0) * 2000.0;
   }

   public static double trackLoss(double speed) {
      return 6312.735000000001 * Math.abs(speed);
   }

   private Bmp2Drive() {
   }

   public static double yawLimit(double speed, boolean driving) {
      return !driving ? Math.min(0.4, 4.0 / Math.max(1.0, Math.abs(speed))) : Math.min(Math.abs(speed) / 7.063, 4.0 / Math.max(1.0, Math.abs(speed)));
   }

   public static double travel(double speed, double throttle) {
      double command = throttle < -0.05 ? -1.0 : 1.0;
      double moving = Math.min(1.0, Math.abs(speed) / 0.5);
      return moving * Math.signum(speed) + (1.0 - moving) * command;
   }

   public static double target(double throttle, double steer, double speedLimit) {
      return Math.abs(throttle) < 0.05
         ? Math.abs(steer) * 0.4 * 1.63295
         : throttle * (throttle > 0.0 ? Math.min(18.055555555555554, speedLimit) : 2.944444444444444);
   }

   public static double powerScale(double requested, double available) {
      return requested > available ? Math.max(0.0, available) / requested : 1.0;
   }
}
