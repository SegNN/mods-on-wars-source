package ivf.aircraft.helictl;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class HelicopterRateScheme {
   private static final double ROLL_RATE = Math.toRadians(88.0);
   private static final double PITCH_LEVEL = 0.18;
   private static final double ROLL_LEVEL = 0.25;
   private static final double HOVER_TILT = Math.toRadians(14.0);
   private static final double HOVER_MAX = Math.toRadians(24.0);
   private static final double HOVER_GAIN = 0.14;
   private double pitch;
   private double roll;
   public boolean hover;
   private double yawLead;
   private double hoverPitch;

   public void reset() {
      this.pitch = this.roll = this.yawLead = this.hoverPitch = 0.0;
   }

   public double pitch() {
      return this.pitch;
   }

   public double roll() {
      return this.roll;
   }

   public double yawLead() {
      return this.yawLead;
   }

   public HelicopterRateScheme.Command step(
      double dt,
      double mousePitch,
      double rollKey,
      double mouseYaw,
      boolean grounded,
      Quat rotation,
      Vec3 angularVelocity,
      Vec3 velocity,
      double maxPitch,
      double maxRoll,
      double yawRate
   ) {
      this.yawLead = clamp(this.yawLead + mouseYaw, -1.2, 1.2);
      double pedals = clamp(2.5 * this.yawLead / yawRate, -1.0, 1.0);
      if (grounded) {
         this.pitch = this.roll = 0.0;
         this.yawLead = this.yawLead * Math.exp(-dt / 0.3);
         return new HelicopterRateScheme.Command(0.0, 0.0, pedals * 0.35);
      } else {
         double turned = -angularVelocity.y() * dt;
         double left = this.yawLead - turned;
         this.yawLead = this.yawLead > 0.0 ? Math.max(0.0, left) : (this.yawLead < 0.0 ? Math.min(0.0, left) : 0.0);
         if (this.hover) {
            Vec3 f = rotation.rotate(Vec3.Z);
            double h = Math.hypot(f.x(), f.z());
            double fx = h < 1.0E-6 ? 0.0 : f.x() / h;
            double fz = h < 1.0E-6 ? 1.0 : f.z() / h;
            double forward = velocity.x() * fx + velocity.z() * fz;
            double right = -velocity.x() * fz + velocity.z() * fx;
            this.hoverPitch = clamp(this.hoverPitch + mousePitch, -HOVER_TILT, HOVER_TILT);
            this.pitch = clamp(this.hoverPitch + forward * 0.14, -HOVER_MAX, HOVER_MAX);
            this.roll = clamp(rollKey * HOVER_TILT - right * 0.14, -HOVER_MAX, HOVER_MAX);
         } else {
            this.hoverPitch = 0.0;
            this.pitch += mousePitch;
            this.roll = this.roll + rollKey * ROLL_RATE * dt;
            if (mousePitch == 0.0) {
               this.pitch = this.pitch * Math.exp(-0.18 * dt);
            }

            if (Math.abs(rollKey) < 0.02) {
               this.roll = this.roll * Math.exp(-0.25 * dt);
            }

            this.pitch = clamp(this.pitch, -maxPitch, maxPitch);
            this.roll = clamp(this.roll, -maxRoll, maxRoll);
         }

         return new HelicopterRateScheme.Command(clamp(this.pitch / maxPitch, -1.0, 1.0), clamp(this.roll / maxRoll, -1.0, 1.0), pedals);
      }
   }

   private static double clamp(double v, double lo, double hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public record Command(double pitch, double roll, double pedals) {
   }
}
