package ivf.aircraft.damage;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class Tumble {
   private static final double GRAVITY = 9.81;
   private static final double AIR = 1.225;
   private static final double BOUNCE = 0.16;
   private static final double FRICTION = 0.6;
   private static final double VAULT = 4.0;
   private static final double FASTEST = 9.0;
   private static final double HOP = 4.0;
   private static final double STEP = 1.05;
   private static final int STEPS = 5;
   private static final double MOVED = 0.03;
   private static final double TURNED = 0.99976;
   private static final double STILL = 0.5;
   private final double mass;
   private final double drag;
   private final double hx;
   private final double hy;
   private final double hz;
   private final double ix;
   private final double iy;
   private final double iz;
   private double x;
   private double y;
   private double z;
   private double vx;
   private double vy;
   private double vz;
   private double wx;
   private double wy;
   private double wz;
   private double qx;
   private double qy;
   private double qz;
   private double qw = 1.0;
   private double still;
   private double ox;
   private double oy;
   private double oz;
   private double ou;
   private double ov;
   private double ow;
   private double os;
   private double r00;
   private double r01;
   private double r02;
   private double r10;
   private double r11;
   private double r12;
   private double r20;
   private double r21;
   private double r22;
   private boolean asleep;
   private boolean touching;
   private final double[] top = new double[3];

   public Tumble(double mass, Vec3 half, double drag) {
      if (mass > 0.0 && half.x() > 0.0 && half.y() > 0.0 && half.z() > 0.0 && drag >= 0.0) {
         this.mass = mass;
         this.drag = drag;
         this.hx = half.x();
         this.hy = half.y();
         this.hz = half.z();
         this.ix = 3.0 / (mass * (this.hy * this.hy + this.hz * this.hz));
         this.iy = 3.0 / (mass * (this.hx * this.hx + this.hz * this.hz));
         this.iz = 3.0 / (mass * (this.hx * this.hx + this.hy * this.hy));
      } else {
         throw new IllegalArgumentException("Tumble");
      }
   }

   public void place(Vec3 center, Quat rotation, Vec3 velocity, Vec3 spin) {
      this.x = center.x();
      this.y = center.y();
      this.z = center.z();
      this.vx = velocity.x();
      this.vy = velocity.y();
      this.vz = velocity.z();
      this.wx = spin.x();
      this.wy = spin.y();
      this.wz = spin.z();
      this.qx = rotation.x();
      this.qy = rotation.y();
      this.qz = rotation.z();
      this.qw = rotation.w();
      this.still = 0.0;
      this.mark();
      this.asleep = false;
      this.matrix();
   }

   public Vec3 position() {
      return new Vec3(this.x, this.y, this.z);
   }

   public Vec3 velocity() {
      return new Vec3(this.vx, this.vy, this.vz);
   }

   public Vec3 spin() {
      return new Vec3(this.wx, this.wy, this.wz);
   }

   public Quat rotation() {
      return new Quat(this.qx, this.qy, this.qz, this.qw);
   }

   public boolean asleep() {
      return this.asleep;
   }

   public boolean touching() {
      return this.touching;
   }

   public void slow(double k) {
      double f = 1.0 - Math.max(0.0, Math.min(1.0, k));
      this.vx *= f;
      this.vy *= f;
      this.vz *= f;
      this.wx *= f;
      this.wy *= f;
      this.wz *= f;
   }

   public void sleep() {
      this.asleep = true;
      this.vx = this.vy = this.vz = this.wx = this.wy = this.wz = 0.0;
   }

   public void wake() {
      this.asleep = false;
      this.still = 0.0;
      this.mark();
   }

   private void mark() {
      this.ox = this.x;
      this.oy = this.y;
      this.oz = this.z;
      this.ou = this.qx;
      this.ov = this.qy;
      this.ow = this.qz;
      this.os = this.qw;
   }

   public double reach() {
      return Math.abs(this.r10) * this.hx + Math.abs(this.r11) * this.hy + Math.abs(this.r12) * this.hz;
   }

   public boolean supported(Tumble.Ground ground, double gap) {
      double low = this.y - this.reach() - gap;
      if (!Double.isNaN(ground.top(this.x, this.z, this.y + 0.1, low))) {
         return true;
      } else {
         int longest = this.hx >= this.hy && this.hx >= this.hz ? 0 : (this.hy >= this.hz ? 1 : 2);
         double l = (longest == 0 ? this.hx : (longest == 1 ? this.hy : this.hz)) * 0.85;
         double ax = (longest == 0 ? this.r00 : (longest == 1 ? this.r01 : this.r02)) * l;
         double ay = (longest == 0 ? this.r10 : (longest == 1 ? this.r11 : this.r12)) * l;
         double az = (longest == 0 ? this.r20 : (longest == 1 ? this.r21 : this.r22)) * l;
         return !Double.isNaN(ground.top(this.x + ax, this.z + az, this.y + ay + 0.1, low))
            || !Double.isNaN(ground.top(this.x - ax, this.z - az, this.y - ay + 0.1, low));
      }
   }

   public void tick(double dt, Tumble.Ground ground) {
      if (!this.asleep) {
         double reach = this.reach();
         double down = reach + 0.3 + Math.max(0.0, -this.vy) * dt + 9.81 * dt * dt;
         int longest = this.hx >= this.hy && this.hx >= this.hz ? 0 : (this.hy >= this.hz ? 1 : 2);
         double l = longest == 0 ? this.hx : (longest == 1 ? this.hy : this.hz);
         double ax = (longest == 0 ? this.r00 : (longest == 1 ? this.r01 : this.r02)) * l * 0.85;
         double ay = (longest == 0 ? this.r10 : (longest == 1 ? this.r11 : this.r12)) * l * 0.85;
         double az = (longest == 0 ? this.r20 : (longest == 1 ? this.r21 : this.r22)) * l * 0.85;
         double mx = this.x + this.vx * dt * 0.5;
         double mz = this.z + this.vz * dt * 0.5;
         this.top[1] = ground.top(mx, mz, this.y + 0.6, this.y - down);
         if (this.top[1] == Double.POSITIVE_INFINITY) {
            this.top[1] = this.y - reach + 0.06;
         }

         boolean lengthy = l > 1.0;
         this.top[0] = lengthy ? ground.top(mx - ax, mz - az, this.y - ay + 0.6, this.y - down - 0.6) : this.top[1];
         this.top[2] = lengthy ? ground.top(mx + ax, mz + az, this.y + ay + 0.6, this.y - down - 0.6) : this.top[1];
         if (this.top[0] == Double.POSITIVE_INFINITY) {
            this.top[0] = this.top[1];
         }

         if (this.top[2] == Double.POSITIVE_INFINITY) {
            this.top[2] = this.top[1];
         }

         double along = Math.hypot(this.vx, this.vz);
         if (along > 0.5) {
            double ahead = along * dt + Math.min(0.5, Math.min(this.hx, Math.min(this.hy, this.hz)) + 0.15);
            Tumble.Wall wall = ground.wall(this.x, this.y + 0.05, this.z, this.vx / along * ahead, this.vz / along * ahead);
            if (wall != null && along > 4.0 && ground.wall(this.x, this.y + 1.05 + 0.1, this.z, this.vx / along * ahead, this.vz / along * ahead) == null) {
               this.y++;
               this.vy = Math.max(this.vy, 2.5);
               this.vx *= 0.65;
               this.vz *= 0.65;
               this.wx = this.wx + 0.25 * this.vz;
               this.wz = this.wz - 0.25 * this.vx;
            } else if (wall != null) {
               double into = this.vx * wall.nx() + this.vz * wall.nz();
               if (into < 0.0) {
                  double j = -1.16 * into;
                  this.vx = this.vx + j * wall.nx();
                  this.vz = this.vz + j * wall.nz();
                  this.vx *= 0.8;
                  this.vz *= 0.8;
                  this.wy = this.wy + (wall.nx() * this.vz - wall.nz() * this.vx) * 0.15;
               }
            }
         }

         this.touching = false;
         double h = dt / 5.0;

         for (int i = 0; i < 5; i++) {
            this.step(h, longest);
         }

         if (!this.touching) {
            this.still = 0.0;
            this.mark();
         } else if (!((this.still += dt) < 0.5)) {
            if ((this.x - this.ox) * (this.x - this.ox) + (this.y - this.oy) * (this.y - this.oy) + (this.z - this.oz) * (this.z - this.oz) < 9.0E-4
               && Math.abs(this.qx * this.ou + this.qy * this.ov + this.qz * this.ow + this.qw * this.os) > 0.99976) {
               this.sleep();
            } else {
               this.still = 0.0;
               this.mark();
            }
         }
      }
   }

   private void step(double dt, int longest) {
      double v = Math.sqrt(this.vx * this.vx + this.vy * this.vy + this.vz * this.vz);
      double k = 1.0 / (1.0 + 0.6125 * this.drag / this.mass * v * dt);
      this.vy -= 9.81 * dt;
      this.vx *= k;
      this.vy *= k;
      this.vz *= k;
      double w = 1.0 / (1.0 + 0.15 * dt * (1.0 + Math.min(20.0, this.drag / this.mass * 200.0)));
      this.wx *= w;
      this.wy *= w;
      this.wz *= w;
      boolean contact = false;
      double lift = 0.0;

      for (int n = 0; n < 16; n++) {
         int c = n & 7;
         double cx = (c & 1) == 0 ? -this.hx : this.hx;
         double cy = (c & 2) == 0 ? -this.hy : this.hy;
         double cz = (c & 4) == 0 ? -this.hz : this.hz;
         double at = longest == 0 ? cx : (longest == 1 ? cy : cz);
         double ground = this.top[at < 0.0 ? 0 : 2];
         if (ground != ground) {
            ground = this.top[1];
         }

         if (ground == ground) {
            double rx = this.r00 * cx + this.r01 * cy + this.r02 * cz;
            double ry = this.r10 * cx + this.r11 * cy + this.r12 * cz;
            double rz = this.r20 * cx + this.r21 * cy + this.r22 * cz;
            double depth = ground - (this.y + ry);
            if (!(depth <= 0.0)) {
               contact = true;
               lift = Math.max(lift, depth);
               double ux = this.vx + this.wy * rz - this.wz * ry;
               double uy = this.vy + this.wz * rx - this.wx * rz;
               double uz = this.vz + this.wx * ry - this.wy * rx;
               if (!(uy >= 0.0)) {
                  double jn = -(1.0 + (uy < -1.2 ? 0.16 : 0.0)) * uy / (1.0 / this.mass + this.turned(-rz, 0.0, rx));
                  this.push(0.0, jn, 0.0, rx, ry, rz);
                  double slide = Math.hypot(ux, uz);
                  if (!(slide < 1.0E-4)) {
                     double tx = ux / slide;
                     double tz = uz / slide;
                     double jt = Math.min(0.6 * jn, slide / (1.0 / this.mass + this.turned(ry * tz, rz * tx - rx * tz, -ry * tx)));
                     this.push(-jt * tx, 0.0, -jt * tz, rx, ry, rz);
                  }
               }
            }
         }
      }

      if (contact) {
         this.touching = true;
         double s = Math.hypot(this.vx, this.vz);
         double p = 1.0 / (1.0 + 0.07142857142857142 * s * dt);
         this.vx *= p;
         this.vz *= p;
         double settle = 1.0 - Math.min(0.5, 2.5 * dt);
         this.wx *= settle;
         this.wy *= settle;
         this.wz *= settle;
         if (this.vy > 4.0) {
            this.vy = 4.0;
         }

         double spin = this.wx * this.wx + this.wy * this.wy + this.wz * this.wz;
         if (spin > 81.0) {
            double f = 9.0 / Math.sqrt(spin);
            this.wx *= f;
            this.wy *= f;
            this.wz *= f;
         }

         if (lift > 0.004) {
            this.y = this.y + Math.min(lift - 0.004, 0.004 + 0.25 * lift);
         }
      }

      this.x = this.x + this.vx * dt;
      this.y = this.y + this.vy * dt;
      this.z = this.z + this.vz * dt;
      double a = 0.5 * dt;
      double nx = this.qx + a * (this.wx * this.qw + this.wy * this.qz - this.wz * this.qy);
      double ny = this.qy + a * (this.wy * this.qw + this.wz * this.qx - this.wx * this.qz);
      double nz = this.qz + a * (this.wz * this.qw + this.wx * this.qy - this.wy * this.qx);
      double nw = this.qw - a * (this.wx * this.qx + this.wy * this.qy + this.wz * this.qz);
      double n = 1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz + nw * nw);
      this.qx = nx * n;
      this.qy = ny * n;
      this.qz = nz * n;
      this.qw = nw * n;
      this.matrix();
   }

   private double turned(double cx, double cy, double cz) {
      double a = this.r00 * cx + this.r10 * cy + this.r20 * cz;
      double b = this.r01 * cx + this.r11 * cy + this.r21 * cz;
      double c = this.r02 * cx + this.r12 * cy + this.r22 * cz;
      return this.ix * a * a + this.iy * b * b + this.iz * c * c;
   }

   private void push(double jx, double jy, double jz, double rx, double ry, double rz) {
      this.vx = this.vx + jx / this.mass;
      this.vy = this.vy + jy / this.mass;
      this.vz = this.vz + jz / this.mass;
      double cx = ry * jz - rz * jy;
      double cy = rz * jx - rx * jz;
      double cz = rx * jy - ry * jx;
      double a = this.ix * (this.r00 * cx + this.r10 * cy + this.r20 * cz);
      double b = this.iy * (this.r01 * cx + this.r11 * cy + this.r21 * cz);
      double c = this.iz * (this.r02 * cx + this.r12 * cy + this.r22 * cz);
      this.wx = this.wx + (this.r00 * a + this.r01 * b + this.r02 * c);
      this.wy = this.wy + (this.r10 * a + this.r11 * b + this.r12 * c);
      this.wz = this.wz + (this.r20 * a + this.r21 * b + this.r22 * c);
   }

   private void matrix() {
      this.r00 = 1.0 - 2.0 * (this.qy * this.qy + this.qz * this.qz);
      this.r01 = 2.0 * (this.qx * this.qy - this.qz * this.qw);
      this.r02 = 2.0 * (this.qx * this.qz + this.qy * this.qw);
      this.r10 = 2.0 * (this.qx * this.qy + this.qz * this.qw);
      this.r11 = 1.0 - 2.0 * (this.qx * this.qx + this.qz * this.qz);
      this.r12 = 2.0 * (this.qy * this.qz - this.qx * this.qw);
      this.r20 = 2.0 * (this.qx * this.qz - this.qy * this.qw);
      this.r21 = 2.0 * (this.qy * this.qz + this.qx * this.qw);
      this.r22 = 1.0 - 2.0 * (this.qx * this.qx + this.qy * this.qy);
   }

   public interface Ground {
      double top(double var1, double var3, double var5, double var7);

      Tumble.Wall wall(double var1, double var3, double var5, double var7, double var9);
   }

   public record Wall(double share, double nx, double nz) {
   }
}
