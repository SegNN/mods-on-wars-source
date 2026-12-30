package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.Objects;
import java.util.UUID;

public final class HumveeCabinPose {
   public static final Vec3 LEVER_PIVOT = new Vec3(0.372085, 1.05625, 0.55604).multiply(1.0);
   public static final Vec3 LEVER_GRIP = new Vec3(0.372085, 1.24375, 0.55604).multiply(1.0);
   public static final Vec3 TRANSFER_PIVOT = new Vec3(0.24375, 1.0562162, 0.55625).multiply(1.0);
   public static final Vec3 TRANSFER_GRIP = new Vec3(0.24375, 1.2199662, 0.4875).multiply(1.0);
   public static final double SHIFT_SECONDS = 0.9;
   private static final double THROWN = 0.17;
   private static final double PRESSED = 0.09;
   private static final double ARM = 10.95;
   private static final double LEAN = 0.32;

   private HumveeCabinPose() {
   }

   public static RenderAssembly.LocalPose lever(HumveeCabinPose.State motion) {
      return lever(motion, HumveeCabinPose.Lever.GEAR);
   }

   public static RenderAssembly.LocalPose lever(HumveeCabinPose.State motion, HumveeCabinPose.Lever lever) {
      Vec3 pivot = lever == HumveeCabinPose.Lever.GEAR ? LEVER_PIVOT : TRANSFER_PIVOT;
      double stroke = motion.lever() == lever ? motion.stroke() : 0.0;
      double angle = lever == HumveeCabinPose.Lever.GEAR ? motion.selector() * 0.38 + stroke * 0.32 : -motion.range() * 0.5;
      Quat rotation = Quat.axisAngle(Vec3.X, angle);
      return new RenderAssembly.LocalPose(pivot.subtract(rotation.rotate(pivot)), rotation);
   }

   public static Vec3 leverGrip(HumveeCabinPose.State motion) {
      return leverGrip(motion, motion.lever());
   }

   public static Vec3 leverGrip(HumveeCabinPose.State motion, HumveeCabinPose.Lever lever) {
      RenderAssembly.LocalPose pose = lever(motion, lever);
      return pose.offset().add(pose.rotation().rotate(lever == HumveeCabinPose.Lever.GEAR ? LEVER_GRIP : TRANSFER_GRIP));
   }

   public static HumveeDriverPose.Pose firstPerson(HumveeDriverPose.Pose pose, Vec3 seat, Vec3 eye, Quat view) {
      return firstPerson(pose, seat, 0.0, eye, view);
   }

   public static HumveeDriverPose.Pose firstPerson(HumveeDriverPose.Pose pose, Vec3 seat, double facing, Vec3 eye, Quat view) {
      return new HumveeDriverPose.Pose(
         pose.leftGrip(),
         pose.rightGrip(),
         viewArm(seat, facing, pose.leftGrip(), eye.add(view.rotate(new Vec3(0.42, -0.56, 0.18)))),
         viewArm(seat, facing, pose.rightGrip(), eye.add(view.rotate(new Vec3(-0.42, -0.56, 0.18)))),
         pose.leftLeg(),
         pose.rightLeg(),
         pose.lift(),
         pose.torsoZ(),
         pose.torsoPitch(),
         pose.torsoScale(),
         pose.torsoX(),
         pose.torsoRoll()
      );
   }

   private static HumveeDriverPose.Bone viewArm(Vec3 seat, double facing, HumveeDriverPose.Grip grip, Vec3 shoulder) {
      Vec3 start = HumveeDriverPose.modelPoint(seat, facing, shoulder);
      Vec3 end = HumveeDriverPose.modelPoint(seat, facing, grip.point());
      Vec3 delta = end.subtract(start);
      Vec3 direction = delta.lengthSquared() > 1.0E-12 ? delta.normalized() : Vec3.Y;
      Vec3 cross = Vec3.Y.cross(direction);
      Quat rotation = direction.y() < -0.999999 ? Quat.axisAngle(Vec3.X, Math.PI) : new Quat(cross.x(), cross.y(), cross.z(), 1.0 + direction.y());
      return new HumveeDriverPose.Bone(start, end.subtract(direction.multiply(5.0)), end, rotation, rotation, end.subtract(direction), rotation);
   }

   public static HumveeDriverPose.Pose sample(
      Vec3 seat, boolean driver, boolean slim, HumveeDriverPose.Hands hands, HumveeCabinPose.State motion, int seatIndex
   ) {
      return sample(HumveeDriverPose.Wheel.HUMVEE, seat, 0.0, driver, slim, hands, motion, seatIndex);
   }

   public static HumveeDriverPose.Pose sample(
      HumveeDriverPose.Wheel wheel,
      Vec3 seat,
      double facing,
      boolean driver,
      boolean slim,
      HumveeDriverPose.Hands hands,
      HumveeCabinPose.State motion,
      int seatIndex
   ) {
      return sample(wheel, seat, facing, driver, slim, hands, motion, seatIndex, null);
   }

