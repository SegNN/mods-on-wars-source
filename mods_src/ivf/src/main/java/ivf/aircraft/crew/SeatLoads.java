package ivf.aircraft.crew;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class SeatLoads {
   public static final double PULSE = 0.05;
   public static final double CRUSH = 0.25;
   public static final double G0 = 9.80665;
   private final Vec3 seat;
   private final Vec3 spine;
   private final Vec3 chest;
   private final Vec3 across;
   private final int size;
   private final double[] vx;
   private final double[] vy;
   private final double[] vz;
   private final double[] t;
   private int count;
   private int next;
   private double gzSum;
   private double gxSum;
   private double steps;
   private double peakX;
   private double peakY;
   private double peakZ;
   private double peakMagnitude;
   private double peakDeltaV;
   private double lastGz = 1.0;
   private double lastGx;

   public SeatLoads(Vec3 seat, double fixedStep) {
      this(seat, Vec3.Y, Vec3.Z, fixedStep);
   }

   public SeatLoads(Vec3 seat, Vec3 spine, Vec3 chest, double fixedStep) {
      if (!(Math.abs(spine.length() - 1.0) > 1.0E-6) && !(Math.abs(chest.length() - 1.0) > 1.0E-6) && !(Math.abs(spine.dot(chest)) > 1.0E-6)) {
         this.seat = seat;
         this.spine = spine;
         this.chest = chest;
         this.across = spine.cross(chest);
         this.size = (int)Math.ceil(0.25 / fixedStep) + 2;
         this.vx = new double[this.size];
         this.vy = new double[this.size];
         this.vz = new double[this.size];
         this.t = new double[this.size];
      } else {
         throw new IllegalArgumentException("seat axes " + spine + " " + chest);
      }
   }

   public void observe(BodyState fuselage, double time, Vec3 gravity) {
      Vec3 point = fuselage.worldPoint(this.seat);
      Vec3 v = fuselage.pointVelocity(point);
      this.observe(v, fuselage.rotation(), time, gravity);
   }

   public void observe(Vec3 seatVelocity, Quat rotation, double time, Vec3 gravity) {
      if (this.count > 0) {
         int last = (this.next - 1 + this.size) % this.size;
         double dt = time - this.t[last];
         if (Math.abs(dt) <= 1.0E-9
            && Math.abs(this.vx[last] - seatVelocity.x()) + Math.abs(this.vy[last] - seatVelocity.y()) + Math.abs(this.vz[last] - seatVelocity.z()) < 1.0E-6) {
            return;
         }

         if (!(dt > 1.0E-9) || dt > 0.1) {
            this.count = 0;
         }
      }

      this.vx[this.next] = seatVelocity.x();
      this.vy[this.next] = seatVelocity.y();
      this.vz[this.next] = seatVelocity.z();
      this.t[this.next] = time;
      int now = this.next;
      this.next = (this.next + 1) % this.size;
      this.count = Math.min(this.size, this.count + 1);
      if (this.count >= 2) {
         Quat inverse = rotation.conjugate();
         int prev = (now - 1 + this.size) % this.size;
         double dtx = this.t[now] - this.t[prev];
         Vec3 step = inverse.rotate(
            new Vec3(
               (this.vx[now] - this.vx[prev]) / dtx - gravity.x(),
               (this.vy[now] - this.vy[prev]) / dtx - gravity.y(),
               (this.vz[now] - this.vz[prev]) / dtx - gravity.z()
            )
         );
         this.lastGz = step.dot(this.spine) / 9.80665;
         this.lastGx = step.dot(this.chest) / 9.80665;
         this.gzSum = this.gzSum + this.lastGz;
         this.gxSum = this.gxSum + this.lastGx;
         this.steps++;

         for (int k = 1; k < this.count; k++) {
            int i = (now - k + this.size) % this.size;
            double span = this.t[now] - this.t[i];
            if (span > 0.250000001) {
               break;
            }

            double dx = this.vx[now] - this.vx[i];
            double dy = this.vy[now] - this.vy[i];
            double dz = this.vz[now] - this.vz[i];
            this.peakDeltaV = Math.max(this.peakDeltaV, Math.sqrt(dx * dx + dy * dy + dz * dz));
            if (span >= 0.049999999 && span < 0.05 + 0.5 * dtx + 1.0E-9) {
               Vec3 mean = inverse.rotate(new Vec3(dx / span - gravity.x(), dy / span - gravity.y(), dz / span - gravity.z())).multiply(0.10197162129779283);
               double m = mean.length();
               if (m > this.peakMagnitude) {
                  this.peakMagnitude = m;
                  this.peakX = mean.dot(this.across);
                  this.peakY = mean.dot(this.spine);
                  this.peakZ = mean.dot(this.chest);
               }
            }
         }
      }
   }

   public SeatLoads.Sample take() {
      SeatLoads.Sample s = new SeatLoads.Sample(
         this.steps > 0.0 ? this.gzSum / this.steps : this.lastGz,
         this.steps > 0.0 ? this.gxSum / this.steps : this.lastGx,
         this.peakX,
         this.peakY,
         this.peakZ,
         this.peakDeltaV,
         this.count >= 2
      );
      this.gzSum = this.gxSum = 0.0;
      this.steps = 0.0;
      this.peakX = this.peakY = this.peakZ = this.peakMagnitude = 0.0;
      this.peakDeltaV = 0.0;
      return s;
   }

   public void reset() {
      this.count = 0;
      this.gzSum = this.gxSum = 0.0;
      this.steps = 0.0;
      this.peakX = this.peakY = this.peakZ = this.peakMagnitude = 0.0;
      this.peakDeltaV = 0.0;
      this.lastGz = 1.0;
      this.lastGx = 0.0;
   }

   public record Sample(double gz, double gx, double pulseX, double pulseY, double pulseZ, double deltaV, boolean valid) {
      public double pulse() {
         return Math.sqrt(this.pulseX * this.pulseX + this.pulseY * this.pulseY + this.pulseZ * this.pulseZ);
      }
   }
}
