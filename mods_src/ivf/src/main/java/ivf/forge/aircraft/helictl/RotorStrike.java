package ivf.forge.aircraft.helictl;

import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Server-side swept rotor against block collision shapes, in world coordinates. */
public final class RotorStrike {
   private static final double SKIN = 0.085;
   private final double root, radius;
   private Pose last;
   private Vec3 point;
   private Pose impact;

   public Vec3 point() {
      return point;
   }

   Pose impact() {
      return impact;
   }
   private double cone;

   public RotorStrike(double root, double radius) {
      this.root = root;
      this.radius = radius;
   }

   // Same droop limits and blade moment as the Mi-8 animation. No client classes on the server.
   public double mi8Cone(double rpm, double thrust) {
      double omega = rpm * Math.PI / 30.0;
      double moment = Math.max(0, thrust) * 7.6644 / 5 - 6578.92935;
      double angle = Math.atan2(moment, 5288.081166666666 * omega * omega);
      angle = Math.max(Math.toRadians(-4), Math.min(Math.toRadians(8), angle));
      cone += (angle - cone) * (last == null ? 1 : 1 - Math.exp(-0.05 / 0.25));
      return Math.tan(cone);
   }

   public void reset() {
      last = null;
      point = null;
      impact = null;
   }

   public boolean main(Entity heli, BodyState body, Vec3 hub, double height, double pitch, double roll, double slope) {
      Vec3 local = new Vec3(-Math.sin(roll), Math.cos(pitch) * Math.cos(roll), Math.sin(pitch) * Math.cos(roll));
      Vec3 axis = body.rotation().rotate(local).normalized();
      return contact(heli, new Pose(body.worldPoint(hub).add(axis.multiply(height - root * slope)), axis, slope));
   }

   public boolean tail(Entity heli, BodyState boom, Vec3 hub, double planeX) {
      return contact(heli, new Pose(boom.worldPoint(new Vec3(planeX, hub.y(), hub.z())),
         boom.rotation().rotate(Vec3.X).normalized(), 0));
   }

   private boolean contact(Entity heli, Pose now) {
      Pose from = last;
      last = now;
      Pose[] path = sweep(from, now);
      AABB bounds = path[0].bounds(radius);
      for (int i = 1; i < path.length; i++) bounds = bounds.minmax(path[i].bounds(radius));
      // One broad-phase query per rotor. Water, air and non-solid decorations have no collision boxes.
      AABB obstacle = null;
      int first = path.length;
      search: for (VoxelShape shape : heli.level().getBlockCollisions(heli, bounds)) {
         for (AABB box : shape.toAabbs()) {
            for (int i = 0; i < first; i++) {
               if (intersects(path[i], box)) {
                  first = i;
                  obstacle = box;
                  if (i == 0) break search;
                  break;
               }
            }
         }
      }
      if (obstacle == null) return false;
      impact = path[first];
      point = locate(impact, obstacle);
      return true;
   }

   // Refine only the winning collision shape. Keep the point inside its block for material lookup.
   Vec3 locate(Pose pose, AABB box) {
      for (int i = 0; i < 5; i++) {
         double x = (box.minX + box.maxX)*.5, y = (box.minY + box.maxY)*.5, z = (box.minZ + box.maxZ)*.5;
         AABB best = box;
         double score = Double.POSITIVE_INFINITY;
         for (int j = 0; j < 8; j++) {
            AABB part = new AABB((j&1)==0 ? box.minX : x, (j&2)==0 ? box.minY : y, (j&4)==0 ? box.minZ : z,
               (j&1)==0 ? x : box.maxX, (j&2)==0 ? y : box.maxY, (j&4)==0 ? z : box.maxZ);
            if (!intersects(pose, part)) continue;
            Vec3 d = middle(part).subtract(pose.center);
            double h = d.dot(pose.axis);
            double r = Math.sqrt(Math.max(0, d.lengthSquared() - h*h));
            double distance = Math.abs(h - pose.slope*r) + .05*r;
            if (distance < score) {
               score = distance;
               best = part;
            }
         }
         box = best;
      }
      return middle(box);
   }

   private static Vec3 middle(AABB b) {
      return new Vec3((b.minX + b.maxX)*.5, (b.minY + b.maxY)*.5, (b.minZ + b.maxZ)*.5);
   }

   Pose[] sweep(Pose from, Pose now) {
      if (from == null) return new Pose[]{now};
      double travel = from.center.subtract(now.center).length();
      // A teleport must not cut through every block between the two locations.
      if (travel > 16 || from.axis.dot(now.axis) < -0.95) return new Pose[]{now};
      double tip = travel + radius * (from.axis.subtract(now.axis).length() + Math.abs(from.slope - now.slope));
      int count = Math.max(1, Math.min(64, (int)Math.ceil(tip / 0.15)));
      Pose[] path = new Pose[count];
      for (int i = 1; i < count; i++) {
         double t = (double)i / count;
         path[i - 1] = new Pose(from.center.lerp(now.center, t), from.axis.lerp(now.axis, t).normalized(),
            from.slope + (now.slope - from.slope) * t);
      }
      path[count - 1] = now;
      return path;
   }

   record Pose(Vec3 center, Vec3 axis, double slope) {
      private double extent(double a, double r) {
         return r * Math.sqrt(Math.max(0, 1 - a * a)) + Math.abs(a * slope) * r + SKIN;
      }

      AABB bounds(double r) {
         double x = extent(axis.x(), r), y = extent(axis.y(), r), z = extent(axis.z(), r);
         return new AABB(center.x()-x, center.y()-y, center.z()-z, center.x()+x, center.y()+y, center.z()+z);
      }
   }

   boolean intersects(Pose p, AABB b) {
      return overlaps(p, (b.minX + b.maxX) * .5 - p.center.x(), (b.minY + b.maxY) * .5 - p.center.y(),
         (b.minZ + b.maxZ) * .5 - p.center.z(), b.getXsize()*.5, b.getYsize()*.5, b.getZsize()*.5, 0);
   }

   // Clip by height and radial intervals. Subdivide only ambiguous boxes near the rim or the hub.
   private boolean overlaps(Pose p, double x, double y, double z, double dx, double dy, double dz, int depth) {
      Vec3 n = p.axis;
      double h = x*n.x() + y*n.y() + z*n.z();
      double dh = Math.abs(n.x())*dx + Math.abs(n.y())*dy + Math.abs(n.z())*dz;
      double r = Math.sqrt(Math.max(0, x*x + y*y + z*z - h*h));
      double dr = Math.sqrt(dx*dx + dy*dy + dz*dz);
      double lo = Math.max(root, r - dr), hi = Math.min(radius, r + dr);
      if (lo > hi) return false;
      double a = lo * p.slope, b = hi * p.slope;
      if (h - dh > Math.max(a,b) + SKIN || h + dh < Math.min(a,b) - SKIN) return false;
      if (depth >= 4 || (r - dr >= root && r + dr <= radius && Math.abs(a-b) < .02)) return true;
      dx *= .5; dy *= .5; dz *= .5;
      for (int i = 0; i < 8; i++) {
         if (overlaps(p, x + ((i&1)==0 ? dx : -dx), y + ((i&2)==0 ? dy : -dy),
               z + ((i&4)==0 ? dz : -dz), dx, dy, dz, depth+1)) return true;
      }
      return false;
   }
}
