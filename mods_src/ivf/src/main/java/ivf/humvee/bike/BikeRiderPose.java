package ivf.humvee.bike;

import ivf.humvee.HumveeDriverPose;
import ivf.humvee.PitBikeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class BikeRiderPose {
   private static final Vec3 FIRST_PERSON_EYE = new Vec3(0.0, 0.86, -0.16);
   private static final double VIEW_BODY_BACK = 5.461333333333333;
   public static final double FIRST_PERSON_WAIST_TOP = 10.5;

   private BikeRiderPose() {
   }

   private static BikeRiderPose.Posture posture(double speed, double neck, double steering) {
      double t = Math.max(0.0, Math.min(1.0, Math.abs(speed) / 12.0));
      t = t * t * (3.0 - 2.0 * t);
      double pitch = 0.12 + 0.02 * t + 0.08 * steering * steering;
      double span = 10.6 - neck;
      return new BikeRiderPose.Posture(neck, -span * Math.tan(pitch), pitch, span / (12.0 * Math.cos(pitch)));
   }

   public static Vec3 eyeOffset() {
      return FIRST_PERSON_EYE;
   }

   public static double viewPitch(double lookPitch) {
      return BikeHeadLook.viewPitch(lookPitch);
   }

   public static HumveeDriverPose.Pose firstPerson(HumveeDriverPose.Pose pose) {
      return firstPerson(pose, Quat.axisAngle(Vec3.X, Math.toRadians(viewPitch(0.0))));
   }

   public static HumveeDriverPose.Pose firstPerson(HumveeDriverPose.Pose pose, Quat view) {
      Vec3 eye = PitBikeSpec.SEAT.add(eyeOffset());
      double hipY = 11.6;
      double pitch = 0.08;
      double span = hipY + pose.lift();
      return new HumveeDriverPose.Pose(
         pose.leftGrip(),
         pose.rightGrip(),
         viewArm(pose.leftGrip(), eye.add(view.rotate(new Vec3(0.45, -0.6, 0.2)))),
         viewArm(pose.rightGrip(), eye.add(view.rotate(new Vec3(-0.45, -0.6, 0.2)))),
         viewLeg(pose.leftLeg(), true, hipY),
         viewLeg(pose.rightLeg(), false, hipY),
         pose.lift(),
         5.461333333333333 - span * Math.tan(pitch),
         pitch,
         span / (12.0 * Math.cos(pitch))
      );
   }

   private static HumveeDriverPose.Bone viewLeg(HumveeDriverPose.Bone leg, boolean left, double hipY) {
      return HumveeDriverPose.solve(new Vec3(left ? 2.15 : -2.15, hipY, 5.461333333333333), leg.end(), new Vec3(left ? 0.35 : -0.35, 0.0, -6.0), 6.0, 6.0, null);
   }

   private static HumveeDriverPose.Bone viewArm(HumveeDriverPose.Grip grip, Vec3 shoulder) {
      Vec3 start = HumveeDriverPose.modelPoint(PitBikeSpec.SEAT, shoulder);
      Vec3 end = HumveeDriverPose.modelPoint(PitBikeSpec.SEAT, grip.point());
      Vec3 direction = end.subtract(start).normalized();
      Vec3 cross = Vec3.Y.cross(direction);
      Quat rotation = direction.y() < -0.999999 ? Quat.axisAngle(Vec3.X, Math.PI) : new Quat(cross.x(), cross.y(), cross.z(), 1.0 + direction.y());
      return new HumveeDriverPose.Bone(start, end.subtract(direction.multiply(5.0)), end, rotation, rotation, end.subtract(direction), rotation);
   }

   public static HumveeDriverPose.Pose sample(Quat fork, boolean slim) {
      return sample(fork, slim, 0.0);
   }

   public static HumveeDriverPose.Pose sample(Quat fork, boolean slim, double speed) {
      Vec3 pivot = PitBikeSpec.STEERING_PIVOT;
      HumveeDriverPose.Grip left = new HumveeDriverPose.Grip(pivot.add(fork.rotate(PitBikeSpec.GRIP_LEFT.subtract(pivot))), 0.0);
      Vec3 rightAt = new Vec3(-PitBikeSpec.GRIP_LEFT.x(), PitBikeSpec.GRIP_LEFT.y(), PitBikeSpec.GRIP_LEFT.z());
      HumveeDriverPose.Grip right = new HumveeDriverPose.Grip(pivot.add(fork.rotate(rightAt.subtract(pivot))), 0.0);
      double shoulder = slim ? 5.5 : 6.0;
      double steering = Math.min(1.0, 2.0 * Math.acos(Math.min(1.0, Math.abs(fork.w()))) / 0.6);
      BikeRiderPose.Posture p = posture(speed, -3.0, steering);
      double neck = p.neckY();
      double slope = Math.tan(p.pitch());
      double intercept = -10.6 * slope;

      for (HumveeDriverPose.Grip grip : new HumveeDriverPose.Grip[]{left, right}) {
         Vec3 target = HumveeDriverPose.modelPoint(PitBikeSpec.SEAT, grip.point());
         double dx = target.x() - (grip == left ? shoulder : -shoulder);
         double z = target.z() - intercept;
         double a = 1.0 + slope * slope;
         double b = -2.0 * (target.y() + slope * z);
         double c = target.y() * target.y() + z * z + dx * dx - 119.68359999999998;
         neck = Math.max(neck, (-b - Math.sqrt(Math.max(0.0, b * b - 4.0 * a * c))) / (2.0 * a));
      }

      p = posture(speed, neck, steering);
      HumveeDriverPose.Bone la = arm(new Vec3(shoulder, p.neckY(), p.z()), left, true);
      HumveeDriverPose.Bone ra = arm(new Vec3(-shoulder, p.neckY(), p.z()), right, false);
      Vec3 peg = PitBikeSpec.PEG_LEFT;
      HumveeDriverPose.Bone ll = HumveeDriverPose.solve(
         new Vec3(2.15, 10.6, 0.0), HumveeDriverPose.modelPoint(PitBikeSpec.SEAT, peg), new Vec3(0.15, 0.0, -6.0), 6.0, 6.0, null
      );
      HumveeDriverPose.Bone rl = HumveeDriverPose.solve(
         new Vec3(-2.15, 10.6, 0.0),
         HumveeDriverPose.modelPoint(PitBikeSpec.SEAT, new Vec3(-peg.x(), peg.y(), peg.z())),
         new Vec3(-0.15, 0.0, -6.0),
         6.0,
         6.0,
         null
      );
      return new HumveeDriverPose.Pose(left, right, la, ra, ll, rl, -p.neckY(), p.z(), p.pitch(), p.scale());
   }

   private static HumveeDriverPose.Bone arm(Vec3 start, HumveeDriverPose.Grip grip, boolean left) {
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(
         start, HumveeDriverPose.modelPoint(PitBikeSpec.SEAT, grip.point()), new Vec3(left ? 0.4 : -0.4, 1.0, 1.0), 6.0, 5.0, null
      );
      return new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.elbow().add(b.lower().rotate(Vec3.Y.multiply(4.0))), b.lower());
   }

   private record Posture(double neckY, double z, double pitch, double scale) {
   }
}