   public static HumveeDriverPose.Pose sample(
      HumveeDriverPose.Wheel wheel,
      Vec3 seat,
      double facing,
      boolean driver,
      boolean slim,
      HumveeDriverPose.Hands hands,
      HumveeCabinPose.State motion,
      int seatIndex,
      HumveeCabinPose.Reach reaching
   ) {
      return sample(wheel, seat, facing, driver, slim, hands, motion, seatIndex, reaching, null);
   }

   public static HumveeDriverPose.Pose sample(
      HumveeDriverPose.Wheel wheel,
      Vec3 seat,
      double facing,
      boolean driver,
      boolean slim,
      HumveeDriverPose.Hands hands,
      HumveeCabinPose.State motion,
      int seatIndex,
      HumveeCabinPose.Reach reaching,
      SeatFit fit
   ) {
      HumveeDriverPose.Pose base = HumveeDriverPose.sample(wheel, seat, driver, slim, hands, fit);
      double across = Math.sin(facing);
      double along = Math.cos(facing);
      double pitch = base.torsoPitch() + (motion.pitch() * along - motion.roll() * across) * (driver ? 0.7 : 1.0);
      double roll = (motion.roll() * along + motion.pitch() * across) * (driver ? 0.65 : 1.0);
      double height = 10.2 + motion.breath() * Math.cos(seatIndex * 0.9);
      Vec3 hip = base.leftLeg().start().add(base.rightLeg().start()).multiply(0.5);
      HumveeDriverPose.Grip left;
      HumveeDriverPose.Grip right;
      if (driver) {
         left = hands.left();
         if (wheel.lever()) {
            Vec3 rightAt = hands.right().point().lerp(leverGrip(motion), motion.reach());
            rightAt = rightAt.add(new Vec3(0.0, 0.035 * Math.sin(Math.PI * motion.reach()), 0.0));
            right = new HumveeDriverPose.Grip(rightAt, Math.max(hands.right().release(), motion.reach()));
         } else {
            right = hands.right();
         }
      } else {
         left = restGrip(seat, facing, base.leftLeg(), true);
         right = restGrip(seat, facing, base.rightLeg(), false);
      }

      double shoulder = slim ? 5.5 : 6.0;
      if (driver && wheel.lever()) {
         pitch = Math.max(pitch, reachPitch(seat, hip, height, roll, shoulder, left));
         pitch = Math.max(pitch, reachPitch(seat, hip, height, roll, -shoulder, right));
      } else if (driver) {
         double held = Math.max(reachPitch(seat, hip, height, roll, shoulder, left), reachPitch(seat, hip, height, roll, -shoulder, right));
         pitch = Math.max(pitch, Math.min(held, base.torsoPitch()));
      }

      if (reaching != null && reaching.amount() > 0.0) {
         HumveeDriverPose.Grip held = reaching.left() ? left : right;
         double amount = Math.min(1.0, reaching.amount());
         double lean = reachPitch(HumveeDriverPose.modelPoint(seat, facing, reaching.point()), hip, height, roll, reaching.left() ? shoulder : -shoulder);
         pitch += Math.max(0.0, Math.min(0.32, lean - pitch)) * amount;
         Quat turn = Quat.axisAngle(Vec3.Z, roll).multiply(Quat.axisAngle(Vec3.X, pitch));
         double tall = height / (Math.cos(pitch) * Math.cos(roll));
         Vec3 from = hip.subtract(turn.rotate(new Vec3(0.0, tall, 0.0))).add(turn.rotate(new Vec3(reaching.left() ? shoulder : -shoulder, 0.0, 0.0)));
         Vec3 to = HumveeDriverPose.modelPoint(seat, facing, held.point()).lerp(HumveeDriverPose.modelPoint(seat, facing, reaching.point()), amount);
         Vec3 arm = to.subtract(from);
         if (arm.length() > 10.95) {
            to = from.add(arm.normalized().multiply(10.95));
         }

         HumveeDriverPose.Grip grip = new HumveeDriverPose.Grip(HumveeDriverPose.vehiclePoint(seat, facing, to), Math.max(held.release(), amount));
         if (reaching.left()) {
            left = grip;
         } else {
            right = grip;
         }
      }

      double scale = height / (12.0 * Math.cos(pitch) * Math.cos(roll));
      Quat rotation = Quat.axisAngle(Vec3.Z, roll).multiply(Quat.axisAngle(Vec3.X, pitch));
      Vec3 neck = hip.subtract(rotation.rotate(new Vec3(0.0, 12.0 * scale, 0.0)));
      Vec3 leftShoulder = neck.add(rotation.rotate(new Vec3(shoulder, 0.0, 0.0)));
      Vec3 rightShoulder = neck.add(rotation.rotate(new Vec3(-shoulder, 0.0, 0.0)));
      double reach = driver && wheel.lever() ? motion.reach() : 0.0;
      double leftReach = reaching != null && reaching.left() ? reaching.amount() : 0.0;
      double rightReach = reaching != null && !reaching.left() ? Math.max(reach, reaching.amount()) : reach;
      return new HumveeDriverPose.Pose(
         left,
         right,
         arm(wheel, seat, facing, leftShoulder, left, true, driver ? 1.0 - leftReach : 0.0),
         arm(wheel, seat, facing, rightShoulder, right, false, driver ? 1.0 - rightReach : 0.0),
         base.leftLeg(),
         base.rightLeg(),
         -neck.y(),
         neck.z(),
         pitch,
         scale,
         neck.x(),
         roll
      );
   }

