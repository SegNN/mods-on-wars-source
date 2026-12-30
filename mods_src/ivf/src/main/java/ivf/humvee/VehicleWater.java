package ivf.humvee;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class VehicleWater {
   public static final double RHO = 1000.0;
   static final double CD_SIDE = 1.0;
   static final double CD_VERTICAL = 1.2;
   static final double CD_FRONT = 0.8;
   static final double LINEAR = 0.5;
   static final double OPEN_FLOOD = 10.0;
   static final double PUMP = 0.01;
   private static final Map<HumveeVariant, VehicleWater.Cells> CELLS = new EnumMap<>(HumveeVariant.class);
   private final HumveeVariant variant;
   private final VehicleWater.Hull hull;
   private final VehicleWater.Cells cells;
   private WaterField field = WaterField.NONE;
   private double flooded;
   private double leak = 1.0;
   private double submerged;
   private double level = Double.NaN;
   private boolean authority = true;
   private BodyState dryAt;
   private WaterField dryIn;
   private int dryLooks;
   private static final boolean LOOK_ONCE = !"false".equals(System.getProperty("ivf.restSkip"));
   static final double AFLOAT = 0.12;

   public static VehicleWater.Hull hull(HumveeVariant v) {
      String var1 = v.family();

      return switch (var1) {
         case "btr80" -> new VehicleWater.Hull(1.65, 0.25, 1800.0, 2.8);
         case "brdm2" -> new VehicleWater.Hull(1.6, 0.25, 1800.0, 2.7);
         case "merc230" -> new VehicleWater.Hull(1.15, 0.2, 60.0, 0.0);
         case "fordmustang69" -> new VehicleWater.Hull(1.12, 0.2, 50.0, 0.0);
         case "toyota" -> new VehicleWater.Hull(1.08, 0.2, 40.0, 0.0);
         case "scout" -> new VehicleWater.Hull(1.05, 0.2, 8.0, 0.0);
         case "tigr", "scorpion" -> new VehicleWater.Hull(1.0, 0.2, 40.0, 0.0);
         case "humvee" -> new VehicleWater.Hull(0.95, 0.2, 4.0, 0.0);
         case "maxxpro", "varta" -> new VehicleWater.Hull(0.8, 0.2, 60.0, 0.0);
         case "ural4320", "ural4320_s60", "kamaz4350", "bm21", "himars" -> new VehicleWater.Hull(0.7, 0.2, 15.0, 0.0);
         case "m939" -> new VehicleWater.Hull(0.65, 0.2, 15.0, 0.0);
         case "quad" -> new VehicleWater.Hull(0.6, 0.6, 0.0, 0.0);
         case "pitbike" -> new VehicleWater.Hull(0.35, 0.35, 0.0, 0.0);
         default -> new VehicleWater.Hull(0.8, 0.2, 20.0, 0.0);
      };
   }

   static synchronized VehicleWater.Cells cells(HumveeVariant v) {
      return CELLS.computeIfAbsent(v, VehicleWater::build);
   }

   private static VehicleWater.Cells build(HumveeVariant v) {
      List<ShapeChild> shapes = v.custom()
         ? v.cube().hullShapes()
         : HumveeSpec.solids(v).stream().map(sx -> new ShapeChild(sx.id(), Vec3.ZERO, Quat.IDENTITY, sx.shape())).toList();
      Vec3 lo = v.bodyMin();
      Vec3 hi = v.bodyMax();
      double volume = (hi.x() - lo.x()) * (hi.y() - lo.y()) * (hi.z() - lo.z());
      double size = Math.max(0.15, Math.min(0.35, Math.cbrt(volume / 1500.0)));
      CompoundRaycast ray = new CompoundRaycast(shapes);
      ArrayList<Double> xs = new ArrayList<>();
      ArrayList<Double> ys = new ArrayList<>();
      ArrayList<Double> zs = new ArrayList<>();
      double top = hi.y() + 1.0;
      double bottom = lo.y() - 1.0;

      for (double x = lo.x() + size / 2.0; x < hi.x(); x += size) {
         for (double z = lo.z() + size / 2.0; z < hi.z(); z += size) {
            List<CompoundRaycast.Interval> spans = ray.intervals(Vec3.ZERO, Quat.IDENTITY, new Vec3(x, top, z), new Vec3(x, bottom, z));
            if (!spans.isEmpty()) {
               double first = 1.0;
               double last = 0.0;

               for (CompoundRaycast.Interval s : spans) {
                  first = Math.min(first, Math.max(0.0, s.enter()));
                  last = Math.max(last, Math.min(1.0, s.exit()));
               }

               double upper = top - first * (top - bottom);
               double lower = top - last * (top - bottom);
               int added = 0;
               double nearest = Double.NaN;

               for (double y = lo.y() + size / 2.0; y < hi.y(); y += size) {
                  if (y >= lower && y <= upper) {
                     xs.add(x);
                     ys.add(y);
                     zs.add(z);
                     added++;
                  }

                  if (Double.isNaN(nearest) || Math.abs(y - (upper + lower) / 2.0) < Math.abs(nearest - (upper + lower) / 2.0)) {
                     nearest = y;
                  }
               }

               if (added == 0 && upper - lower >= size / 2.0) {
                  xs.add(x);
                  ys.add(nearest);
                  zs.add(z);
               }
            }
         }
      }

      if (xs.isEmpty()) {
         xs.add(0.0);
         ys.add(v.enginePoint().y());
         zs.add(0.0);
      }

      int n = xs.size();
      double[] x = new double[n];
      double[] y = new double[n];
      double[] zx = new double[n];

      for (int i = 0; i < n; i++) {
         x[i] = xs.get(i);
         y[i] = ys.get(i);
         zx[i] = zs.get(i);
      }

      return new VehicleWater.Cells(x, y, zx, size, hi.z() - lo.z(), hi.x() - lo.x(), hi.y() - lo.y());
   }

   VehicleWater(HumveeVariant variant) {
      this.variant = variant;
      this.hull = hull(variant);
      this.cells = cells(variant);
   }

   public void field(WaterField value) {
      this.field = value == null ? WaterField.NONE : value;
   }

   public WaterField field() {
      return this.field;
   }

   public double flooded() {
      return this.flooded;
   }

   public double submerged() {
      return this.submerged;
   }

   public VehicleWater.Hull hull() {
      return this.hull;
   }

   double floats() {
      return this.hull.jetSpeed() > 0.0 && this.flooded < 0.3 && this.submerged > 0.12 ? this.level : Double.NaN;
   }

   public void leak(double factor) {
      this.leak = Double.isFinite(factor) ? Math.max(1.0, factor) : 1.0;
   }

   public void authority(boolean own) {
      this.authority = own;
   }

   public void flood(double share) {
      this.flooded = Double.isFinite(share) ? Math.max(0.0, Math.min(1.0, share)) : 0.0;
   }

   public double ratio() {
      return this.hull.wet() + (this.hull.dry() - this.hull.wet()) * (1.0 - this.flooded);
   }

   void step(PhysicsWorld world, BodyHandle chassis, double mass, double dt, boolean open, boolean running, double throttle, double steering) {
      BodyState s = world.state(chassis);
      if (s == this.dryAt && ++this.dryLooks < 6 && this.field == this.dryIn) {
         this.drain(dt);
      } else {
         this.dryAt = null;
         Vec3 com = s.centerOfMass();
         double bottomGuess = com.y() - this.cells.height();
         double centreSurface = this.field.surface(com.x(), com.z(), bottomGuess);
         double reach = Math.max(this.cells.length(), this.cells.width()) * 0.6;
         boolean any = Double.isFinite(centreSurface);
         if (!any) {
            for (int k = 0; k < 4 && !any; k++) {
               double ax = k < 2 ? (k == 0 ? reach : -reach) : 0.0;
               double az = k >= 2 ? (k == 2 ? reach : -reach) : 0.0;
               Vec3 p = s.rotation().rotate(new Vec3(ax, 0.0, az));
               any = Double.isFinite(this.field.surface(com.x() + p.x(), com.z() + p.z(), bottomGuess));
            }
         }

         if (!any) {
            this.submerged = 0.0;
            if (LOOK_ONCE) {
               this.dryAt = s;
               this.dryIn = this.field;
               this.dryLooks = 0;
            }

            this.drain(dt);
         } else {
            double weightShare = mass * Math.abs(world.config().gravity().y()) * this.ratio() / this.cells.count();
            double fx = 0.0;
            double fy = 0.0;
            double fz = 0.0;
            double tx = 0.0;
            double ty = 0.0;
            double tz = 0.0;
            double wet = 0.0;
            double half = this.cells.size() / 2.0;
            Quat rot = s.rotation();
            Vec3 pos = s.position();
            double lastX = Double.NaN;
            double lastZ = Double.NaN;
            double surface = Double.NaN;

            for (int i = 0; i < this.cells.count(); i++) {
               Vec3 p = pos.add(rot.rotate(new Vec3(this.cells.x()[i], this.cells.y()[i], this.cells.z()[i])));
               if (this.cells.x()[i] != lastX || this.cells.z()[i] != lastZ || i == 0) {
                  surface = this.field.surface(p.x(), p.z(), p.y() - 1.0);
                  lastX = this.cells.x()[i];
                  lastZ = this.cells.z()[i];
               }

               if (Double.isFinite(surface)) {
                  double under = Math.max(0.0, Math.min(1.0, (surface - p.y()) / this.cells.size() + 0.5));
                  if (!(under <= 0.0)) {
                     wet += under;
                     this.level = surface;
                     double up = weightShare * under;
                     fy += up;
                     double rx = p.x() - com.x();
                     double ry = p.y() - com.y();
                     double rz = p.z() - com.z();
                     tx += -rz * up;
                     tz += rx * up;
                  }
               }
            }

            this.submerged = wet / this.cells.count();
            this.flood(dt, open, running);
            if (!(this.submerged <= 0.0)) {
               Vec3 flow = this.field.flow(com.x(), com.z());
               Vec3 rel = rot.conjugate().rotate(s.linearVelocity().subtract(flow));
               double vsub = this.submerged * this.cells.count() * this.cells.size() * this.cells.size() * this.cells.size();
               double aFront = vsub / Math.max(0.5, this.cells.length());
               double aSide = vsub / Math.max(0.5, this.cells.width());
               double aBottom = Math.min(1.0, this.submerged * 4.0) * this.cells.length() * this.cells.width() * 0.8;
               double speed = rel.length();
               double dx = -500.0 * aSide * speed * rel.x() - 500.0 * vsub * rel.x();
               double dy = -600.0 * aBottom * speed * rel.y() - 500.0 * vsub * rel.y();
               double dz = -400.0 * aFront * speed * rel.z() - 500.0 * vsub * rel.z();
               double jx = 0.0;
               double jz = 0.0;
               double jYaw = 0.0;
               if (this.hull.jetSpeed() > 0.0 && running && this.submerged > 0.3) {
                  double vj = this.hull.jetSpeed();
                  double full = 400.0 * aFront * vj * vj + 500.0 * vsub * vj;
                  jz = full * throttle;
                  jYaw = steering * full * 0.3 * this.cells.length() / 2.0 * Math.max(0.3, Math.min(1.0, Math.abs(rel.z()) / vj + Math.abs(throttle)));
               }

               Vec3 drag = rot.rotate(new Vec3(dx + jx, dy, dz + jz));
               fx += drag.x();
               fy += drag.y();
               fz += drag.z();
               Vec3 w = rot.conjugate().rotate(s.angularVelocity());
               double L = this.cells.length();
               double W = this.cells.width();
               double H = Math.max(0.3, this.cells.height() * Math.min(1.0, this.submerged * 1.5));
               double kPitch = 500.0 * this.submerged * W * Math.pow(L, 4.0) / 32.0;
               double kRoll = 500.0 * this.submerged * L * Math.pow(W, 4.0) / 32.0;
               double kYaw = 500.0 * this.submerged * H * Math.pow(L, 4.0) / 32.0;
               double inertiaScale = mass * this.submerged * 0.3;
               Vec3 turn = rot.rotate(
                  new Vec3(
                     -kPitch * Math.abs(w.x()) * w.x() - inertiaScale * W * W / 12.0 * w.x(),
                     -kYaw * Math.abs(w.y()) * w.y() - inertiaScale * L * L / 12.0 * w.y() + jYaw,
                     -kRoll * Math.abs(w.z()) * w.z() - inertiaScale * W * W / 12.0 * w.z()
                  )
               );
               world.addForce(chassis, new Vec3(fx, fy, fz));
               world.addTorque(chassis, new Vec3(tx, ty, tz).add(turn));
            }
         }
      }
   }

   private void flood(double dt, boolean open, boolean running) {
      if (this.authority && !(this.hull.floodSeconds() <= 0.0)) {
         double tau = this.hull.floodSeconds() / this.leak / (open ? 10.0 : 1.0);
         if (this.submerged > this.flooded) {
            this.flooded = this.flooded + Math.min(this.submerged - this.flooded, 2.0 / tau * Math.sqrt(this.submerged - this.flooded) * dt);
         } else {
            this.flooded = this.flooded - Math.min(this.flooded - this.submerged, 2.0 / Math.min(tau, 20.0) * Math.sqrt(this.flooded - this.submerged) * dt);
         }

         if (running && this.hull.jetSpeed() > 0.0) {
            this.flooded -= 0.01 * dt;
         }

         this.flooded = Math.max(0.0, Math.min(1.0, this.flooded));
      }
   }

   private void drain(double dt) {
      if (this.authority && !(this.flooded <= 0.0) && !(this.hull.floodSeconds() <= 0.0)) {
         this.flooded = Math.max(
            0.0, this.flooded - Math.min(this.flooded, 2.0 / Math.min(this.hull.floodSeconds() / this.leak, 20.0) * Math.sqrt(this.flooded) * dt)
         );
      }
   }

   public static double air(HumveeVariant v) {
      VehicleWater.Hull h = hull(v);
      return Math.max(0.0, v.curbMass() * (h.dry() - h.wet()) / 1000.0);
   }

   double depthAt(BodyState state, Vec3 local) {
      Vec3 p = state.worldPoint(local);
      double surface = this.field.surface(p.x(), p.z(), p.y() - 2.0);
      return Double.isFinite(surface) ? surface - p.y() : Double.NaN;
   }

   HumveeVariant variant() {
      return this.variant;
   }

   record Cells(double[] x, double[] y, double[] z, double size, double length, double width, double height) {
      int count() {
         return this.x.length;
      }
   }

   public record Hull(double dry, double wet, double floodSeconds, double jetSpeed) {
   }
}
