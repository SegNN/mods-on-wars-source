package ivf.humvee;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class C4Attachment {
   private C4Attachment() {
   }

   public static C4Attachment.Stick stick(HumveePicker.SurfaceHit hit, double lift) {
      Vec3 normal = hit.localNormal().normalized();
      return new C4Attachment.Stick(hit.part(), hit.local().add(normal.multiply(lift)), normal);
   }

   public static C4Attachment.Pose pose(BodyState body, Vec3 localOffset, Vec3 localNormal) {
      return new C4Attachment.Pose(
         body.worldPoint(localOffset), body.rotation().multiply(rotationTo(Vec3.Y, localNormal)).multiply(Quat.axisAngle(Vec3.Y, Math.PI))
      );
   }

   public static Quat rotationTo(Vec3 from, Vec3 to) {
      Vec3 n = to.lengthSquared() > 1.0E-12 ? to.normalized() : from;
      double dot = Math.max(-1.0, Math.min(1.0, from.dot(n)));
      if (dot > 0.999999999999) {
         return Quat.IDENTITY;
      } else if (dot < -0.999999999999) {
         Vec3 axis = Math.abs(from.x()) < 0.9 ? Vec3.X : Vec3.Z;
         Vec3 perpendicular = from.cross(axis).normalized();
         return Quat.axisAngle(perpendicular, Math.PI);
      } else {
         return Quat.axisAngle(from.cross(n).normalized(), Math.acos(dot));
      }
   }

   public record Pose(Vec3 position, Quat rotation) {
   }

   public record Stick(String part, Vec3 localOffset, Vec3 localNormal) {
   }
}
