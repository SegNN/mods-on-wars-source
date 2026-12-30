package ivf.aircraft.weapons;

import ivf.physics.math.Vec3;

public final class FlareRule {
   public static final int LOAD = 64;
   public static final int PER_PRESS = 2;
   public static final double LIFE = 5.0;
   public static final double DRAG_PER_TICK = 0.94;

   private FlareRule() {
   }

   public static Vec3 velocity(Vec3 v, double dt) {
      return v.multiply(Math.pow(0.94, dt / 0.05)).add(new Vec3(0.0, -9.80665 * dt, 0.0));
   }
}
