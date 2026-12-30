package ivf.forge.client;

import ivf.humvee.BoardingPath;
import ivf.humvee.BoardingWays;
import ivf.humvee.HumveeDriverPose;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Boarding;
import ivf.physics.tracks.QmpBmp2Geometry;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.function.IntPredicate;

final class TrackedBoarding {
   static final HumveeDriverPose.Wheel CREW = new HumveeDriverPose.Wheel(Vec3.ZERO, Vec3.Z, Vec3.Z, 0.2, false, Double.NaN);
   static final HumveeDriverPose.Hands REST = new HumveeDriverPose.Hands(new HumveeDriverPose.Grip(Vec3.ZERO, 0.0), new HumveeDriverPose.Grip(Vec3.ZERO, 0.0));

   private TrackedBoarding() {
   }

   static BoardingPath.Seat seat(TrackedSpec spec, int seat, Vec3 anchor, double turretYaw) {
      double yaw = Math.toRadians(spec.seat(seat).yaw()) - (spec.seat(seat).turret() ? turretYaw : 0.0);
      double s = 0.8;
      Vec3 origin = anchor.add(new Vec3(0.0, -0.6000000000000001, 0.0));
      HumveeDriverPose.Pose p = HumveeDriverPose.sample(CREW, origin.add(new Vec3(0.0, 0.75, 0.0)), false, false, REST);
      Function<Vec3, Vec3> at = m -> origin.add(HumveeDriverPose.vehiclePoint(new Vec3(0.0, 0.75, 0.0), yaw, m).multiply(s));
      return new BoardingPath.Seat(
         origin,
         yaw,
         s,
         at.apply(p.leftLeg().start().add(p.rightLeg().start()).multiply(0.5)),
         at.apply(p.leftLeg().end()),
         at.apply(p.rightLeg().end()),
         -p.torsoPitch(),
         false
      );
   }

   static BoardingPath.Way way(TrackedSpec spec, int seat, BoardingPath.Seat to, Vec3 start, double turretYaw, IntPredicate open) {
      Quat turn = Quat.axisAngle(Vec3.Y, turretYaw);
      Vec3 ring = spec.turret().ring();
      Bmp2Boarding.Portal best = null;
      Vec3 at = null;
      double distance = Double.MAX_VALUE;

      for (Bmp2Boarding.Portal p : Bmp2Boarding.portals(spec)) {
         if (spec.seat(seat).entries().contains(p.hatch())) {
            Vec3 c = spec.hatches().get(p.hatch()).turret() ? ring.add(turn.rotate(p.center())) : p.center();
            double d = c.subtract(start).length() + (open.test(p.hatch()) ? 0 : 100);
            if (d < distance) {
               distance = d;
               best = p;
               at = c;
            }
         }
      }

      if (best == null) {
         return null;
      } else if (best.rear()) {
         return new BoardingPath.Way(
            BoardingPath.Kind.REAR,
            new Vec3(0.0, 0.0, -1.0),
            -at.z() + 0.06,
            at.x(),
            at.y() - best.half().y() - 0.02,
            at.y() + best.half().y() + 0.12,
            Vec3.ZERO,
            0.0
         );
      } else {
         ArrayList<ShapeChild> shapes = shapes(spec, turn);
         return BoardingWays.hatch(
            new CompoundRaycast(shapes),
            BoardingWays.bounds(shapes),
            at.add(new Vec3(0.0, best.lid(), 0.0)),
            Math.min(best.half().x(), best.half().z()) + 0.05,
            start
         );
      }
   }

   static ArrayList<ShapeChild> shapes(TrackedSpec spec, Quat turn) {
      ArrayList<ShapeChild> shapes = new ArrayList<>();
      int i = 0;

      for (QmpBmp2Geometry.Solid s : spec.solids()) {
         if (!s.group().equals("gun") && !(s.shape().volume() < 0.001)) {
            boolean t = s.group().equals("turret");
            shapes.add(new ShapeChild(Integer.toString(i++), t ? spec.turret().ring() : Vec3.ZERO, t ? turn : Quat.IDENTITY, s.shape()));
         }
      }

      return shapes;
   }
}
