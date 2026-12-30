package ivf.physics.vehicle;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Arrays;
import java.util.List;

final class WallSlide {
   private static final double BEVEL_WIDTH = 0.85;
   private static final double BEVEL_SHARE = 0.72;
   private static final double NOSE_SECONDS = 0.12;
   private static final double NOSE_MIN = 0.9;
   private static final double NOSE_MAX = 2.0;
   private static final double SKIN = 0.04;
   private static final double SQUARE_COS = 0.7;
   private static final double CORNER_COS = 0.82;
   private static final double PUSH_SPEED = 1.0;
   private static final double PUSH_RATE = 8.0;
   private static final double SHIFT_SHARE = 0.7;
   private static final double FULL_CONTACT_SPEED = 5.0;
   private static final int LOOK_INTERVAL = 4;
   private static final double MOVING = 0.5;
   private static final double SLICE = 0.25;
   private static final int SLICES = 16;
   private final PhysicsWorld world;
   private final BodyHandle chassis;
   private final boolean leaning;
   private double[] walls = new double[0];
   private static final int WALL = 8;
   private int count;
   private long step;
   private double massShare = 1.0;
   private double[][] slices;
   private double[] tires;
   private double[] whole;
   private double ground;
   private Vec3 rub;
   private double aside;
   private double turned;
   private static final double CLEAR = 0.15;
   private static final double SETTLE = 25.0;
   private static final double SETTLE_TURN = 12.0;
   private Object measured;
   private int measuredWheels;

   WallSlide(PhysicsWorld world, BodyHandle chassis, boolean leaning) {
      this.world = world;
      this.chassis = chassis;
      this.leaning = leaning;
   }

   int watched() {
      return this.count;
   }

   Vec3 rub() {
      return this.rub;
   }

   void forget() {
      this.count = 0;
      this.aside = this.turned = 0.0;
      this.rub = null;
   }

   void update(double intent, double under, double low, double band, List<LedgeAssist.Support> wheels, List<BodyHandle> owners) {
      this.step++;
      this.rub = null;
      BodyState hull = this.world.state(this.chassis);
      Vec3 v = hull.linearVelocity();
      Vec3 f = hull.rotation().rotate(Vec3.Z);
      Vec3 up = hull.rotation().rotate(Vec3.Y);
      double flat = Math.hypot(f.x(), f.z());
      if (!(flat < 0.5) && !(up.y() < 0.5)) {
         double fx = f.x() / flat;
         double fz = f.z() / flat;
         double along = v.x() * fx + v.z() * fz;
         double sign = Math.abs(along) > 0.5 ? Math.signum(along) : Math.signum(intent);
         if (sign == 0.0) {
            this.forget();
         } else {
            double speed = Math.abs(along);
            double nose = Math.max(0.9, Math.min(2.0, speed * 0.12));
            if (this.step % 4L == 0L) {
               this.look(hull, this.leaning ? new Vec3(0.0, up.y(), 0.0) : up, fx, fz, sign, nose, Math.hypot(v.x(), v.z()), under, low, band, wheels, owners);
            }

            boolean beside = false;

            for (int i = 0; i < this.count; i++) {
               beside |= this.touch(i * 8, fx * sign, fz * sign, sign, nose);
            }

            if (!beside && (this.aside != 0.0 || this.turned != 0.0)) {
               this.settle(this.leaning ? Vec3.Y : up);
            }
         }
      } else {
         this.forget();
      }
   }

   private void settle(Vec3 up) {
      BodyState hull = this.world.state(this.chassis);
      Vec3 x = this.side(hull);
      double dt = this.world.config().fixedStep();
      double slip = hull.linearVelocity().dot(x);
      double spin = hull.angularVelocity().dot(up);
      this.aside = this.aside > 0.0 ? Math.max(0.0, Math.min(this.aside, slip)) : Math.min(0.0, Math.max(this.aside, slip));
      this.turned = this.turned > 0.0 ? Math.max(0.0, Math.min(this.turned, spin)) : Math.min(0.0, Math.max(this.turned, spin));
      double dv = Math.max(-25.0 * dt, Math.min(25.0 * dt, this.aside));
      double dw = Math.max(-12.0 * dt, Math.min(12.0 * dt, this.turned));
      this.aside -= dv;
      this.turned -= dw;
      if (dv != 0.0) {
         this.world.addImpulse(this.chassis, x.multiply(-dv * this.massShare * this.world.aggregateMass(this.chassis).mass()), hull.centerOfMass());
      }

      if (dw != 0.0) {
         this.world.addAngularImpulse(this.chassis, this.world.aggregateMass(this.chassis).inertia().rotated(hull.rotation()).multiply(up.multiply(-dw)));
      }
   }

