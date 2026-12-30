package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class QuadRiderPose {
   private static final double HIP_Y = 10.6;
   public static final Vec3 FOOT_FROM_SEAT = new Vec3(0.27, -0.47, 0.2);
   private static final double TORSO = 13.6;
   private static final double REACH = 10.9;
   private static final double MAX_PITCH = 1.05;

   private QuadRiderPose() {
   }

   private static QuadRiderPose.Posture posture(double pitch, double torso) {
      return new QuadRiderPose.Posture(10.6 - torso * Math.cos(pitch), -torso * Math.sin(pitch), pitch, torso / 12.0);
   }

   private static boolean reaches(Vec3 seat, QuadRiderPose.Posture p, double shoulder, HumveeDriverPose.Grip left, HumveeDriverPose.Grip right) {
      Vec3 l = HumveeDriverPose.modelPoint(seat, left.point()).subtract(new Vec3(shoulder, p.neckY(), p.z()));
      Vec3 r = HumveeDriverPose.modelPoint(seat, right.point()).subtract(new Vec3(-shoulder, p.neckY(), p.z()));
      return l.length() <= 10.9 && r.length() <= 10.9;
   }

   public static HumveeDriverPose.Pose sample(Vec3 seat, QuadRiderPose.Bars bars, double angle, boolean slim, double speed, double steering01) {
      HumveeDriverPose.Grip left = bars.grip(true, angle);
      HumveeDriverPose.Grip right = bars.grip(false, angle);
      double shoulder = slim ? 5.5 : 6.0;
      double t = Math.max(0.0, Math.min(1.0, Math.abs(speed) / 12.0));
      t = t * t * (3.0 - 2.0 * t);
      double steering = Math.min(1.0, Math.abs(steering01));
      double pitch = 0.14 + 0.02 * t + 0.06 * steering * steering;

      QuadRiderPose.Posture p;
      for (p = posture(pitch, 13.6); !reaches(seat, p, shoulder, left, right) && pitch < 1.05; p = posture(pitch, 13.6)) {
         pitch += 0.01;
      }

      for (double torso = 13.6; !reaches(seat, p, shoulder, left, right) && torso > 10.0; torso -= 0.2) {
         p = posture(pitch, torso);
      }

      HumveeDriverPose.Bone la = arm(seat, new Vec3(shoulder, p.neckY(), p.z()), left, true);
      HumveeDriverPose.Bone ra = arm(seat, new Vec3(-shoulder, p.neckY(), p.z()), right, false);
      Vec3 footLeft = seat.add(FOOT_FROM_SEAT);
      Vec3 footRight = seat.add(new Vec3(-FOOT_FROM_SEAT.x(), FOOT_FROM_SEAT.y(), FOOT_FROM_SEAT.z()));
      HumveeDriverPose.Bone ll = HumveeDriverPose.solve(
         new Vec3(2.15, 10.6, 0.0), HumveeDriverPose.modelPoint(seat, footLeft), new Vec3(1.6, 0.0, -6.0), 6.0, 6.0, null
      );
      HumveeDriverPose.Bone rl = HumveeDriverPose.solve(
         new Vec3(-2.15, 10.6, 0.0), HumveeDriverPose.modelPoint(seat, footRight), new Vec3(-1.6, 0.0, -6.0), 6.0, 6.0, null
      );
      return new HumveeDriverPose.Pose(left, right, la, ra, ll, rl, -p.neckY(), p.z(), p.pitch(), p.scale());
   }

   private static HumveeDriverPose.Bone arm(Vec3 seat, Vec3 start, HumveeDriverPose.Grip grip, boolean left) {
      HumveeDriverPose.Bone b = HumveeDriverPose.solve(
         start, HumveeDriverPose.modelPoint(seat, grip.point()), new Vec3(left ? 0.6 : -0.6, 1.0, 1.0), 6.0, 5.0, null
      );
      return new HumveeDriverPose.Bone(b.start(), b.elbow(), b.end(), b.upper(), b.lower(), b.elbow().add(b.lower().rotate(Vec3.Y.multiply(4.0))), b.lower());
   }

   public record Bars(Vec3 pivot, Vec3 axis, Vec3 leftGrip) {
      public Bars(Vec3 pivot, Vec3 axis, Vec3 leftGrip) {
         axis = axis.normalized();
         this.pivot = pivot;
         this.axis = axis;
         this.leftGrip = leftGrip;
      }

      public HumveeDriverPose.Grip grip(boolean left, double angle) {
         Vec3 g = left ? this.leftGrip : new Vec3(-this.leftGrip.x(), this.leftGrip.y(), this.leftGrip.z());
         return new HumveeDriverPose.Grip(this.pivot.add(Quat.axisAngle(this.axis, angle).rotate(g.subtract(this.pivot))), 0.0);
      }

      public static QuadRiderPose.Bars of(Vec3 pivot, Vec3 axis, double halfWidth, double rise) {
         Vec3 a = axis.normalized();
         Vec3 side = Vec3.X.subtract(a.multiply(Vec3.X.dot(a)));
         side = side.length() < 1.0E-6 ? Vec3.X : side.normalized();
         return new QuadRiderPose.Bars(pivot, a, pivot.add(a.multiply(rise)).add(side.multiply(halfWidth)));
      }
   }

   private record Posture(double neckY, double z, double pitch, double scale) {
   }
}
