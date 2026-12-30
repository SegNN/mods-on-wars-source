package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Objects;

public final class ImpactWatch {
   public static final double HIT_DV = 2.5;
   public static final double HIT_FULL = 16.0;
   public static final double HIT_SECONDS = 0.1;
   public static final double HIT_COOLDOWN = 0.3;
   public static final double LANDING_SINK = 3.5;
   public static final double LANDING_RISE = 3.0;
   public static final double LANDING_FULL = 14.0;
   public static final double LANDING_SECONDS = 0.25;
   public static final double LANDING_COOLDOWN = 0.5;
   public static final double SCRAPE_SPEED = 3.0;
   public static final double SCRAPE_DECEL = 8.0;
   public static final double SCRAPE_SECONDS = 0.1;
   public static final double SCRAPE_SUSTAIN = 0.1;
   public static final double SCRAPE_INTERVAL = 0.2;
   public static final double GRACE_SECONDS = 0.3;
   public static final double ARM_SECONDS = 0.05;
   // A spring-loaded chassis can still be dropping rapidly 50 ms into compression.
   // Preserve the entry speed until it settles, without waiting through the rebound.
   private static final double COMPRESSION_SECONDS = 0.185;
   private static final double SETTLED_VY = -0.65;
   private static final double TELEPORT = 0.5;
   private static final double QUIET = 0.3;
   private final double dt;
   private final int hitWindow;
   private final int landingWindow;
   private final int scrapeWindow;
   private final int capacity;
   private final double[] vx;
   private final double[] vy;
   private final double[] vz;
   private final Vec3 centre;
   private final Vec3 half;
   private final ImpactWatch.Reach reach;
   private int size;
   private int next;
   private int quiet;
   private boolean placed;
   private double lastX;
   private double lastY;
   private double lastZ;
   private double lastVx;
   private double lastVy;
   private double lastVz;
   private double grace;
   private double settle;
   private double scrapeTime;
   private double scrapeCooldown;
   private double rubTime;
   private Vec3 rub;
   private ImpactWatch.Kind armedKind;
   private double armedStrength;
   private double armedDv;
   private double armedSpeed;
   private double armedDx;
   private double armedDy;
   private double armedDz;
   private double armedTime;
   private double entryVy;
   private ImpactWatch.Impact pending;

   public ImpactWatch(double dt, Vec3 boxMin, Vec3 boxMax) {
      this(dt, boxMin, boxMax, null);
   }

   public ImpactWatch(double dt, Vec3 boxMin, Vec3 boxMax, ImpactWatch.Reach reach) {
      this.reach = reach;
      if (dt > 0.0 && Double.isFinite(dt)) {
         this.dt = dt;
         this.hitWindow = Math.max(2, (int)Math.round(0.1 / dt));
         this.landingWindow = Math.max(this.hitWindow, (int)Math.round(0.25 / dt));
         this.scrapeWindow = Math.max(2, (int)Math.round(0.1 / dt));
         this.capacity = Math.max(this.landingWindow, this.scrapeWindow);
         this.vx = new double[this.capacity];
         this.vy = new double[this.capacity];
         this.vz = new double[this.capacity];
         this.centre = boxMin.add(boxMax).multiply(0.5);
         this.half = new Vec3(
            Math.max(0.3, (boxMax.x() - boxMin.x()) / 2.0), Math.max(0.3, (boxMax.y() - boxMin.y()) / 2.0), Math.max(0.3, (boxMax.z() - boxMin.z()) / 2.0)
         );
      } else {
         throw new IllegalArgumentException("Impact watch step");
      }
   }

   public ImpactWatch.Impact take() {
      ImpactWatch.Impact i = this.pending;
      this.pending = null;
      return i;
   }