   private void look(
      BodyState hull,
      Vec3 up,
      double fx,
      double fz,
      double sign,
      double nose,
      double speed,
      double under,
      double low,
      double band,
      List<LedgeAssist.Support> wheels,
      List<BodyHandle> owners
   ) {
      this.measure(wheels);
      double margin = speed * 5.0 * this.world.config().fixedStep() + 0.15;
      double front = this.whole[3] + (sign > 0.0 ? nose : 0.0) + margin;
      double rear = this.whole[2] - (sign < 0.0 ? nose : 0.0) - margin;
      double left = this.whole[1] + margin;
      double right = this.whole[0] - margin;
      Vec3 o = hull.position();
      double tz = -fx;
      double cx = o.x() + fx * (front + rear) / 2.0 + fz * (left + right) / 2.0;
      double cz = o.z() + fz * (front + rear) / 2.0 + tz * (left + right) / 2.0;
      double ha = (front - rear) / 2.0;
      double hl = (left - right) / 2.0;
      double hx = Math.abs(fx) * ha + Math.abs(fz) * hl;
      double hz = Math.abs(fz) * ha + Math.abs(tz) * hl;
      double rise = (Math.abs(up.x()) * hx + Math.abs(up.z()) * hz) / up.y();
      double floor = o.y() + up.y() * this.ground;
      double[] boxes = this.world.staticBoxes(cx - hx, cx + hx, floor - rise + low, floor + rise + 4.0, cz - hz, cz + hz);
      this.count = 0;

      for (int k = 0; k < boxes.length; k += 6) {
         double x = Math.max(boxes[k], Math.min(boxes[k + 1], o.x()));
         double z = Math.max(boxes[k + 4], Math.min(boxes[k + 5], o.z()));
         double plane = o.y() + up.y() * this.ground - ((x - o.x() - up.x() * this.ground) * up.x() + (z - o.z() - up.z() * this.ground) * up.z()) / up.y();
         double top = boxes[k + 3] - Math.max(plane, under);
         double bottom = boxes[k + 2] - plane;
         if (!(top <= low) && !(bottom >= 4.0)) {
            double[] reach = this.tires;
            if (top > band) {
               reach = new double[]{Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE};

               for (int i = Math.max(0, (int)(bottom / 0.25)); i < 16 && i * 0.25 < top; i++) {
                  widen(reach, this.slices[i][0], this.slices[i][1], this.slices[i][2], this.slices[i][3]);
               }

               if (reach[0] >= reach[1]) {
                  continue;
               }
            }

            if (this.walls.length < (this.count + 1) * 8) {
               this.walls = Arrays.copyOf(this.walls, Math.max(64, this.walls.length * 2));
            }

            int at = this.count++ * 8;
            this.walls[at] = boxes[k];
            this.walls[at + 1] = boxes[k + 1];
            this.walls[at + 2] = boxes[k + 4];
            this.walls[at + 3] = boxes[k + 5];
            System.arraycopy(reach, 0, this.walls, at + 4, 4);
         }
      }

      if (this.count != 0) {
         double own = this.world.aggregateMass(this.chassis).mass();
         double all = 0.0;

         for (BodyHandle body : owners) {
            if (!this.world.welded(body)) {
               all += this.world.aggregateMass(body).mass();
            }
         }

         this.massShare = Math.max(1.0, all / own);
      }
   }

   private void measure(List<LedgeAssist.Support> wheels) {
      Object now = this.world.aggregateMass(this.chassis);
      if (now != this.measured || wheels.size() != this.measuredWheels) {
         this.measured = now;
         this.measuredWheels = wheels.size();
         this.tires = new double[]{Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE};
         this.ground = 0.0;
         double high = 0.0;

         for (LedgeAssist.Support w : wheels) {
            Vec3 h = w.hub();
            double side = w.width() / 2.0;
            widen(this.tires, h.x() - side, h.x() + side, h.z() - w.radius(), h.z() + w.radius());
            this.ground = this.ground + (h.y() - w.radius()) / wheels.size();
            high = Math.max(high, 2.0 * w.radius());
         }

         this.slices = this.world.outline(this.chassis, this.ground, 0.25, 16);
         this.whole = (double[])this.tires.clone();

         for (int i = 0; i < 16; i++) {
            if (i * 0.25 < high) {
               widen(this.slices[i], this.tires[0], this.tires[1], this.tires[2], this.tires[3]);
            }

            if (this.slices[i][0] < this.slices[i][1]) {
               widen(this.whole, this.slices[i][0], this.slices[i][1], this.slices[i][2], this.slices[i][3]);
            }
         }

         if (this.leaning) {
            double half = Math.max(-this.whole[0], this.whole[1]);
            this.whole[0] = -half;
            this.whole[1] = half;

            for (int i = 0; i < 4; i++) {
               if (this.slices[i][0] < this.slices[i][1]) {
                  widen(this.tires, this.slices[i][0], this.slices[i][1], this.slices[i][2], this.slices[i][3]);
               }
            }

            double low = Math.max(-this.tires[0], this.tires[1]);
            this.tires[0] = -low;
            this.tires[1] = low;

            for (int ix = 0; ix < 16; ix++) {
               this.slices[ix] = (double[])this.whole.clone();
            }
         }
      }
   }