   private static double reachPitch(Vec3 seat, Vec3 hip, double height, double roll, double shoulder, HumveeDriverPose.Grip grip) {
      return reachPitch(HumveeDriverPose.modelPoint(seat, grip.point()), hip, height, roll, shoulder);
   }

   private static double reachPitch(Vec3 target, Vec3 hip, double height, double roll, double shoulder) {
      double dx = target.x() - (hip.x() + height * Math.tan(roll) + shoulder * Math.cos(roll));
      double dy = target.y() - (hip.y() - height + shoulder * Math.sin(roll));
      double forward = Math.sqrt(Math.max(0.0, 119.90249999999999 - dx * dx - dy * dy));
      return Math.atan((hip.z() - target.z() - forward) * Math.cos(roll) / height);
   }

   private static HumveeDriverPose.Grip restGrip(Vec3 seat, double facing, HumveeDriverPose.Bone leg, boolean left) {
      Vec3 point = leg.start().lerp(leg.elbow(), 0.35).add(new Vec3(left ? 0.5 : -0.5, -2.0, 0.0));
      return new HumveeDriverPose.Grip(HumveeDriverPose.vehiclePoint(seat, facing, point), 0.0);
   }

   private static HumveeDriverPose.Bone arm(
      HumveeDriverPose.Wheel steering, Vec3 seat, double facing, Vec3 shoulder, HumveeDriverPose.Grip grip, boolean left, double wheel
   ) {
      HumveeDriverPose.Bone bone = HumveeDriverPose.solve(
         shoulder, HumveeDriverPose.modelPoint(seat, facing, grip.point()), new Vec3(left ? 2.5 : -2.5, 7.0 + grip.release(), 2.4), 6.0, 5.0, null
      );
      Quat lower = bone.lower();
      if (wheel > 0.0) {
         Vec3 axis = steering.toward();
         Vec3 normal = lower.conjugate().rotate(new Vec3(axis.x(), -axis.y(), -axis.z()));
         lower = lower.multiply(Quat.axisAngle(Vec3.Y, Math.atan2(normal.x(), normal.z()) * 0.65 * wheel));
      }

      return new HumveeDriverPose.Bone(bone.start(), bone.elbow(), bone.end(), bone.upper(), lower, bone.elbow().add(lower.rotate(Vec3.Y.multiply(4.0))), lower);
   }

   private static double ease(double t) {
      t = clamp(t, 0.0, 1.0);
      return t * t * t * (10.0 + t * (-15.0 + 6.0 * t));
   }

   private static double clamp(double v, double min, double max) {
      return Math.max(min, Math.min(max, v));
   }

   public static enum Lever {
      GEAR,
      TRANSFER;
   }

   public static final class Motion {
      private Vec3 previousVelocity;
      private UUID driver;
      private boolean ready;
      private boolean reverse;
      private boolean lowRange;
      private int gear;
      private int direction = 1;
      private int queued;
      private HumveeCabinPose.Lever lever = HumveeCabinPose.Lever.GEAR;
      private HumveeCabinPose.Lever queuedLever = HumveeCabinPose.Lever.GEAR;
      private double time;
      private double elapsed = 0.9;
      private double pitch;
      private double roll;
      private double sway;
      private double selector;
      private double rangePosition;
      private final RiderInertia body = new RiderInertia();
      private HumveeCabinPose.State state = HumveeCabinPose.State.REST;

