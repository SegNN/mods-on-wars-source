package ivf.physics.tracks;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WaterDrag;
import ivf.physics.vehicle.WaterSurface;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class TrackedWater {
   static final double RHO = 1000.0;
   static final double BED_SPEED = 3.333333333333333;
   static final double BED_FROM = 0.35;
   static final double BED_FULL = 0.8;
   static final double SWIM_FROM = 0.3;
   static final double AFLOAT = 0.12;
   static final double CD_SIDE = 1.0;
   static final double CD_VERTICAL = 1.2;
   static final double CD_FRONT = 0.8;
   static final double LINEAR = 0.5;
   static final double ASTERN = 0.5;
   public static final double HOLED = 0.35;
   static final double FILL_SECONDS = 45.0;
   static final double PUMP_SECONDS = 60.0;
   private static final Map<TrackedSpec, TrackedWater.Cells> CELLS = new ConcurrentHashMap<>();
   private final TrackedSpec spec;
   private final TrackedWater.Hull hull;
   private final TrackedWater.Cells cells;
   private double[] trimmed;
   private WaterSurface field;
   private double level = Double.NaN;
   private double submerged;
   private double flooded;
   private double health = 1.0;
   private boolean authority = true;
   private int resting;

   public static TrackedWater.Hull hull(TrackedSpec spec) {
      if (spec.amphibious()) {
         return new TrackedWater.Hull(1.4, 0.3, spec.real().waterSpeedKmh() / 3.6, Double.POSITIVE_INFINITY);
      } else {
         String var1 = spec.family();

         return switch (var1) {
            case "bmp2" -> new TrackedWater.Hull(0.75, 0.3, 0.0, 3.333333333333333);
            case "bradley" -> new TrackedWater.Hull(0.65, 0.25, 0.0, 3.333333333333333);
            case "cv90" -> new TrackedWater.Hull(0.6, 0.25, 0.0, 3.333333333333333);
            default -> new TrackedWater.Hull(0.42, 0.2, 0.0, 3.333333333333333);
         };
      }
   }

   static TrackedWater.Cells cells(TrackedSpec spec) {
      return CELLS.computeIfAbsent(spec, TrackedWater::build);
   }

   private static TrackedWater.Cells build(TrackedSpec spec) {
      double x0 = 1.0E9;
      double y0 = 1.0E9;
      double z0 = 1.0E9;
      double x1 = -1.0E9;
      double y1 = -1.0E9;
      double z1 = -1.0E9;
      List<ConvexPolyhedron> solids = spec.solids().stream().filter(sx -> sx.group().equals("hull")).map(QmpBmp2Geometry.Solid::shape).toList();

      for (ConvexPolyhedron s : solids) {
         for (Vec3 v : s.vertices()) {
            x0 = Math.min(x0, v.x());
            y0 = Math.min(y0, v.y());
            z0 = Math.min(z0, v.z());
            x1 = Math.max(x1, v.x());
            y1 = Math.max(y1, v.y());
            z1 = Math.max(z1, v.z());
         }
      }

      double size = Math.max(0.2, Math.min(0.4, Math.cbrt((x1 - x0) * (y1 - y0) * (z1 - z0) / 1200.0)));
      ArrayList<double[]> out = new ArrayList<>();

      for (double x = x0 + size / 2.0; x < x1; x += size) {
         for (double z = z0 + size / 2.0; z < z1; z += size) {
            double low = Double.POSITIVE_INFINITY;
            double high = Double.NEGATIVE_INFINITY;

            for (ConvexPolyhedron s : solids) {
               double[] span = column(s, x, z);
               if (span != null) {
                  low = Math.min(low, span[0]);
                  high = Math.max(high, span[1]);
               }
            }

            if (high - low >= size / 2.0) {
               int n = Math.max(1, (int)Math.round((high - low) / size));

               for (int k = 0; k < n; k++) {
                  out.add(new double[]{x, low + (high - low) * (k + 0.5) / n, z, (high - low) / n});
               }
            }
         }
      }

      if (out.isEmpty()) {
         out.add(new double[]{0.0, (y0 + y1) / 2.0, 0.0, size});
      }

      int n = out.size();
      double[] x = new double[n];
      double[] y = new double[n];
      double[] z = new double[n];
      double[] share = new double[n];
      double sum = 0.0;

      for (int i = 0; i < n; i++) {
         double[] c = out.get(i);
         x[i] = c[0];
         y[i] = c[1];
         z[i] = c[2];
         share[i] = c[3];
         sum += c[3];
      }

      for (int i = 0; i < n; i++) {
         share[i] /= sum;
      }

      return new TrackedWater.Cells(x, y, z, share, size, z1 - z0, x1 - x0, y1 - y0, y1, y0);
   }

   private static double[] column(ConvexPolyhedron s, double x, double z) {
      double low = Double.NEGATIVE_INFINITY;
      double high = Double.POSITIVE_INFINITY;

      for (List<Integer> face : s.faces()) {
         Vec3 a = s.vertices().get(face.get(0));
         Vec3 n = s.vertices().get(face.get(1)).subtract(a).cross(s.vertices().get(face.get(2)).subtract(a));
         double room = n.x() * (a.x() - x) + n.y() * a.y() + n.z() * (a.z() - z);
         if (Math.abs(n.y()) < 1.0E-9 * n.length()) {
            if (room < 0.0) {
               return null;
            }
         } else if (n.y() > 0.0) {
            high = Math.min(high, room / n.y());
         } else {
            low = Math.max(low, room / n.y());
         }
      }

      return high > low ? new double[]{low, high} : null;
   }

   TrackedWater(TrackedSpec spec) {
      this.spec = spec;
      this.hull = hull(spec);
      this.cells = cells(spec);
   }

   public void field(WaterSurface value) {
      this.field = value;
   }

   public WaterSurface field() {
      return this.field;
   }

   public TrackedWater.Hull hull() {
      return this.hull;
   }

   public double submerged() {
      return this.submerged;
   }

   double floats() {
      return this.hull.swimSpeed() > 0.0 && this.submerged > 0.12 ? this.level : Double.NaN;
   }

   public double flooded() {
      return this.flooded;
   }

   public void authority(boolean own) {
      this.authority = own;
   }

   public void flood(double share) {
      this.flooded = Double.isFinite(share) ? Math.max(0.0, Math.min(1.0, share)) : 0.0;
   }

   public void health(double share) {
      this.health = Double.isFinite(share) ? Math.max(0.0, Math.min(1.0, share)) : 1.0;
   }

   public double ratio() {
      return this.hull.wet() + (this.hull.dry() - this.hull.wet()) * (1.0 - this.flooded);
   }

   double speedLimit() {
      if (!(this.submerged <= 0.35) && !Double.isInfinite(this.hull.bedSpeed())) {
         double dry = this.spec.drive().forward();
         double t = Math.min(1.0, (this.submerged - 0.35) / 0.45000000000000007);
         return dry + (this.hull.bedSpeed() - dry) * t;
      } else {
         return Double.POSITIVE_INFINITY;
      }
   }

   private void trim(double centreX, double centreZ) {
      this.trimmed = (double[])this.cells.share().clone();
      double mz = 0.0;
      double mx = 0.0;

      for (int i = 0; i < this.cells.count(); i++) {
         mz += this.trimmed[i] * this.cells.z()[i];
         mx += this.trimmed[i] * this.cells.x()[i];
      }

      double vz = 0.0;
      double vx = 0.0;

      for (int i = 0; i < this.cells.count(); i++) {
         vz += this.trimmed[i] * Math.pow(this.cells.z()[i] - mz, 2.0);
         vx += this.trimmed[i] * Math.pow(this.cells.x()[i] - mx, 2.0);
      }

      for (int i = 0; i < this.cells.count(); i++) {
         this.trimmed[i] = this.trimmed[i]
            * Math.max(0.2, 1.0 + (centreZ - mz) / vz * (this.cells.z()[i] - mz) + (centreX - mx) / vx * (this.cells.x()[i] - mx));
      }

      double sum = 0.0;

      for (double s : this.trimmed) {
         sum += s;
      }

      for (int i = 0; i < this.trimmed.length; i++) {
         this.trimmed[i] = this.trimmed[i] / sum;
      }
   }

   void step(PhysicsWorld world, BodyHandle body, double dt, double push, double turn, Supplier<Vec3> centre) {
      boolean idle = world.sleeping(body) || world.frozen(body);
      if (!idle || ++this.resting % 60 == 0) {
         if (idle) {
            dt *= 60.0;
         } else {
            this.resting = 0;
         }

         BodyState s = world.state(body);
         Vec3 com = s.centerOfMass();
         double floor = com.y() - this.cells.height();
         boolean any = Double.isFinite(this.field.surface(com.x(), com.z(), floor));
         double reach = Math.max(this.cells.length(), this.cells.width()) * 0.6;

         for (int k = 0; k < 4 && !any; k++) {
            Vec3 p = s.rotation().rotate(new Vec3(k < 2 ? (k == 0 ? reach : -reach) : 0.0, 0.0, k >= 2 ? (k == 2 ? reach : -reach) : 0.0));
            any = Double.isFinite(this.field.surface(com.x() + p.x(), com.z() + p.z(), floor));
         }

         if (!any) {
            this.submerged = 0.0;
            this.level = Double.NaN;
            this.leak(dt);
         } else {
            if (this.trimmed == null) {
               Vec3 c = centre.get();
               this.trim(c.x(), c.z());
            }

            double lift = this.spec.mass() * Math.abs(world.config().gravity().y()) * this.ratio();
            double fy = 0.0;
            double tx = 0.0;
            double tz = 0.0;
            double wet = 0.0;
            Quat rot = s.rotation();
            Vec3 pos = s.position();
            Vec3 ex = rot.rotate(Vec3.X);
            Vec3 ey = rot.rotate(Vec3.Y);
            Vec3 ez = rot.rotate(Vec3.Z);
            double lastX = Double.NaN;
            double lastZ = Double.NaN;
            double surface = Double.NaN;
            double[] cx = this.cells.x();
            double[] cy = this.cells.y();
            double[] cz = this.cells.z();

            for (int i = 0; i < this.cells.count(); i++) {
               double px = pos.x() + ex.x() * cx[i] + ey.x() * cy[i] + ez.x() * cz[i];
               double py = pos.y() + ex.y() * cx[i] + ey.y() * cy[i] + ez.y() * cz[i];
               double pz = pos.z() + ex.z() * cx[i] + ey.z() * cy[i] + ez.z() * cz[i];
               if (cx[i] != lastX || cz[i] != lastZ) {
                  surface = this.field.surface(px, pz, py - 1.0);
                  lastX = cx[i];
                  lastZ = cz[i];
               }

               if (Double.isFinite(surface)) {
                  double under = Math.max(0.0, Math.min(1.0, (surface - py) / this.cells.size() + 0.5));
                  if (!(under <= 0.0)) {
                     wet += under * this.cells.share()[i];
                     this.level = surface;
                     double up = lift * this.trimmed[i] * under;
                     fy += up;
                     tx -= (pz - com.z()) * up;
                     tz += (px - com.x()) * up;
                  }
               }
            }

            this.submerged = wet;
            this.leak(dt);
            if (!(this.submerged <= 0.0) && !idle) {
               Vec3 rel = rot.conjugate().rotate(s.linearVelocity().subtract(this.field.flow(com.x(), com.z())));
               double speed = rel.length();
               double volume = this.submerged * this.spec.mass() * this.hull.dry() / 1000.0;
               double front = volume / this.cells.length();
               double side = volume / this.cells.width();
               double bottom = Math.min(1.0, this.submerged * 4.0) * this.cells.length() * this.cells.width() * 0.8;
               double dx = -(500.0 * side * speed + 500.0 * volume) * rel.x();
               double dy = -(600.0 * bottom * speed + 500.0 * volume) * rel.y();
               double dz = -(400.0 * front * speed + 500.0 * volume) * rel.z();
               double flat = Math.hypot(dx, dz);
               double most = WaterDrag.limit(flat, this.spec.mass(), Math.hypot(rel.x(), rel.z()), dt);
               if (flat > most && flat > 0.0) {
                  dx *= most / flat;
                  dz *= most / flat;
               }

               double jz = 0.0;
               double jYaw = 0.0;
               if (this.hull.swimSpeed() > 0.0 && this.submerged > 0.3) {
                  double v = this.hull.swimSpeed();
                  double full = 400.0 * front * v * v + 500.0 * volume * v;
                  jz = full * push * (push < 0.0 ? 0.5 : 1.0);
                  jYaw = -turn
                     * full
                     * 0.3
                     * this.cells.length()
                     / 2.0
                     * Math.max(0.3, Math.min(1.0, Math.abs(rel.z()) / v + Math.abs(push)))
                     * (Bmp2Drive.travel(rel.z(), push) < 0.0 ? -1 : 1);
               }

               Vec3 w = rot.conjugate().rotate(s.angularVelocity());
               double L = this.cells.length();
               double W = this.cells.width();
               double H = Math.max(0.3, this.cells.height() * Math.min(1.0, this.submerged * 1.5));
               double kPitch = 500.0 * this.submerged * W * Math.pow(L, 4.0) / 32.0;
               double kRoll = 500.0 * this.submerged * L * Math.pow(W, 4.0) / 32.0;
               double kYaw = 500.0 * this.submerged * H * Math.pow(L, 4.0) / 32.0;
               double damp = this.spec.mass() * this.submerged * 0.3;
               Vec3 torque = rot.rotate(
                  new Vec3(
                     -kPitch * Math.abs(w.x()) * w.x() - damp * W * W / 12.0 * w.x(),
                     -kYaw * Math.abs(w.y()) * w.y() - damp * L * L / 12.0 * w.y() + jYaw,
                     -kRoll * Math.abs(w.z()) * w.z() - damp * W * W / 12.0 * w.z()
                  )
               );
               world.addForce(body, rot.rotate(new Vec3(dx, dy, dz + jz)).add(new Vec3(0.0, fy, 0.0)));
               world.addTorque(body, new Vec3(tx, 0.0, tz).add(torque));
            }
         }
      }
   }

   private void leak(double dt) {
      if (this.authority && !(this.hull.swimSpeed() <= 0.0)) {
         if (this.health < 0.35 && this.submerged > 0.0) {
            this.flooded = Math.min(1.0, this.flooded + dt / 45.0 * (1.0 - this.health / 0.35 * 0.5));
         } else if (this.flooded > 0.0) {
            this.flooded = Math.max(0.0, this.flooded - dt / 60.0);
         }
      }
   }

   record Cells(double[] x, double[] y, double[] z, double[] share, double size, double length, double width, double height, double top, double floor) {
      int count() {
         return this.x.length;
      }
   }

   public record Hull(double dry, double wet, double swimSpeed, double bedSpeed) {
   }
}
