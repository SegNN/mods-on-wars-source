package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class HumveeDriverPose {
   public static final double PLAYER_SCALE = 0.9375;
   public static final double PIXEL = 0.05859375;
   public static final double GRIP_RADIUS = 0.215;
   private static final double SEAT_DROP = 1.4;
   private static final double HIP_Z = -1.0;
   public static final double TORSO_Z = 2.0;
   public static final double TORSO_PITCH = -Math.atan2(3.0, 10.2);
   public static final double TORSO_SCALE = Math.hypot(3.0, 10.2) / 12.0;
   private static final double FREE_HIP_Z = -3.8;
   private static final double FREE_TORSO_Z = -0.8;
   private static final double FREE_FOOT_Z = -12.4;

   private static double ease(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return t * t * t * (10.0 + t * (-15.0 + 6.0 * t));
   }

   private static HumveeDriverPose.Grip grip(HumveeDriverPose.Wheel wheel, boolean left, double phase, double release) {
      Vec3 radial = Quat.axisAngle(wheel.axis(), phase).rotate(wheel.radial(left));
      return new HumveeDriverPose.Grip(
         wheel.pivot().add(radial.multiply(wheel.radius() + 0.018 * release)).add(wheel.toward().multiply(0.018 + 0.055 * release)), release
      );
   }

   public static Vec3 modelPoint(Vec3 seat, Vec3 point) {
      return modelPoint(seat, 0.0, point);
   }

   public static Vec3 vehiclePoint(Vec3 seat, Vec3 point) {
      return vehiclePoint(seat, 0.0, point);
   }

   public static Vec3 modelPoint(Vec3 seat, double facing, Vec3 point) {
      Vec3 foot = seat.add(new Vec3(0.0, -0.75, 0.0));
      Vec3 d = point.subtract(foot);
      double s = Math.sin(facing);
      double c = Math.cos(facing);
      return new Vec3((d.x() * c + d.z() * s) / 0.05859375, (foot.y() + 1.4071874999999998 - point.y()) / 0.05859375, -(-d.x() * s + d.z() * c) / 0.05859375);
   }

   public static Vec3 vehiclePoint(Vec3 seat, double facing, Vec3 point) {
      Vec3 foot = seat.add(new Vec3(0.0, -0.75, 0.0));
      double s = Math.sin(facing);
      double c = Math.cos(facing);
      double x = point.x() * 0.05859375;
      double f = -point.z() * 0.05859375;
      return foot.add(new Vec3(x * c - f * s, 1.4071874999999998 - point.y() * 0.05859375, x * s + f * c));
   }

   public static HumveeDriverPose.Bone solve(Vec3 start, Vec3 target, Vec3 pole, double a, double b, Vec3 palmNormal) {
      Vec3 delta = target.subtract(start);
      double distance = Math.max(1.0E-6, Math.min(a + b - 0.001, delta.length()));
      Vec3 direction = delta.normalized();
      double along = (a * a - b * b + distance * distance) / (2.0 * distance);
      double height = Math.sqrt(Math.max(0.0, a * a - along * along));
      Vec3 bend = pole.subtract(direction.multiply(pole.dot(direction)));
      if (bend.length() < 1.0E-6) {
         bend = Vec3.X.subtract(direction.multiply(direction.x()));
      }

      Vec3 elbow = start.add(direction.multiply(along)).add(bend.normalized().multiply(height));
      Vec3 end = start.add(direction.multiply(distance));
      Quat upper = align(elbow.subtract(start));
      Quat lower = align(end.subtract(elbow));
      if (palmNormal != null) {
         Vec3 n = lower.conjugate().rotate(palmNormal);
         if (Math.hypot(n.x(), n.z()) > 1.0E-5) {
            lower = lower.multiply(Quat.axisAngle(Vec3.Y, Math.atan2(n.x(), n.z())));
         }
      }

      return new HumveeDriverPose.Bone(start, elbow, end, upper, lower, end, lower);
   }

   private static Quat align(Vec3 v) {
      Vec3 d = v.normalized();
      if (d.y() < -0.999999) {
         return Quat.axisAngle(Vec3.X, Math.PI);
      } else {
         Vec3 c = Vec3.Y.cross(d);
         return new Quat(c.x(), c.y(), c.z(), 1.0 + d.y());
      }
   }

   private static HumveeDriverPose.Bone arm(HumveeDriverPose.Wheel wheel, Vec3 seat, boolean left, boolean slim, HumveeDriverPose.Grip grip, double lift) {
      double side = left ? 1.0 : -1.0;
      Vec3 start = new Vec3(side * (slim ? 5.5 : 6.0), -lift, wheel.calibrated() ? 2.0 : -0.8);
      Vec3 palm = modelPoint(seat, grip.point());
      Vec3 pole = new Vec3(side * 2.5, 7.0 + grip.release(), 2.4);
      HumveeDriverPose.Bone bones = solve(start, palm, pole, 6.0, 5.0, null);
      Quat lower = bones.lower();
      Vec3 n = lower.conjugate().rotate(wheel.palmNormal());
      lower = lower.multiply(Quat.axisAngle(Vec3.Y, Math.atan2(n.x(), n.z()) * 0.65));
      Vec3 wrist = bones.elbow().add(lower.rotate(Vec3.Y.multiply(4.0)));
      return new HumveeDriverPose.Bone(start, bones.elbow(), bones.end(), bones.upper(), lower, wrist, lower);
   }

   public static HumveeDriverPose.Pose sample(Vec3 seat, boolean driver, boolean slim, HumveeDriverPose.Hands hands) {
      return sample(HumveeDriverPose.Wheel.HUMVEE, seat, driver, slim, hands);
   }

   public static HumveeDriverPose.Pose sample(HumveeDriverPose.Wheel wheel, Vec3 seat, boolean driver, boolean slim, HumveeDriverPose.Hands hands) {
      return sample(wheel, seat, driver, slim, hands, null);
   }

   public static HumveeDriverPose.Pose sample(HumveeDriverPose.Wheel wheel, Vec3 seat, boolean driver, boolean slim, HumveeDriverPose.Hands hands, SeatFit fit) {
      HumveeDriverPose.Grip left = hands.left();
      HumveeDriverPose.Grip right = hands.right();
      if (!wheel.calibrated()) {
         double foot = fit == null ? 15.5 : 10.2 + fit.down() / 0.05859375;
         double ahead = fit == null ? -12.4 : -3.8 - fit.ahead() / 0.05859375;
         HumveeDriverPose.Bone leftArm = driver
            ? arm(wheel, seat, true, slim, left, 0.0)
            : solve(new Vec3(6.0, 0.0, -0.8), new Vec3(4.0, 10.0, -3.0), new Vec3(2.0, 7.0, 2.0), 6.0, 5.0, null);
         HumveeDriverPose.Bone rightArm = driver
            ? arm(wheel, seat, false, slim, right, 0.0)
            : solve(new Vec3(-6.0, 0.0, -0.8), new Vec3(-4.0, 10.0, -3.0), new Vec3(-2.0, 7.0, 2.0), 6.0, 5.0, null);
         HumveeDriverPose.Bone leftLeg = solve(new Vec3(2.15, 10.2, -3.8), new Vec3(3.25, foot, ahead), new Vec3(0.2, -0.2, -1.0), 6.0, 6.0, null);
         HumveeDriverPose.Bone rightLeg = solve(new Vec3(-2.15, 10.2, -3.8), new Vec3(-3.25, foot, ahead), new Vec3(-0.2, -0.2, -1.0), 6.0, 6.0, null);
         return new HumveeDriverPose.Pose(left, right, leftArm, rightArm, leftLeg, rightLeg, 0.0, -0.8, fit == null ? TORSO_PITCH : -fit.recline(), TORSO_SCALE);
      } else {
         double seatDifference = (wheel.seatReference() - seat.y()) / 0.05859375;
         double lift = seatDifference - 1.4;
         HumveeDriverPose.Bone leftArm = driver
            ? arm(wheel, seat, true, slim, left, lift)
            : solve(new Vec3(6.0, -lift, 2.0), new Vec3(4.0, 10.0 - lift, -3.0), new Vec3(2.0, 7.0, 2.0), 6.0, 5.0, null);
         HumveeDriverPose.Bone rightArm = driver
            ? arm(wheel, seat, false, slim, right, lift)
            : solve(new Vec3(-6.0, -lift, 2.0), new Vec3(-4.0, 10.0 - lift, -3.0), new Vec3(-2.0, 7.0, 2.0), 6.0, 5.0, null);
         HumveeDriverPose.Bone leftLeg = solve(
            new Vec3(2.15, 10.2 - lift, -1.0), new Vec3(3.25, 15.5 - seatDifference, -11.3), new Vec3(0.2, -0.2, -1.0), 6.0, 6.0, null
         );
         HumveeDriverPose.Bone rightLeg = solve(
            new Vec3(-2.15, 10.2 - lift, -1.0), new Vec3(-3.25, 15.5 - seatDifference, -11.3), new Vec3(-0.2, -0.2, -1.0), 6.0, 6.0, null
         );
         return new HumveeDriverPose.Pose(left, right, leftArm, rightArm, leftLeg, rightLeg, lift);
      }
   }

   private HumveeDriverPose() {
   }

   public record Bone(Vec3 start, Vec3 elbow, Vec3 end, Quat upper, Quat lower, Vec3 wrist, Quat hand) {
   }

   public record Grip(Vec3 point, double release) {
   }

   public record Hands(HumveeDriverPose.Grip left, HumveeDriverPose.Grip right) {
   }

   public static final class Motion {
      private static final double LIMIT = Math.toRadians(55.0);
      private static final double CATCH = Math.toRadians(32.0);
      private boolean ready;
      private double angle;
      private double elapsed;
      private double duration;
      private double from;
      private double startWheel;
      private double catchPhase;
      private double still;
      private final double[] phase = new double[]{0.0, 0.0};
      private int returning = -1;
      private final HumveeDriverPose.Wheel wheel;
      private HumveeDriverPose.Hands hands;

      public Motion() {
         this(HumveeDriverPose.Wheel.HUMVEE);
      }

      public Motion(HumveeDriverPose.Wheel wheel) {
         this.wheel = wheel;
         this.hands = new HumveeDriverPose.Hands(HumveeDriverPose.grip(wheel, true, 0.0, 0.0), HumveeDriverPose.grip(wheel, false, 0.0, 0.0));
      }

      public HumveeDriverPose.Hands update(double next, double dt) {
         if (Double.isFinite(next) && Double.isFinite(dt) && !(dt < 0.0)) {
            if (!this.ready) {
               this.ready = true;
               this.angle = next;
               return this.hands;
            } else if (dt < 1.0E-6) {
               return this.hands;
            } else {
               double delta = next - this.angle;
               int steps = Math.max(1, (int)Math.ceil(dt * 120.0));
               double step = dt / steps;
               double velocity = delta / dt;

               for (int n = 0; n < steps; n++) {
                  this.angle += delta / steps;
                  this.still = Math.abs(velocity) < 0.025 ? this.still + step : 0.0;

                  for (int i = 0; i < 2; i++) {
                     if (i != this.returning) {
                        this.phase[i] = this.phase[i] + delta / steps;
                     }
                  }

                  if (this.returning >= 0) {
                     if (this.still > 0.0) {
                        this.catchPhase = this.catchPhase * Math.exp(-step / 0.035);
                     }

                     this.elapsed += step;
                     double t = Math.min(1.0, this.elapsed / this.duration);
                     double s = HumveeDriverPose.ease(t);
                     this.phase[this.returning] = (this.from + this.angle - this.startWheel) * (1.0 - s)
                        + this.catchPhase * s
                        + velocity * this.duration * t * t * (t - 1.0);
                     if (t >= 1.0) {
                        this.returning = -1;
                        this.elapsed = 0.0;
                     }
                  }

                  if (this.returning < 0 && Math.abs(velocity) > 0.025) {
                     double sign = Math.signum(velocity);
                     double a = this.phase[0] * sign;
                     double b = this.phase[1] * sign;
                     boolean initial = Math.abs(a - b) < Math.toRadians(20.0) && Math.max(a, b) > Math.toRadians(8.0);
                     int lead = a > b ? 0 : 1;
                     if (initial && Math.abs(a - b) < 1.0E-6) {
                        lead = sign > 0.0 ? 1 : 0;
                     }

                     if (initial || Math.max(a, b) > Math.toRadians(34.0)) {
                        this.returning = lead;
                        this.from = this.phase[lead];
                        this.startWheel = this.angle;
                        this.catchPhase = -sign * CATCH;
                        this.elapsed = 0.0;
                        double room = LIMIT - sign * this.phase[1 - lead] - Math.toRadians(5.0);
                        this.duration = Math.max(0.06, Math.min(0.24, room / Math.max(0.2, Math.abs(velocity))));
                     }
                  }

                  if (this.returning < 0 && this.still > 0.06 && Math.max(Math.abs(this.phase[0]), Math.abs(this.phase[1])) > 0.14) {
                     this.returning = Math.abs(this.phase[0]) > Math.abs(this.phase[1]) ? 0 : 1;
                     this.from = this.phase[this.returning];
                     this.startWheel = this.angle;
                     this.catchPhase = 0.0;
                     this.elapsed = 0.0;
                     this.duration = 0.22;
                  }
               }

               this.angle = next;
               double lift = this.returning < 0 ? 0.0 : Math.pow(Math.sin(Math.PI * Math.min(1.0, this.elapsed / this.duration)), 2.0);
               this.hands = new HumveeDriverPose.Hands(
                  HumveeDriverPose.grip(this.wheel, true, this.phase[0], this.returning == 0 ? lift : 0.0),
                  HumveeDriverPose.grip(this.wheel, false, this.phase[1], this.returning == 1 ? lift : 0.0)
               );
               return this.hands;
            }
         } else {
            throw new IllegalArgumentException("Driver animation clock");
         }
      }
   }

   public record Pose(
      HumveeDriverPose.Grip leftGrip,
      HumveeDriverPose.Grip rightGrip,
      HumveeDriverPose.Bone leftArm,
      HumveeDriverPose.Bone rightArm,
      HumveeDriverPose.Bone leftLeg,
      HumveeDriverPose.Bone rightLeg,
      double lift,
      double torsoZ,
      double torsoPitch,
      double torsoScale,
      double torsoX,
      double torsoRoll
   ) {
      public Pose(
         HumveeDriverPose.Grip leftGrip,
         HumveeDriverPose.Grip rightGrip,
         HumveeDriverPose.Bone leftArm,
         HumveeDriverPose.Bone rightArm,
         HumveeDriverPose.Bone leftLeg,
         HumveeDriverPose.Bone rightLeg,
         double lift,
         double torsoZ,
         double torsoPitch,
         double torsoScale
      ) {
         this(leftGrip, rightGrip, leftArm, rightArm, leftLeg, rightLeg, lift, torsoZ, torsoPitch, torsoScale, 0.0, 0.0);
      }

      public Pose(
         HumveeDriverPose.Grip leftGrip,
         HumveeDriverPose.Grip rightGrip,
         HumveeDriverPose.Bone leftArm,
         HumveeDriverPose.Bone rightArm,
         HumveeDriverPose.Bone leftLeg,
         HumveeDriverPose.Bone rightLeg,
         double lift
      ) {
         this(leftGrip, rightGrip, leftArm, rightArm, leftLeg, rightLeg, lift, 2.0, HumveeDriverPose.TORSO_PITCH, HumveeDriverPose.TORSO_SCALE);
      }
   }

   public record Wheel(Vec3 pivot, Vec3 axis, Vec3 toward, double radius, boolean lever, double seatReference) {
      public static final HumveeDriverPose.Wheel HUMVEE = new HumveeDriverPose.Wheel(
         HumveeSteeringVisual.PIVOT, HumveeSteeringVisual.AXIS, HumveeSteeringVisual.AXIS, 0.215, true, HumveeSpec.SEATS.get(0).y()
      );

      public static HumveeDriverPose.Wheel of(HumveeSteeringVisual.Spec spec, double radius, Vec3 driverSeat) {
         Vec3 toward = spec.axis().dot(driverSeat.subtract(spec.pivot())) < 0.0 ? spec.axis().multiply(-1.0) : spec.axis();
         return new HumveeDriverPose.Wheel(spec.pivot(), spec.axis(), toward, radius, false, Double.NaN);
      }

      Vec3 radial(boolean left) {
         Vec3 x = Vec3.X.subtract(this.axis.multiply(Vec3.X.dot(this.axis)));
         return (x.length() < 1.0E-6 ? Vec3.Y : x.normalized()).multiply(left ? 1.0 : -1.0);
      }

      Vec3 palmNormal() {
         return new Vec3(this.toward.x(), -this.toward.y(), -this.toward.z());
      }

      boolean calibrated() {
         return !Double.isNaN(this.seatReference);
      }
   }
}
