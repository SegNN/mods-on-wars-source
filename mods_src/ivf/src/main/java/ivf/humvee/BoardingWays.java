package ivf.humvee;

import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Collection;

public final class BoardingWays {
   public static final double ENCLOSED = 0.8;
   private static final double FAR = 2.2;

   private BoardingWays() {
   }

   public static BoardingPath.Seat seat(HumveeVariant v, int seat, double gunYaw, boolean full) {
      double facing = v.seatFacing(seat);
      double yaw = Double.isNaN(facing) ? 0.0 : Math.toRadians(facing);
      Vec3 anchor = v.seatAt(seat, gunYaw);
      Vec3 origin = anchor.add(v.riderOffset(seat));
      boolean standing = v.standingSeat(seat) || seat == v.gunnerSeat() && !v.seatedGunner() && !v.enclosedSeat(seat) && !v.seatOnGun(seat);
      if (standing) {
         Vec3 out = BoardingPath.side(yaw).multiply(0.12);
         return new BoardingPath.Seat(origin, yaw, 1.0, origin.add(new Vec3(0.0, 0.699125, 0.0)), origin.add(out), origin.subtract(out), 0.0, true);
      } else {
         double s = v.enclosedSeat(seat) && !full ? 0.8 : 1.0;
         Vec3 hip = origin.add(new Vec3(0.0, 0.75, 0.0));
         origin = origin.add(new Vec3(0.0, 0.75 * (1.0 - s), 0.0));
         if (!v.bike() && !v.saddleSeat(seat)) {
            HumveeDriverPose.Wheel wheel = v.custom()
               ? new HumveeDriverPose.Wheel(Vec3.ZERO, Vec3.Z, Vec3.Z, 0.2, false, Double.NaN)
               : HumveeDriverPose.Wheel.HUMVEE;
            Vec3 sit = anchor.add(v.seatShift(seat));
            HumveeDriverPose.Pose p = HumveeDriverPose.sample(
               wheel,
               sit,
               false,
               false,
               new HumveeDriverPose.Hands(new HumveeDriverPose.Grip(sit, 0.0), new HumveeDriverPose.Grip(sit, 0.0)),
               SeatFit.of(v, seat)
            );
            return new BoardingPath.Seat(
               origin,
               yaw,
               s,
               small(hip, HumveeDriverPose.vehiclePoint(sit, yaw, p.leftLeg().start().add(p.rightLeg().start()).multiply(0.5)), s),
               small(hip, HumveeDriverPose.vehiclePoint(sit, yaw, p.leftLeg().end()), s),
               small(hip, HumveeDriverPose.vehiclePoint(sit, yaw, p.rightLeg().end()), s),
               -p.torsoPitch(),
               false
            );
         } else {
            return new BoardingPath.Seat(origin, yaw, 1.0, hip, hip.add(new Vec3(0.26, -0.48, 0.1)), hip.add(new Vec3(-0.26, -0.48, 0.1)), 0.0, false);
         }
      }
   }

   private static Vec3 small(Vec3 centre, Vec3 p, double s) {
      return centre.add(p.subtract(centre).multiply(s));
   }