   public void observe(Vec3 position, Quat rotation, Vec3 velocity, boolean suppressed, boolean frozen, boolean braking) {
      if (this.settle > 0.0) {
         this.settle = this.settle - this.dt;
      }

      if (this.scrapeCooldown > 0.0) {
         this.scrapeCooldown = this.scrapeCooldown - this.dt;
      }

      double px = position.x();
      double py = position.y();
      double pz = position.z();
      double vxn = velocity.x();
      double vyn = velocity.y();
      double vzn = velocity.z();
      boolean teleported = this.placed
         && Math.abs(px - this.lastX - this.lastVx * this.dt)
               + Math.abs(py - this.lastY - this.lastVy * this.dt)
               + Math.abs(pz - this.lastZ - this.lastVz * this.dt)
            > 0.5;
      this.placed = true;
      this.lastX = px;
      this.lastY = py;
      this.lastZ = pz;
      this.lastVx = vxn;
      this.lastVy = vyn;
      this.lastVz = vzn;
      if (!suppressed && !frozen && !teleported) {
         boolean calm = Math.abs(vxn) < 0.3 && Math.abs(vyn) < 0.3 && Math.abs(vzn) < 0.3;
         this.quiet = calm ? Math.min(this.capacity, this.quiet + 1) : 0;
         if (this.grace > 0.0) {
            this.grace = this.grace - this.dt;
         } else if (this.size >= 2 && this.quiet < this.capacity) {
            ImpactWatch.Impact found = this.detect(position, rotation, vxn, vyn, vzn, braking);
            if (found != null) {
               this.pending = found;
            }
         }

         this.vx[this.next] = vxn;
         this.vy[this.next] = vyn;
         this.vz[this.next] = vzn;
         this.next = (this.next + 1) % this.capacity;
         this.size = Math.min(this.capacity, this.size + 1);
      } else {
         this.size = 0;
         this.quiet = 0;
         this.scrapeTime = this.rubTime = 0.0;
         this.armedKind = null;
         this.grace = 0.3;
      }
   }

   private ImpactWatch.Impact detect(Vec3 position, Quat rotation, double nx, double ny, double nz, boolean braking) {
      double bestSq = 0.0;
      double bestDx = 0.0;
      double bestDz = 0.0;
      double bestSpeed = 0.0;
      double minVy = Double.POSITIVE_INFINITY;
      int count = Math.min(this.size, this.landingWindow);

      for (int k = 0; k < count; k++) {
         int i = (this.next - 1 - k + this.capacity) % this.capacity;
         if (this.vy[i] < minVy) {
            minVy = this.vy[i];
         }

         if (k < this.hitWindow) {
            double dx = this.vx[i] - nx;
            double dz = this.vz[i] - nz;
            double d = dx * dx + dz * dz;
            // A drive impulse can be just as large as a wall impact. Only arm on loss
            // along the previous direction of travel, including rebounds and deflections.
            if (d > bestSq && dx * this.vx[i] + dz * this.vz[i] > 0.0) {
               bestSq = d;
               bestDx = dx;
               bestDz = dz;
               bestSpeed = Math.hypot(this.vx[i], this.vz[i]);
            }
         }
      }

      if (this.settle <= 0.0) {
         double hitDv = Math.sqrt(bestSq);
         if (this.armedKind == ImpactWatch.Kind.LANDING) minVy = Math.min(minVy, this.entryVy);
         double rise = ny - minVy;
         double hit = hitDv >= 2.5 ? Math.min(1.0, hitDv / 16.0) : 0.0;
         double landing = -minVy >= 3.5 && rise >= 3.0 ? Math.min(1.0, rise / 14.0) : 0.0;
         if (hit > 0.0 && hit >= landing) {
            this.arm(ImpactWatch.Kind.HIT, hit, hitDv, bestSpeed, bestDx / hitDv, 0.0, bestDz / hitDv);
         } else if (landing > 0.0) {
            this.arm(ImpactWatch.Kind.LANDING, landing, rise, Math.hypot(nx, nz), 0.0, -1.0, 0.0);
            this.entryVy = minVy;
         } else if (this.armedKind == null) {
            return this.scrape(position, rotation, nx, nz, braking);
         }

         double hold = this.armedKind == ImpactWatch.Kind.LANDING && ny < SETTLED_VY ? COMPRESSION_SECONDS : ARM_SECONDS;
         if (this.armedKind == null || this.armedTime + 1.0e-8 < hold && (hit != 0.0 || landing != 0.0)) return null;
         return this.release(position, rotation);
      } else {
         return this.scrape(position, rotation, nx, nz, braking);
      }
   }

   private void arm(ImpactWatch.Kind kind, double strength, double dv, double speed, double dx, double dy, double dz) {
      if (this.armedKind == null) {
         this.armedTime = 0.0;
      } else {
         this.armedTime = this.armedTime + this.dt;
      }

      if (this.armedKind == null || strength > this.armedStrength) {
         this.armedKind = kind;
         this.armedStrength = strength;
         this.armedDv = dv;
         this.armedSpeed = speed;
         this.armedDx = dx;
         this.armedDy = dy;
         this.armedDz = dz;
      }
   }

   private ImpactWatch.Impact release(Vec3 position, Quat rotation) {
      Vec3 direction = new Vec3(this.armedDx, this.armedDy, this.armedDz);
      ImpactWatch.Kind kind = this.armedKind;
      this.armedKind = null;
      this.settle = kind == ImpactWatch.Kind.HIT ? 0.3 : 0.5;
      this.size = 0;
      this.scrapeTime = 0.0;
      return new ImpactWatch.Impact(kind, this.armedStrength, this.armedDv, this.armedSpeed, this.surface(position, rotation, direction), direction);
   }

