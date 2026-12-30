package ivf.humvee.bike;

public final class BikeHeadLook {
   public static final double YAW_LIMIT = BikeHeadLook.Limits.BIKE.yaw();
   public static final double MIN_PITCH = BikeHeadLook.Limits.BIKE.minPitch();
   public static final double MAX_PITCH = BikeHeadLook.Limits.BIKE.maxPitch();
   public static final double NEUTRAL_PITCH = 30.0;
   private static final double BIKE_RESPONSE = 0.055;
   private final BikeHeadLook.Limits limits;
   private final double response;
   private double yaw;
   private double pitch;
   private boolean ready;

   public BikeHeadLook() {
      this(BikeHeadLook.Limits.BIKE, 0.055);
   }

   public BikeHeadLook(BikeHeadLook.Limits limits, double response) {
      this.limits = limits;
      this.response = response;
   }

   public static double limitYaw(double value) {
      return BikeHeadLook.Limits.BIKE.limitYaw(value);
   }

   public static double limitPitch(double value) {
      return BikeHeadLook.Limits.BIKE.limitPitch(0.0, value);
   }

   public static double viewPitch(double value) {
      return 30.0 + limitPitch(value);
   }

   public void reset(double yaw, double pitch) {
      BikeHeadLook.Angles a = this.limits.limit(yaw, pitch);
      this.yaw = a.yaw();
      this.pitch = a.pitch();
      this.ready = true;
   }

   public BikeHeadLook.Angles sample() {
      return new BikeHeadLook.Angles(this.yaw, this.pitch);
   }

   public BikeHeadLook.Angles update(double targetYaw, double targetPitch, double dt) {
      if (Double.isFinite(targetYaw) && Double.isFinite(targetPitch) && Double.isFinite(dt) && !(dt < 0.0)) {
         if (!this.ready) {
            this.reset(targetYaw, targetPitch);
         }

         double alpha = -Math.expm1(-dt / this.response);
         BikeHeadLook.Angles target = this.limits.limit(targetYaw, targetPitch);
         this.yaw = this.yaw + (target.yaw() - this.yaw) * alpha;
         this.pitch = this.pitch + (target.pitch() - this.pitch) * alpha;
         return this.sample();
      } else {
         throw new IllegalArgumentException("Head look clock/input");
      }
   }

   public record Angles(double yaw, double pitch) {
   }

   public record Limits(double yaw, double minPitch, double maxPitch, double backFrom, double backScale) {
      public static final BikeHeadLook.Limits BIKE = new BikeHeadLook.Limits(75.0, -65.0, 15.0, 75.0, 1.0);
      public static final BikeHeadLook.Limits SU25_PILOT = new BikeHeadLook.Limits(120.0, -60.0, 50.0, 90.0, 0.5);

      public double limitYaw(double value) {
         return Math.max(-this.yaw, Math.min(this.yaw, value));
      }

      public double minPitchAt(double headYaw) {
         return this.minPitch * this.scaleAt(headYaw);
      }

      public double maxPitchAt(double headYaw) {
         return this.maxPitch * this.scaleAt(headYaw);
      }

      public double limitPitch(double headYaw, double value) {
         double s = this.scaleAt(headYaw);
         return Math.max(this.minPitch * s, Math.min(this.maxPitch * s, value));
      }

      public BikeHeadLook.Angles limit(double headYaw, double headPitch) {
         double y = this.limitYaw(headYaw);
         return new BikeHeadLook.Angles(y, this.limitPitch(y, headPitch));
      }

      private double scaleAt(double headYaw) {
         if (!(this.backScale >= 1.0) && !(this.yaw <= this.backFrom)) {
            double t = Math.max(0.0, Math.min(1.0, (Math.abs(headYaw) - this.backFrom) / (this.yaw - this.backFrom)));
            return 1.0 - (1.0 - this.backScale) * t * t * (3.0 - 2.0 * t);
         } else {
            return 1.0;
         }
      }
   }
}
