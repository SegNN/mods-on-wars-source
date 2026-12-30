package ivf.humvee;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Objects;
import java.util.function.Predicate;

public final class RiderCrashWatch {
   public static final double QUAD_IMPACT_DV = 5.5;
   public static final double QUAD_IMPACT_SPEED = 8.0;
   public static final double QUAD_IMPACT_SECONDS = 0.05;
   public static final double QUAD_HARD_DV = 9.0;
   public static final double QUAD_OBSTACLE_REACH = 0.8;
   public static final double QUAD_OVERTURNED_UP = 0.5;
   public static final double QUAD_UPRIGHT_UP = 0.7;
   public static final double QUAD_OVERTURNED_SECONDS = 0.25;
   public static final double QUAD_MOVING_SPEED = 1.5;
   public static final double QUAD_MOVING_SPIN = 1.5;
   public static final double QUAD_MOVING_MEMORY = 1.0;
   public static final double CAR_FRONTAL_DV = 10.0;
   public static final double CAR_FRONTAL_SPEED = 17.0;
   public static final double CAR_FRONTAL_SECONDS = 0.1;
   public static final double COOLDOWN_SECONDS = 1.0;
   public static final double CLIMB_GRACE_SECONDS = 0.3;
   private static final double TELEPORT = 0.5;
   private final PhysicsWorld world;
   private final BodyHandle chassis;
   private final RiderCrashWatch.Mode mode;
   private final double dt;
   private final int window;
   private final double[] vx;
   private final double[] vy;
   private final double[] vz;
   private final double[] hx;
   private final double[] hz;
   private int size;
   private int next;
   private Vec3 lastPosition;
   private Vec3 lastVelocity;
   private double grace;
   private double cooldown;
   private double overturnSeconds;
   private double sinceMoving = Double.POSITIVE_INFINITY;
   private double recentSpeed;
   private double recentAge;
   private Vec3 recentVelocity = Vec3.ZERO;
   private boolean overturnReported;
   private RiderCrash pending;
   private final Predicate<Vec3> obstacle;

   public RiderCrashWatch(PhysicsWorld world, BodyHandle chassis, HumveeVariant variant) {
      this(world, chassis, variant, null);
   }

   public RiderCrashWatch(PhysicsWorld world, BodyHandle chassis, HumveeVariant variant, Predicate<Vec3> obstacle) {
      this.obstacle = obstacle;
      this.world = Objects.requireNonNull(world);
      this.chassis = Objects.requireNonNull(chassis);
      this.mode = variant == HumveeVariant.QUAD ? RiderCrashWatch.Mode.QUAD : (variant.bike() ? RiderCrashWatch.Mode.NONE : RiderCrashWatch.Mode.CAR);
      this.dt = world.config().fixedStep();
      this.window = Math.max(2, (int)Math.round((this.mode == RiderCrashWatch.Mode.QUAD ? 0.05 : 0.1) / this.dt));
      this.vx = new double[this.window];
      this.vy = new double[this.window];
      this.vz = new double[this.window];
      this.hx = new double[this.window];
      this.hz = new double[this.window];
   }

   public RiderCrash take() {
      RiderCrash c = this.pending;
      this.pending = null;
      return c;
   }

