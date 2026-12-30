package ivf.aircraft.ah1z;

import ivf.aircraft.helictl.HelicopterAfcs;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.physics.math.Mat3;

public final class Ah1zArcade {
   public static final double MAX_PITCH = 0.55;
   public static final double MAX_ROLL = 0.65;
   public static final double CLIMB = 6.0;
   public static final double DESCENT = 4.0;
   public static final double YAW_RATE = 0.85;
   private double mass = 1.0;
   private double rotor;
   private double pitchReference;
   private double rollReference;
   private boolean initialized;
   private Mat3 inertia = Mat3.diagonal(1.0, 1.0, 1.0);
   public double forwardForce;
   public double rightForce;
   public double upForce;
   public double pitchTorque;
   public double yawTorque;
   public double rollTorque;

   public void mass(double value, Mat3 tensor) {
      this.mass = value;
      this.inertia = tensor;
   }

   public void restoreRotor(double value) {
      this.rotor = Math.max(0.0, Math.min(1.0, value));
   }

   public double rotor() {
      return this.rotor;
   }

   public void spin(double dt, boolean powered) {
      this.rotor = Math.max(0.0, Math.min(1.0, this.rotor + (powered ? 0.4 : -0.2) * dt));
   }

   public void step(double dt, HelicopterAfcs.Sensors s, HelicopterControlState c, boolean powered) {
      this.forwardForce = this.rightForce = this.upForce = this.pitchTorque = this.yawTorque = this.rollTorque = 0.0;
      if (powered && !(this.rotor < 0.85)) {
         double pitch = c.commandPitch();
         double roll = c.commandRoll();
         double yaw = c.commandYaw();
         double vertical = (c.commandCollective() - 0.5) * 2.0;
         if (s.onGround && vertical <= 0.01) {
            this.initialized = false;
         } else {
            if (!this.initialized) {
               this.pitchReference = s.pitch;
               this.rollReference = s.roll;
               this.initialized = true;
            }

            double follow = -Math.expm1(-dt / 0.16);
            this.pitchReference = this.pitchReference + (pitch * 0.55 - this.pitchReference) * follow;
            this.rollReference = this.rollReference + (roll * 0.65 - this.rollReference) * follow;
            this.forwardForce = -this.mass * (0.025 + 0.0018 * Math.abs(s.velForward)) * s.velForward;
            this.rightForce = -this.mass * (0.08 + 0.012 * Math.abs(s.velRight)) * s.velRight;
            double wantUp = vertical * (vertical > 0.0 ? 6.0 : 4.0);
            double verticalShare = Math.max(0.75, Math.cos(s.pitch) * Math.cos(s.roll));
            this.upForce = this.mass * (9.80665 + clamp((wantUp - s.velUp) * 1.5, 5.0)) / verticalShare;
            double forward = Math.max(0.0, s.velForward);
            double blend = Math.min(1.0, forward / 15.0);
            double coordinated = 9.80665 * Math.tan(s.roll) / Math.max(12.0, forward) * blend;
            double wantYaw = clamp(yaw * 0.85 + coordinated, 0.85);
            double ax = -clamp((this.pitchReference - s.pitch) * 10.0 - s.q * 5.0, 2.5);
            double ay = -clamp((wantYaw - s.r) * 5.0, 3.0);
            double az = clamp((this.rollReference - s.roll) * 12.0 - s.p * 5.5, 3.0);
            this.pitchTorque = this.inertia.xx() * ax + this.inertia.xy() * ay + this.inertia.xz() * az;
            this.yawTorque = this.inertia.yx() * ax + this.inertia.yy() * ay + this.inertia.yz() * az;
            this.rollTorque = this.inertia.zx() * ax + this.inertia.zy() * ay + this.inertia.zz() * az;
         }
      } else {
         this.initialized = false;
      }
   }

   private static double clamp(double value, double limit) {
      return Math.max(-limit, Math.min(limit, value));
   }
}
