package ivf.aircraft.preflight;

import ivf.physics.math.Vec3;

public final class BrakeChute {
   public static final double AREA = 26.0;
   public static final double CD = 0.75;
   public static final double LIMIT = 270.0;
   public static final double WORKING_MIN = 180.0;
   public static final double WORKING_MAX = 230.0;
   public static final double FILL = 1.0;
   public static final double RISER = 9.0;
   public static final Vec3 CONTAINER = new Vec3(0.0, 2.15, -10.1);
   private BrakeChute.Stage stage = BrakeChute.Stage.PACKED;
   private double inflation;

   public BrakeChute.Stage stage() {
      return this.stage;
   }

   public void stage(BrakeChute.Stage stage) {
      this.stage = stage;
      if (stage != BrakeChute.Stage.TOWED) {
         this.inflation = 0.0;
      }
   }

   public double inflation() {
      return this.inflation;
   }

   public boolean packed() {
      return this.stage == BrakeChute.Stage.PACKED;
   }

   public BrakeChute.Deploy deploy(boolean onWheels, double indicatedKmh) {
      if (this.stage != BrakeChute.Stage.PACKED) {
         return BrakeChute.Deploy.NOT_PACKED;
      } else if (!onWheels) {
         return BrakeChute.Deploy.NOT_ON_WHEELS;
      } else if (indicatedKmh > 270.0) {
         this.stage = BrakeChute.Stage.EMPTY;
         this.inflation = 0.0;
         return BrakeChute.Deploy.TORN;
      } else {
         this.stage = BrakeChute.Stage.TOWED;
         this.inflation = 0.0;
         return BrakeChute.Deploy.OUT;
      }
   }

   public boolean release() {
      if (this.stage != BrakeChute.Stage.TOWED) {
         return false;
      } else {
         this.stage = BrakeChute.Stage.EMPTY;
         this.inflation = 0.0;
         return true;
      }
   }

   public boolean pack() {
      if (this.stage != BrakeChute.Stage.EMPTY) {
         return false;
      } else {
         this.stage = BrakeChute.Stage.PACKED;
         return true;
      }
   }

   public boolean step(double dt, double indicatedKmh) {
      if (this.stage != BrakeChute.Stage.TOWED) {
         return false;
      } else if (indicatedKmh > 270.0) {
         this.stage = BrakeChute.Stage.EMPTY;
         this.inflation = 0.0;
         return true;
      } else {
         this.inflation = Math.min(1.0, this.inflation + dt / 1.0);
         return false;
      }
   }

   public Vec3 drag(Vec3 airVelocity, double density) {
      if (this.stage != BrakeChute.Stage.TOWED) {
         return Vec3.ZERO;
      } else {
         double v = airVelocity.length();
         if (v < 1.0E-6) {
            return Vec3.ZERO;
         } else {
            double f = 0.5 * density * v * v * 0.75 * 26.0 * this.inflation;
            return airVelocity.multiply(-f / v);
         }
      }
   }

   public static double dragAt(double speed, double density) {
      return 0.5 * density * speed * speed * 0.75 * 26.0;
   }

   public static enum Deploy {
      OUT,
      NOT_PACKED,
      NOT_ON_WHEELS,
      TORN;
   }

   public static enum Stage {
      EMPTY,
      PACKED,
      TOWED;
   }
}
