package ivf.aircraft.weapons;

import ivf.physics.math.Vec3;
import java.util.List;

public record IrSeeker(double sensitivity, double gate, double gimbal, double gLimit, double flareRejection) {
   public static final double FLARE_PEAK = 2.5;

   public IrSeeker(double sensitivity, double gate, double gimbal, double gLimit, double flareRejection) {
      if (sensitivity > 0.0 && gate > 0.0 && gimbal > gate && gLimit > 0.0 && flareRejection >= 0.0 && flareRejection <= 1.0) {
         this.sensitivity = sensitivity;
         this.gate = gate;
         this.gimbal = gimbal;
         this.gLimit = gLimit;
         this.flareRejection = flareRejection;
      } else {
         throw new IllegalArgumentException("IR seeker");
      }
   }

   public double range(double brightness) {
      return Math.sqrt(Math.max(0.0, brightness) / this.sensitivity);
   }

   public double maxTurn(double turnRate, double speed, double dt) {
      return Math.min(turnRate, this.gLimit * 9.80665 / Math.max(1.0, speed)) * dt;
   }

   public static double flare(double age, double life) {
      if (!(age >= 0.0) || age >= life) {
         return 0.0;
      } else if (age < 0.1) {
         return 2.5 * age / 0.1;
      } else if (age < 1.1) {
         return 2.5;
      } else {
         double s = 1.0 - (age - 1.1) / (life - 1.1);
         return 2.5 * s * s;
      }
   }

   public record Emitter(List<HeatSource> sources, Vec3 velocity, boolean flare, Object tag) {
   }

   public record Look(Vec3 aim, Vec3 velocity, double signal, Object brightest, boolean onFlare) {
   }

   public static final class Track {
      private final IrSeeker spec;
      private Vec3 los;
      private Object brightest;
      private boolean onFlare;
      private boolean seen;

      public Track(IrSeeker spec, Vec3 lineOfSight) {
         this.spec = spec;
         this.los = lineOfSight.normalized();
      }

      public IrSeeker spec() {
         return this.spec;
      }

      public Vec3 lineOfSight() {
         return this.los;
      }

      public Object brightest() {
         return this.brightest;
      }

      public boolean onFlare() {
         return this.onFlare;
      }

      public boolean seen() {
         return this.seen;
      }

      public IrSeeker.Look look(Vec3 position, Vec3 velocity, List<IrSeeker.Emitter> emitters) {
         double speed = velocity.length();
         Vec3 path = speed > 1.0E-6 ? velocity.multiply(1.0 / speed) : this.los;
         double total = 0.0;
         double x = 0.0;
         double y = 0.0;
         double z = 0.0;
         double vx = 0.0;
         double vy = 0.0;
         double vz = 0.0;
         double best = 0.0;
         Object bestTag = null;
         boolean bestFlare = false;

         for (IrSeeker.Emitter e : emitters) {
            double own = 0.0;

            for (HeatSource h : e.sources()) {
               Vec3 line = h.position().subtract(position);
               double r = line.length();
               if (!(r < 1.0E-6)) {
                  Vec3 dir = line.multiply(1.0 / r);
                  if (!(Homing.offAngle(this.los, dir) > this.spec.gate) && !(Homing.offAngle(path, dir) > this.spec.gimbal)) {
                     double s = h.signal(position) * (e.flare() ? this.spec.flareRejection : 1.0);
                     if (!(s <= 0.0)) {
                        total += s;
                        own += s;
                        x += s * h.position().x();
                        y += s * h.position().y();
                        z += s * h.position().z();
                     }
                  }
               }
            }

            if (own > 0.0) {
               Vec3 v = e.velocity() == null ? Vec3.ZERO : e.velocity();
               vx += own * v.x();
               vy += own * v.y();
               vz += own * v.z();
               if (own > best) {
                  best = own;
                  bestTag = e.tag();
                  bestFlare = e.flare();
               }
            }
         }

         if (total < this.spec.sensitivity) {
            this.seen = false;
            this.brightest = null;
            this.onFlare = false;
            this.los = path;
            return new IrSeeker.Look(null, null, total, null, false);
         } else {
            Vec3 aim = new Vec3(x / total, y / total, z / total);
            Vec3 to = aim.subtract(position);
            if (to.length() > 1.0E-6) {
               this.los = to.normalized();
            }

            this.seen = true;
            this.brightest = bestTag;
            this.onFlare = bestFlare;
            return new IrSeeker.Look(aim, new Vec3(vx / total, vy / total, vz / total), total, bestTag, bestFlare);
         }
      }
   }
}