      public HumveeCabinPose.State update(
         Vec3 velocity, Vec3 angularVelocity, UUID occupant, int nextGear, boolean backwards, boolean low, boolean running, double dt
      ) {
         Objects.requireNonNull(velocity);
         Objects.requireNonNull(angularVelocity);
         if (Double.isFinite(dt) && !(dt < 0.0) && !(dt > 0.25)) {
            if (this.ready && Objects.equals(this.driver, occupant)) {
               if (occupant != null && (running || backwards != this.reverse) && (nextGear != this.gear || backwards != this.reverse)) {
                  this.request(HumveeCabinPose.Lever.GEAR, backwards != this.reverse ? 1 : (nextGear > this.gear ? 1 : -1));
               }

               if (occupant != null && low != this.lowRange) {
                  this.request(HumveeCabinPose.Lever.TRANSFER, low ? 1 : -1);
               }

               this.gear = nextGear;
               this.reverse = backwards;
               this.lowRange = low;
            } else {
               this.ready = true;
               this.driver = occupant;
               this.gear = nextGear;
               this.reverse = backwards;
               this.lowRange = low;
               this.elapsed = 0.9;
               this.queued = 0;
               this.previousVelocity = velocity;
               this.selector = backwards ? 1.0 : 0.0;
               this.rangePosition = low ? 1.0 : 0.0;
            }

            if (occupant == null) {
               this.elapsed = 0.9;
               this.queued = 0;
            }

            if (dt > 0.0) {
               Vec3 acceleration = this.previousVelocity == null ? Vec3.ZERO : velocity.subtract(this.previousVelocity).multiply(1.0 / dt);
               double targetPitch = HumveeCabinPose.clamp(-angularVelocity.x() * 0.012, -0.03, 0.03);
               double targetRoll = HumveeCabinPose.clamp(-acceleration.x() * 0.007 + angularVelocity.z() * 0.012, -0.045, 0.045);
               double follow = -Math.expm1(-dt / 0.18);
               double thrown = this.body.update(velocity.z(), dt);
               this.sway = this.sway + (targetPitch - this.sway) * follow;
               this.pitch = this.sway + thrown * (thrown > 0.0 ? 0.17 : 0.09);
               this.roll = this.roll + (targetRoll - this.roll) * follow;
               double selectorFollow = -Math.expm1(-dt / 0.1);
               boolean waitingGear = this.lever == HumveeCabinPose.Lever.GEAR && this.elapsed < 0.28
                  || this.queued != 0 && this.queuedLever == HumveeCabinPose.Lever.GEAR;
               boolean waitingRange = this.lever == HumveeCabinPose.Lever.TRANSFER && this.elapsed < 0.28
                  || this.queued != 0 && this.queuedLever == HumveeCabinPose.Lever.TRANSFER;
               if (occupant == null || !waitingGear) {
                  this.selector = this.selector + ((backwards ? 1 : 0) - this.selector) * selectorFollow;
               }

               if (occupant == null || !waitingRange) {
                  this.rangePosition = this.rangePosition + ((low ? 1 : 0) - this.rangePosition) * selectorFollow;
               }

               this.time += dt;
               this.elapsed = Math.min(0.9, this.elapsed + dt);
               if (this.elapsed >= 0.9 && this.queued != 0) {
                  this.direction = this.queued;
                  this.lever = this.queuedLever;
                  this.queued = 0;
                  this.elapsed = 0.0;
               }
            }

            this.previousVelocity = velocity;
            double reach = this.elapsed >= 0.9
               ? 0.0
               : (
                  this.elapsed < 0.28
                     ? HumveeCabinPose.ease(this.elapsed / 0.28)
                     : (this.elapsed < 0.5 ? 1.0 : 1.0 - HumveeCabinPose.ease((this.elapsed - 0.5) / 0.4))
               );
            double stroke = this.elapsed >= 0.3 && this.elapsed <= 0.49
               ? Math.sin(Math.PI * HumveeCabinPose.ease((this.elapsed - 0.3) / 0.19)) * this.direction
               : 0.0;
            return this.state = new HumveeCabinPose.State(
               this.pitch, this.roll, Math.sin(this.time * Math.PI * 0.52) * 0.055, reach, stroke, this.lever, this.selector, this.rangePosition
            );
         } else {
            throw new IllegalArgumentException("Cabin animation clock");
         }
      }

      private void request(HumveeCabinPose.Lever target, int nextDirection) {
         if (this.elapsed >= 0.9) {
            this.elapsed = 0.0;
            this.direction = nextDirection;
            this.lever = target;
         } else {
            this.queued = nextDirection;
            this.queuedLever = target;
         }
      }

      public HumveeCabinPose.State state() {
         return this.state;
      }
   }

   public record Reach(boolean left, Vec3 point, double amount) {
   }

   public record State(double pitch, double roll, double breath, double reach, double stroke, HumveeCabinPose.Lever lever, double selector, double range) {
      public static final HumveeCabinPose.State REST = new HumveeCabinPose.State(0.0, 0.0, 0.0, 0.0, 0.0);

      public State(double pitch, double roll, double breath, double reach, double stroke) {
         this(pitch, roll, breath, reach, stroke, HumveeCabinPose.Lever.GEAR, 0.0, 0.0);
      }
   }
}
