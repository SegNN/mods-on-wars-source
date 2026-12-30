package ivf.humvee;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class SeatApproaches {
   public static final double EYE = 1.62;

   private SeatApproaches() {
   }

   public static double[] hullBounds(HumveePicker picker) {
      double[] b = new double[]{1.0E9, -1.0E9, 1.0E9, -1.0E9, 1.0E9, -1.0E9};

      for (HumveePicker.Region r : picker.regions()) {
         if (r.kind() == HumveePicker.Kind.BODY) {
            for (ShapeChild s : r.shapes()) {
               grow(b, s);
            }
         }
      }

      return b;
   }

   static void grow(double[] b, ShapeChild s) {
      List<Vec3> points = new ArrayList<>();
      if (s.shape() instanceof ConvexPolyhedron p) {
         points.addAll(p.vertices());
      } else if (s.shape() instanceof ShapeSpec.Box box) {
         Vec3 h = box.halfExtents();

         for (int k = 0; k < 8; k++) {
            points.add(new Vec3((k & 1) == 0 ? -h.x() : h.x(), (k & 2) == 0 ? -h.y() : h.y(), (k & 4) == 0 ? -h.z() : h.z()));
         }
      } else {
         double r = s.shape().radiusBound();

         for (int k = 0; k < 8; k++) {
            points.add(new Vec3((k & 1) == 0 ? -r : r, (k & 2) == 0 ? -r : r, (k & 4) == 0 ? -r : r));
         }
      }

      for (Vec3 p : points) {
         Vec3 w = s.position().add(s.rotation().rotate(p));
         b[0] = Math.min(b[0], w.x());
         b[1] = Math.max(b[1], w.x());
         b[2] = Math.min(b[2], w.y());
         b[3] = Math.max(b[3], w.y());
         b[4] = Math.min(b[4], w.z());
         b[5] = Math.max(b[5], w.z());
      }
   }

   static int doorSeat(HumveeVariant v, String door, double[] bounds) {
      int best = -1;
      double distance = Double.MAX_VALUE;
      double dz = (bounds[4] + bounds[5]) / 2.0;

      for (int j = 0; j < v.seats().size(); j++) {
         if (door.equals(v.seatPanel(j))
            && (j != v.gunnerSeat() || v.seatedGunner())
            && !v.standingSeat(j)
            && !(Math.abs(v.seats().get(j).x()) < 0.3)
            && HumveePicker.sideDoorAt(bounds, v.seats().get(j).z())) {
            double d = Math.abs(v.seats().get(j).z() - dz);
            if (d < distance) {
               distance = d;
               best = j;
            }
         }
      }

      return best;
   }

   public static List<SeatApproaches.Approach> of(HumveeVariant v, double[] hull, double groundY, int i) {
      HumveePicker.SeatBox box = HumveePicker.seatBox(v, i);
      Vec3 c = box.centre();
      double g = groundY;
      double halfX = Math.max(Math.abs(hull[0]), Math.abs(hull[1]));
      ArrayList<SeatApproaches.Approach> list = new ArrayList<>();
      String door = v.seatPanel(i);
      double[] bounds = door == null ? null : HumveePicker.doorBounds(v, door);
      if ((i == v.gunnerSeat() || i == v.innerSeat()) && !v.seatedGunner()) {
         HumveePicker.SeatBox turret = HumveePicker.turretBox(v);
         if (turret != null) {
            for (double s : new double[]{1.0, -1.0}) {
               list.add(
                  new SeatApproaches.Approach(
                     "turret " + (s > 0.0 ? "L" : "R"),
                     List.of(
                        new Vec3(s * (halfX + 0.5), g + 1.62, turret.centre().z()),
                        new Vec3(s * (halfX + 1.0), g + 1.62, turret.centre().z()),
                        new Vec3(s * (halfX + 1.5), g + 1.62, turret.centre().z()),
                        new Vec3(s * (halfX + 2.0), g + 1.62, turret.centre().z())
                     ),
                     turret.centre().add(new Vec3(0.0, turret.half().y() * 0.4, 0.0))
                  )
               );
            }
         }

         for (int j = 0; j < v.seats().size(); j++) {
            if (j != i && j != v.innerSeat() && v.seatPanel(j) != null && !v.standingSeat(j)) {
               for (SeatApproaches.Approach a : of(v, hull, groundY, j)) {
                  list.add(new SeatApproaches.Approach("past " + j + " " + a.way(), a.eyes(), a.target()));
               }
               break;
            }
         }

         for (int jx = 0; jx < v.seats().size(); jx++) {
            if (jx != i && jx != v.innerSeat() && v.seatPanel(jx) == null && !v.boardingSeats(v.seats().get(jx)).isEmpty()) {
               for (SeatApproaches.Approach a : of(v, hull, groundY, jx)) {
                  list.add(new SeatApproaches.Approach("past " + jx + " " + a.way(), a.eyes(), a.target()));
               }
               break;
            }
         }

         if (!list.isEmpty()) {
            return list;
         }
      }

      if (bounds != null && bounds[1] - bounds[0] < bounds[5] - bounds[4] && bounds[1] - bounds[0] < bounds[3] - bounds[2]) {
         double side = Math.signum((bounds[0] + bounds[1]) / 2.0);
         double outer = side > 0.0 ? bounds[1] : bounds[0];
         double dz = (bounds[4] + bounds[5]) / 2.0;
         int front = doorSeat(v, door, bounds);
         boolean at = front == i || front < 0;
         Vec3 target = at ? c : HumveePicker.seatBox(v, front).centre();
         list.add(
            new SeatApproaches.Approach(
               (at ? "door " : "past " + front + " door ") + door,
               List.of(
                  new Vec3(outer + side * 0.7, g + 1.62, target.z()),
                  new Vec3(outer + side * 0.7, g + 1.62, dz),
                  new Vec3(outer + side * 1.2, g + 1.62, target.z())
               ),
               target
            )
         );
         return list;
      } else {
         if (bounds != null && (bounds[4] + bounds[5]) / 2.0 < hull[4] + 1.2) {
            list.add(
               new SeatApproaches.Approach(
                  "rear " + door,
                  List.of(
                     new Vec3(Math.max(bounds[0], Math.min(bounds[1], c.x())), g + 1.62, hull[4] - 0.7),
                     new Vec3((bounds[0] + bounds[1]) / 2.0, g + 1.62, hull[4] - 0.7),
                     new Vec3((bounds[0] + bounds[1]) / 2.0, g + 1.62, hull[4] - 1.3)
                  ),
                  c
               )
            );
         }

         double sx = Math.abs(c.x()) < 0.3 ? 0.0 : Math.signum(c.x());

         for (double s : sx == 0.0 ? new double[]{1.0, -1.0} : new double[]{sx}) {
            list.add(
               new SeatApproaches.Approach(
                  "side " + (s > 0.0 ? "L" : "R"), List.of(new Vec3(s * (halfX + 0.5), g + 1.62, c.z()), new Vec3(s * (halfX + 0.9), g + 1.62, c.z())), c
               )
            );
         }

         if (door == null && c.z() < hull[4] + 1.5) {
            list.add(new SeatApproaches.Approach("tailgate", List.of(new Vec3(c.x(), g + 1.62, hull[4] - 0.6), new Vec3(c.x(), g + 1.62, hull[4] - 1.0)), c));
         }

         return list;
      }
   }

   public record Approach(String way, List<Vec3> eyes, Vec3 target) {
   }
}