   private Vec3 side(BodyState hull) {
      if (!this.leaning) {
         return hull.rotation().rotate(Vec3.X);
      } else {
         Vec3 f = hull.rotation().rotate(Vec3.Z);
         double flat = Math.hypot(f.x(), f.z());
         return flat < 1.0E-6 ? Vec3.X : new Vec3(f.z() / flat, 0.0, -f.x() / flat);
      }
   }

   private static void widen(double[] b, double x0, double x1, double z0, double z1) {
      b[0] = Math.min(b[0], x0);
      b[1] = Math.max(b[1], x1);
      b[2] = Math.min(b[2], z0);
      b[3] = Math.max(b[3], z1);
   }

   private boolean touch(int at, double dx, double dz, double sign, double nose) {
      double x0 = this.walls[at];
      double x1 = this.walls[at + 1];
      double z0 = this.walls[at + 2];
      double z1 = this.walls[at + 3];
      double left = this.walls[at + 5];
      double right = this.walls[at + 4];
      double ahead = this.walls[at + 7];
      double behind = this.walls[at + 6];
      BodyState hull = this.world.state(this.chassis);
      Vec3 o = hull.position();
      Vec3 v = hull.linearVelocity();
      double dt = this.world.config().fixedStep();
      double tx = dz;
      double tz = -dx;
      double plus = (sign > 0.0 ? left : -right) + 0.04;
      double minus = (sign > 0.0 ? -right : left) + 0.04;
      double front = sign > 0.0 ? ahead : -behind;
      double rear = sign > 0.0 ? -behind : ahead;
      double minL = Double.MAX_VALUE;
      double maxL = -minL;
      double minA = minL;
      double maxA = -minL;
      double aAtMin = 0.0;
      double aAtMax = 0.0;
      double first = 0.0;

      for (int i = 0; i < 4; i++) {
         double px = ((i & 1) == 0 ? x0 : x1) - o.x();
         double pz = (i < 2 ? z0 : z1) - o.z();
         double a = px * dx + pz * dz;
         double l = px * tx + pz * tz;
         if (l < minL) {
            minL = l;
            aAtMin = a;
         }

         if (l > maxL) {
            maxL = l;
            aAtMax = a;
         }

         if (a < minA) {
            minA = a;
            first = l;
         }

         maxA = Math.max(maxA, a);
      }

      double reach = Math.hypot(v.x(), v.z()) * dt + 0.15;
      if (!(minL > plus + reach) && !(maxL < -minus - reach) && !(minA > front + nose + reach) && !(maxA < -rear - reach)) {
         boolean cornerPlus = first >= plus - Math.min(0.85, 0.72 * plus);
         boolean cornerMinus = first <= -minus + Math.min(0.85, 0.72 * minus);
         boolean corner = cornerPlus || cornerMinus;
         boolean onPlus = corner ? cornerPlus : minL + maxL > plus - minus;
         double half = onPlus ? plus : minus;
         double bevel = Math.min(0.85, 0.72 * half);
         double s = onPlus ? 1.0 : -1.0;
         double best = Double.MAX_VALUE;
         double nl = 0.0;
         double na = 0.0;
         double pl = 0.0;
         double pa = 0.0;
         double inner = onPlus ? minL : -maxL;
         double innerA = onPlus ? aAtMin : aAtMax;
         double pen = half - inner;
         double midA = (minA + maxA) / 2.0;
         if (pen <= bevel && minA < front && !this.covered(at, o.x() + s * (inner - 0.05) * tx + midA * dx, o.z() + s * (inner - 0.05) * tz + midA * dz)) {
            best = pen;
            nl = -s;
            na = 0.0;
            pl = s * inner;
            pa = Math.max(-rear, Math.min(front, innerA));
         }

         double length = Math.hypot(bevel, nose);
         double ol = nose / length;
         double oa = bevel / length;
         double deepest = Double.MAX_VALUE;
         double ql = 0.0;
         double qa = 0.0;

         for (int i = 0; i < 4; i++) {
            double pxx = ((i & 1) == 0 ? x0 : x1) - o.x();
            double pzx = (i < 2 ? z0 : z1) - o.z();
            double ax = pxx * dx + pzx * dz;
            double lx = s * (pxx * tx + pzx * tz);
            double d = lx * ol + ax * oa;
            if (d < deepest) {
               deepest = d;
               ql = lx;
               qa = ax;
            }
         }

         pen = half * ol + front * oa - deepest;
         if (ql >= half - bevel
            && maxA > front - 0.3
            && pen < best
            && !this.covered(at, o.x() + s * (ql - 0.05) * tx + (qa + 0.01) * dx, o.z() + s * (ql - 0.05) * tz + (qa + 0.01) * dz)) {
            best = pen;
            nl = -s * ol;
            na = -oa;
            pl = s * ql;
            pa = qa;
         }

         for (int face = 0; face < 4; face++) {
            double nx = face == 0 ? -1.0 : (face == 1 ? 1.0 : 0.0);
            double nz = face == 2 ? -1.0 : (face == 3 ? 1.0 : 0.0);
            double square = -(dx * nx + dz * nz);
            if (!(square > (corner ? 0.82 : 0.7)) && (!corner || !(s * (nx * tx + nz * tz) > 0.0))) {
               double deep = Double.MAX_VALUE;
               double cl = 0.0;
               double ca = 0.0;

               for (int ix = 0; ix < 6; ix++) {
                  double lx = (ix & 1) == 0 ? plus : -minus;
                  double ax = ix < 2 ? front : -rear;
                  if (ix > 3) {
                     lx -= Math.signum(lx) * Math.min(0.85, 0.72 * Math.abs(lx));
                     ax = front + nose;
                  }

                  double d = lx * (tx * nx + tz * nz) + ax * (dx * nx + dz * nz);
                  if (d < deep) {
                     deep = d;
                     cl = lx;
                     ca = ax;
                  }
               }

               double plane = face == 0 ? -(x0 - o.x()) : (face == 1 ? x1 - o.x() : (face == 2 ? -(z0 - o.z()) : z1 - o.z()));
               pen = plane - deep;
               if (!(pen > bevel) && !(pen >= best)) {
                  double wx = o.x() + cl * tx + ca * dx;
                  double wz = o.z() + cl * tz + ca * dz;
                  if (!this.covered(
                     at,
                     face == 0 ? x0 - 0.05 : (face == 1 ? x1 + 0.05 : Math.max(x0 + 0.01, Math.min(x1 - 0.01, wx))),
                     face == 2 ? z0 - 0.05 : (face == 3 ? z1 + 0.05 : Math.max(z0 + 0.01, Math.min(z1 - 0.01, wz)))
                  )) {
                     best = pen;
                     nl = nx * tx + nz * tz;
                     na = nx * dx + nz * dz;
                     pl = cl;
                     pa = ca;
                  }
               }
            }
         }

         if (best == Double.MAX_VALUE) {
            return false;
         } else {
            double nx = nl * tx + na * dx;
            double nz = nl * tz + na * dz;
            Vec3 point = new Vec3(o.x() + pl * tx + pa * dx, hull.centerOfMass().y(), o.z() + pl * tz + pa * dz);
            Vec3 n = new Vec3(nx, 0.0, nz);
            double closing = hull.pointVelocity(point).dot(n);
            double wanted = best <= 0.0 ? best / dt : Math.min(1.0, best * 8.0);
            if (closing >= wanted) {
               return best > -0.15;
            } else {
               double back = na * Math.min(1.0, Math.hypot(v.x(), v.z()) / 5.0);
               double length2 = Math.hypot(nl, back);
               if (length2 < 0.1) {
                  return false;
               } else {
                  Vec3 way = new Vec3((nl * tx + back * dx) / length2, 0.0, (nl * tz + back * dz) / length2);
                  double k = this.world.inverseEffectiveMass(this.chassis, point, way);
                  double dv = (wanted - closing) * this.massShare / Math.max(0.3, way.dot(n));
                  if (!(k > 0.0)) {
                     return false;
                  } else {
                     this.world.addImpulse(this.chassis, way.multiply(dv * 0.30000000000000004 / k), point);
                     this.world.addImpulse(this.chassis, way.multiply(dv * 0.7 * this.world.aggregateMass(this.chassis).mass()), hull.centerOfMass());
                     double spin = this.world
                        .state(this.chassis)
                        .angularVelocity()
                        .subtract(hull.angularVelocity())
                        .dot(this.leaning ? Vec3.Y : hull.rotation().rotate(Vec3.Y));
                     this.aside = this.aside + this.world.state(this.chassis).linearVelocity().subtract(v).dot(this.side(hull)) / this.massShare;
                     this.turned = this.turned + spin / this.massShare;
                     if (best > -0.01) {
                        this.rub = n.multiply(-1.0);
                     }

                     return true;
                  }
               }
            }
         }
      } else {
         return false;
      }
   }

   private boolean covered(int self, double x, double z) {
      for (int k = 0; k < this.count * 8; k += 8) {
         if (k != self && x > this.walls[k] && x < this.walls[k + 1] && z > this.walls[k + 2] && z < this.walls[k + 3]) {
            return true;
         }
      }

      return false;
   }
}