   public void rub(Vec3 wall) {
      this.rub = wall;
   }

   private ImpactWatch.Impact scrape(Vec3 position, Quat rotation, double nx, double nz, boolean braking) {
      ImpactWatch.Impact slowed = this.slowed(position, rotation, nx, nz, braking);
      double speed = Math.hypot(nx, nz);
      if (this.rub != null && !(speed < 3.0)) {
         this.rubTime = this.rubTime + this.dt;
         if (slowed == null && !(this.rubTime < 0.1) && !(this.scrapeCooldown > 0.0)) {
            this.scrapeCooldown = 0.2;
            this.rubTime = 0.05;
            return new ImpactWatch.Impact(
               ImpactWatch.Kind.SCRAPE, Math.min(1.0, 0.15 + speed / 30.0), 0.0, speed, this.surface(position, rotation, this.rub), this.rub
            );
         } else {
            return slowed;
         }
      } else {
         this.rubTime = Math.max(0.0, this.rubTime - this.dt * 2.0);
         return slowed;
      }
   }

   private ImpactWatch.Impact slowed(Vec3 position, Quat rotation, double nx, double nz, boolean braking) {
      if (!braking && this.size >= this.scrapeWindow) {
         int i = (this.next - this.scrapeWindow + this.capacity) % this.capacity;
         double s0 = Math.hypot(this.vx[i], this.vz[i]);
         if (!(s0 < 3.0) && !(Math.hypot(nx, nz) < 1.7999999999999998)) {
            double dx = this.vx[i] - nx;
            double dz = this.vz[i] - nz;
            double along = (dx * this.vx[i] + dz * this.vz[i]) / s0;
            double decel = along / (this.scrapeWindow * this.dt);
            if (decel < 8.0) {
               this.scrapeTime = Math.max(0.0, this.scrapeTime - this.dt * 2.0);
               return null;
            } else {
               this.scrapeTime = this.scrapeTime + this.dt;
               if (!(this.scrapeTime < 0.1) && !(this.scrapeCooldown > 0.0)) {
                  this.scrapeCooldown = 0.2;
                  this.scrapeTime = 0.05;
                  double len = Math.hypot(dx, dz);
                  Vec3 dir = len > 1.0E-6 ? new Vec3(dx / len, 0.0, dz / len) : new Vec3(this.vx[i] / s0, 0.0, this.vz[i] / s0);
                  return new ImpactWatch.Impact(ImpactWatch.Kind.SCRAPE, Math.min(1.0, 0.15 + s0 / 30.0), along, s0, this.surface(position, rotation, dir), dir);
               } else {
                  return null;
               }
            }
         } else {
            this.scrapeTime = Math.max(0.0, this.scrapeTime - this.dt * 2.0);
            return null;
         }
      } else {
         this.scrapeTime = Math.max(0.0, this.scrapeTime - this.dt * 2.0);
         return null;
      }
   }

   private Vec3 surface(Vec3 position, Quat rotation, Vec3 direction) {
      double lift = direction.y() == 0.0 ? Math.max(0.4, Math.min(0.9, this.centre.y())) : 0.0;
      if (this.reach != null) {
         double r = this.reach.along(direction);
         if (Double.isFinite(r) && r > 0.0 && r < 20.0) {
            return position.add(direction.multiply(r)).add(new Vec3(0.0, lift, 0.0));
         }
      }

      Vec3 local = rotation.conjugate().rotate(direction);
      double ex = local.x() / this.half.x();
      double ey = local.y() / this.half.y();
      double ez = local.z() / this.half.z();
      double n = Math.sqrt(ex * ex + ey * ey + ez * ez);
      double reach = n > 1.0E-9 ? 1.0 / n : 0.0;
      return position.add(rotation.rotate(this.centre.add(local.multiply(reach))));
   }

   public record Impact(ImpactWatch.Kind kind, double strength, double deltaV, double speed, Vec3 point, Vec3 direction) {
      public Impact(ImpactWatch.Kind kind, double strength, double deltaV, double speed, Vec3 point, Vec3 direction) {
         Objects.requireNonNull(kind);
         Objects.requireNonNull(point);
         Objects.requireNonNull(direction);
         this.kind = kind;
         this.strength = strength;
         this.deltaV = deltaV;
         this.speed = speed;
         this.point = point;
         this.direction = direction;
      }
   }

   public static enum Kind {
      HIT,
      LANDING,
      SCRAPE;
   }

   public interface Reach {
      double along(Vec3 var1);
   }
}
