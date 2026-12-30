package ivf.render;

public final class PilotCameraMotion {
   private double pitch;
   private double yaw;
   private double roll;
   private double clock;

   public void reset() {
      this.pitch = this.yaw = this.roll = this.clock = 0.0;
   }

   public PilotCameraMotion.Angles update(double dt, double speed, double load, double pitchRate, double yawRate, double rollRate, double power) {
      if (Double.isFinite(dt) && !(dt <= 0.0)) {
         dt = Math.min(0.1, dt);
         this.clock += dt;
         double k = -Math.expm1(-dt / 0.16);
         this.pitch = this.pitch + (clamp(-pitchRate * 1.4 - (load - 1.0) * 0.38, 2.5) - this.pitch) * k;
         this.yaw = this.yaw + (clamp(-yawRate * 1.8, 2.0) - this.yaw) * k;
         this.roll = this.roll + (clamp(-rollRate * 1.6, 2.2) - this.roll) * k;
         return this.sample(speed, power);
      } else {
         return this.sample(speed, power);
      }
   }

   private PilotCameraMotion.Angles sample(double speed, double power) {
      double a = Math.max(0.0, Math.min(1.0, speed / 80.0)) * (0.025 + 0.065 * Math.max(0.0, Math.min(1.0, power)));
      return new PilotCameraMotion.Angles(
         this.pitch + a * (Math.sin(this.clock * 67.0) + 0.35 * Math.sin(this.clock * 103.0)),
         this.yaw + a * 0.6 * Math.sin(this.clock * 59.0 + 0.7),
         this.roll + a * 0.7 * Math.sin(this.clock * 73.0 + 1.1)
      );
   }

   private static double clamp(double x, double bound) {
      return Math.max(-bound, Math.min(bound, x));
   }

   public record Angles(double pitch, double yaw, double roll) {
   }
}