   public void observe(boolean suppressed) {
      if (this.mode != RiderCrashWatch.Mode.NONE) {
         if (this.cooldown > 0.0) {
            this.cooldown = this.cooldown - this.dt;
         }

         BodyState s = this.world.state(this.chassis);
         Vec3 p = s.position();
         Vec3 v = s.linearVelocity();
         boolean teleported = this.lastPosition != null && p.subtract(this.lastPosition.add(this.lastVelocity.multiply(this.dt))).length() > 0.5;
         this.lastPosition = p;
         this.lastVelocity = v;
         if (!suppressed && !this.world.frozen(this.chassis) && !teleported) {
            Vec3 f = s.rotation().rotate(Vec3.Z);
            Vec3 up = s.rotation().rotate(Vec3.Y);
            double flat = Math.hypot(f.x(), f.z());
            if (this.grace > 0.0) {
               this.grace = this.grace - this.dt;
            } else if (this.cooldown <= 0.0 && this.size > 0) {
               RiderCrash crash = this.mode == RiderCrashWatch.Mode.QUAD ? this.quadImpact(v) : this.carFrontal(v);
               if (crash != null) {
                  this.report(crash);
               }
            }

            if (this.mode == RiderCrashWatch.Mode.QUAD) {
               this.overturn(v, s.angularVelocity().length(), up.y());
            }

            this.vx[this.next] = v.x();
            this.vy[this.next] = v.y();
            this.vz[this.next] = v.z();
            if (flat > 0.2) {
               this.hx[this.next] = f.x() / flat;
               this.hz[this.next] = f.z() / flat;
            } else {
               this.hx[this.next] = 0.0;
               this.hz[this.next] = 0.0;
            }

            this.next = (this.next + 1) % this.window;
            this.size = Math.min(this.window, this.size + 1);
         } else {
            this.size = 0;
            this.grace = 0.3;
            this.overturnSeconds = 0.0;
            this.recentSpeed = 0.0;
            this.recentAge = 0.0;
            this.recentVelocity = Vec3.ZERO;
         }
      }
   }

   private void report(RiderCrash crash) {
      this.pending = crash;
      this.cooldown = 1.0;
   }

   private RiderCrash quadImpact(Vec3 v) {
      RiderCrash worst = null;

      for (int k = 0; k < this.size; k++) {
         int i = (this.next - 1 - k + this.window) % this.window;
         double speed = Math.hypot(this.vx[i], this.vz[i]);
         if (!(speed < 8.0)) {
            double lost = ((this.vx[i] - v.x()) * this.vx[i] + (this.vz[i] - v.z()) * this.vz[i]) / speed;
            if (lost >= 5.5 && (worst == null || lost > worst.deltaV())) {
               worst = new RiderCrash(RiderCrash.Kind.QUAD_IMPACT, speed, lost, new Vec3(this.vx[i], this.vy[i], this.vz[i]));
            }
         }
      }

      return worst != null && worst.deltaV() < 9.0 && this.obstacle != null && !this.obstacle.test(worst.velocityBefore()) ? null : worst;
   }

   private RiderCrash carFrontal(Vec3 v) {
      RiderCrash worst = null;

      for (int k = 0; k < this.size; k++) {
         int i = (this.next - 1 - k + this.window) % this.window;
         if (this.hx[i] != 0.0 || this.hz[i] != 0.0) {
            double speed = this.vx[i] * this.hx[i] + this.vz[i] * this.hz[i];
            if (!(speed < 17.0)) {
               double lost = (this.vx[i] - v.x()) * this.hx[i] + (this.vz[i] - v.z()) * this.hz[i];
               if (lost >= 10.0 && (worst == null || lost > worst.deltaV())) {
                  worst = new RiderCrash(RiderCrash.Kind.CAR_FRONTAL, speed, lost, new Vec3(this.vx[i], this.vy[i], this.vz[i]));
               }
            }
         }
      }

      return worst;
   }

   private void overturn(Vec3 v, double spin, double upY) {
      double horizontal = Math.hypot(v.x(), v.z());
      this.sinceMoving = !(v.length() >= 1.5) && !(spin >= 1.5) ? this.sinceMoving + this.dt : 0.0;
      this.recentAge = this.recentAge + this.dt;
      if (horizontal >= this.recentSpeed || this.recentAge > 1.0) {
         this.recentSpeed = horizontal;
         this.recentAge = 0.0;
         this.recentVelocity = v;
      }

      if (upY > 0.7) {
         this.overturnSeconds = 0.0;
         this.overturnReported = false;
      } else if (upY >= 0.5) {
         this.overturnSeconds = 0.0;
      } else {
         this.overturnSeconds = this.overturnSeconds + this.dt;
         if (!this.overturnReported && !(this.overturnSeconds < 0.25) && !(this.sinceMoving > this.overturnSeconds + 1.0) && !(this.cooldown > 0.0)) {
            this.overturnReported = true;
            this.report(new RiderCrash(RiderCrash.Kind.QUAD_OVERTURNED, this.recentSpeed, Math.max(0.0, this.recentSpeed - horizontal), this.recentVelocity));
         }
      }
   }

   private static enum Mode {
      QUAD,
      CAR,
      NONE;
   }
}
