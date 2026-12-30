package ivf.humvee.bike;

import ivf.humvee.HumveeDriverPose;
import ivf.humvee.PitBikeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class BikePassengerPose {
   private static final double HIP_Y = 10.6;
   private static final Vec3 EYE = new Vec3(0.0, 0.86, 0.04);

   private BikePassengerPose() {
   }

   public static Vec3 eyeOffset() {
      return EYE;
   }

   public static HumveeDriverPose.Pose sample(HumveeDriverPose.Pose driverPose, boolean slim, double holdAmount) {
      if (!Double.isFinite(holdAmount)) {
         throw new IllegalArgumentException("Passenger hold amount");
      } else {
         double t = driverPose == null ? 0.0 : Math.max(0.0, Math.min(1.0, holdAmount));
         t = t * t * (3.0 - 2.0 * t);
         double neckY = -1.0;
         double pitch = 0.025 + 0.255 * t;
         double span = 10.6 - neckY;
         double torsoZ = -span * Math.tan(pitch);
         double scale = span / (12.0 * Math.cos(pitch));
         double shoulder = slim ? 5.5 : 6.0;
         HumveeDriverPose.Grip left = grip(driverPose, true, t);
         HumveeDriverPose.Grip right = grip(driverPose, false, t);
         return new HumveeDriverPose.Pose(
            left,
            right,
            arm(new Vec3(shoulder, neckY, torsoZ), left, true),
            arm(new Vec3(-shoulder, neckY, torsoZ), right, false),
            leg(true),
            leg(false),
            -neckY,
            torsoZ,
            pitch,
            scale
         );
      }
   }

   public static HumveeDriverPose.Pose firstPerson(HumveeDriverPose.Pose pose) {
      return pose;
   }

   public static HumveeDriverPose.Pose firstPerson(HumveeDriverPose.Pose pose, Quat view) {
      return firstPerson(pose);
   }

   public static Vec3 driverWaist(HumveeDriverPose.Pose driverPose, boolean left) {
      double side = left ? 1.0 : -1.0;
      Vec3 local = Quat.axisAngle(Vec3.X, driverPose.torsoPitch()).rotate(new Vec3(side * 4.1, 9.2 * driverPose.torsoScale(), 1.6));
      return HumveeDriverPose.vehiclePoint(PitBikeSpec.SEAT, local.add(new Vec3(0.0, -driverPose.lift(), driverPose.torsoZ())));
   }

   private static HumveeDriverPose.Grip grip(HumveeDriverPose.Pose driverPose, boolean left, double hold) {
      Vec3 rest = HumveeDriverPose.vehiclePoint(PitBikeSpec.PASSENGER_SEAT, new Vec3(left ? 4.25 : -4.25, 9.3, -2.5));
      Vec3 target = driverPose == null ? rest : rest.lerp(driverWaist(driverPose, left), hold);
      return new HumveeDriverPose.Grip(target, 1.0 - hold);
   }

   private static HumveeDriverPose.Bone leg(boolean left) {
      Vec3 peg = PitBikeSpec.PASSENGER_PEG_LEFT;
      Vec3 target = left ? peg : new Vec3(-peg.x(), peg.y(), peg.z());
      return HumveeDriverPose.solve(
         new Vec3(left ? 2.15 : -2.15, 10.6, 0.0),
         HumveeDriverPose.modelPoint(PitBikeSpec.PASSENGER_SEAT, target),
         new Vec3(left ? 0.35 : -0.35, 0.0, -6.0),
         6.0,
         6.0,
         null
      );
   }

   private static HumveeDriverPose.Bone arm(Vec3 shoulder, HumveeDriverPose.Grip grip, boolean left) {
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(
         shoulder, HumveeDriverPose.modelPoint(PitBikeSpec.PASSENGER_SEAT, grip.point()), new Vec3(left ? 1.2 : -1.2, 1.0, 1.2), 6.0, 5.0, null
      );
      return new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.elbow().add(b.lower().rotate(Vec3.Y.multiply(4.0))), b.lower());
   }
}