   public static BoardingPath.Way way(HumveeVariant v, int seat, BoardingPath.Seat to, Vec3 start) {
      CompoundRaycast hull = HumveePicker.hull(v);
      double[] b = bounds(hull.shapes());
      Vec3 hip = to.hip();
      double floor = Math.min(to.left().y(), to.right().y());
      String door = v.seatPanel(seat);
      if (!v.bike() && !v.saddleSeat(seat)) {
         if ((seat == v.gunnerSeat() || seat == v.innerSeat()) && !v.seatedGunner()) {
            door = nearestDoor(v, start);
            if (door != null) {
               BoardingPath.Seat driver = seat(v, 0, 0.0, true);
               floor = Math.min(floor, Math.min(driver.left().y(), driver.right().y()));
            }
         }

         double[] d = door == null ? null : HumveePicker.doorBounds(v, door);
         if (d != null && d[3] - d[2] < 0.25) {
            return hatch(hull, b, new Vec3((d[0] + d[1]) / 2.0, d[3], (d[4] + d[5]) / 2.0), Math.min(d[1] - d[0], d[5] - d[4]) / 2.0, start);
         } else if (d != null && d[1] - d[0] < d[5] - d[4]) {
            double side = Math.signum(d[0] + d[1]);
            double out = side > 0.0 ? thin(d[0], d[1]) : -thin(-d[1], -d[0]);
            double at = Math.max(d[4] + 0.16, Math.min(d[5] - 0.34, hip.z() + 0.1));
            return new BoardingPath.Way(BoardingPath.Kind.DOOR, new Vec3(side, 0.0, 0.0), out * side, at, floor, Math.min(d[3], b[3]) + 0.02, Vec3.ZERO, 0.0);
         } else if (d != null) {
            double wall = -d[4];
            return new BoardingPath.Way(
               BoardingPath.Kind.REAR, new Vec3(0.0, 0.0, -1.0), Math.min(wall, -d[5] + 0.12), (d[0] + d[1]) / 2.0, Math.max(floor, d[2]), d[3], Vec3.ZERO, 0.0
            );
         } else if (v.enclosedSeat(seat)) {
            double roof = top(hull, hip.x(), hip.z(), b);
            return hatch(hull, b, new Vec3(hip.x(), roof, hip.z()), 0.32, start);
         } else {
            boolean tail = start.z() < b[4] + 0.15;
            double side = start.x() >= 0.0 ? 1.0 : -1.0;
            Vec3 out = tail ? new Vec3(0.0, 0.0, -1.0) : new Vec3(side, 0.0, 0.0);
            double at = tail
               ? Math.max(b[0] + 0.4, Math.min(b[1] - 0.4, Math.abs(hip.x()) < 0.3 ? start.x() : hip.x() * 0.55))
               : Math.max(b[4] + 0.3, Math.min(b[5] - 0.3, hip.z()));
            double floorY = v.cargoBed() != null ? v.cargoBed()[0] : floor;
            double wall = face(hull, out, at, floorY + 0.12, b);
            double edge = wallTop(hull, out, at, wall, floorY, b);
            return new BoardingPath.Way(BoardingPath.Kind.CLIMB, out, wall, at, floorY, edge, Vec3.ZERO, 0.0);
         }
      } else {
         double side = start.x() >= 0.0 ? 1.0 : -1.0;
         return new BoardingPath.Way(BoardingPath.Kind.SADDLE, new Vec3(side, 0.0, 0.0), 0.24, hip.z() + 0.05, floor, 0.0, Vec3.ZERO, 0.0);
      }
   }

   public static BoardingPath.Way hatch(CompoundRaycast hull, double[] b, Vec3 opening, double rim, Vec3 start) {
      double left = start.x() - b[1];
      double right = b[0] - start.x();
      double front = start.z() - b[5];
      double back = b[4] - start.z();
      double most = Math.max(Math.max(left, right), Math.max(front, back));
      Vec3 out = most == left ? Vec3.X : (most == right ? new Vec3(-1.0, 0.0, 0.0) : (most == front ? Vec3.Z : new Vec3(0.0, 0.0, -1.0)));
      boolean side = out.x() != 0.0;
      double at = side
         ? clamp(start.z(), Math.max(b[4] + 0.4, opening.z() - 0.55), Math.min(b[5] - 0.4, opening.z() + 0.55))
         : clamp(start.x(), Math.max(b[0] + 0.5, opening.x() - 0.5), Math.min(b[1] - 0.5, opening.x() + 0.5));
      double wall = side ? (out.x() > 0.0 ? b[1] : -b[0]) : (out.z() > 0.0 ? b[5] : -b[4]);
      double deck = Double.NaN;
      double centre = opening.dot(out);

      for (double o = wall - 0.1; o > centre - 0.05; o -= 0.12) {
         Vec3 c = out.multiply(o).add(side ? new Vec3(0.0, 0.0, at) : new Vec3(at, 0.0, 0.0));
         double y = top(hull, c.x(), c.z(), b);
         if (!Double.isNaN(y) && !(y < start.y() + 0.55)) {
            if (!Double.isNaN(deck) && !(y < deck + 0.3)) {
               break;
            }

            if (Double.isNaN(deck)) {
               wall = o + 0.1;
            }

            deck = Double.isNaN(deck) ? y : Math.max(deck, y);
            if (wall - o > 0.55) {
               break;
            }
         }
      }

      if (Double.isNaN(deck)) {
         deck = opening.y();
      }

      return new BoardingPath.Way(
         BoardingPath.Kind.HATCH, out, wall, at, start.y(), Math.min(deck, opening.y() + 0.05), opening, Math.max(0.24, Math.min(0.42, rim))
      );
   }

   public static Vec3 start(BoardingPath.Way w, Vec3 start) {
      if (w.kind() == BoardingPath.Kind.HATCH && start.y() > w.top() - 0.45) {
         return start;
      } else {
         Vec3 entry = w.point(0.36, 0.0, start.y());
         Vec3 off = start.subtract(entry);
         double out = start.dot(w.out()) - w.wall();
         double along = off.dot(w.along());
         return out > -0.1 && Math.hypot(off.x(), off.z()) <= 2.2 ? start : entry.add(w.out().multiply(0.75)).add(w.along().multiply(clamp(along, -0.7, 0.7)));
      }
   }

   public static double[] bounds(Collection<ShapeChild> shapes) {
      double[] b = new double[]{1.0E9, -1.0E9, 1.0E9, -1.0E9, 1.0E9, -1.0E9};

      for (ShapeChild s : shapes) {
         SeatApproaches.grow(b, s);
      }

      return b;
   }

   public static double[] bounds(HumveeVariant v) {
      return bounds(HumveePicker.hull(v).shapes());
   }

   public static double top(CompoundRaycast hull, double x, double z, double[] b) {
      double from = b[3] + 0.5;
      double to = b[2] - 0.5;
      CompoundRaycast.Hit hit = hull.cast(Vec3.ZERO, Quat.IDENTITY, new Vec3(x, from, z), new Vec3(x, to, z));
      return hit == null ? Double.NaN : from + (to - from) * hit.fraction();
   }

   private static double face(CompoundRaycast hull, Vec3 out, double at, double y, double[] b) {
      Vec3 a = new Vec3(Math.abs(out.z()) * at, y, Math.abs(out.x()) * at);
      CompoundRaycast.Hit hit = hull.cast(Vec3.ZERO, Quat.IDENTITY, a.add(out.multiply(8.0)), a);
      return hit == null ? (out.x() != 0.0 ? Math.max(b[1], -b[0]) : -b[4]) : 8.0 * (1.0 - hit.fraction());
   }

   private static double wallTop(CompoundRaycast hull, Vec3 out, double at, double wall, double floor, double[] b) {
      for (double y = floor + 0.15; y < floor + 1.5; y += 0.05) {
         if (face(hull, out, at, y, b) < wall - 0.22) {
            return y;
         }
      }

      return floor + 0.55;
   }

   private static double thin(double low, double high) {
      return Math.min(high, low + 0.16);
   }

   private static double clamp(double x, double low, double high) {
      return low > high ? (low + high) / 2.0 : Math.max(low, Math.min(high, x));
   }

   private static String nearestDoor(HumveeVariant v, Vec3 start) {
      String best = null;
      double distance = Double.MAX_VALUE;

      for (int i = 0; i < v.seats().size(); i++) {
         String p = v.seatPanel(i);
         if (p != null && i != v.gunnerSeat() && i != v.innerSeat()) {
            double[] d = HumveePicker.doorBounds(v, p);
            if (d != null) {
               double away = new Vec3((d[0] + d[1]) / 2.0 - start.x(), 0.0, (d[4] + d[5]) / 2.0 - start.z()).length();
               if (away < distance) {
                  distance = away;
                  best = p;
               }
            }
         }
      }

      return best;
   }
}
