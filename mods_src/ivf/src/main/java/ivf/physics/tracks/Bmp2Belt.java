package ivf.physics.tracks;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import java.util.Arrays;

public final class Bmp2Belt {
   public static final int NODES = Bmp2Spec.loop().links().size();
   public static final double TENSION_REST = 16000.0;
   public static final double TENSION_SLACK = 5000.0;
   public static final double TENSION_TAUT = 40000.0;
   public static final double SAG_LIMIT = 0.05;
   public static final double MASS_PER_METRE = 40.61848739495799;
   public static final double GRAVITY = 9.80665;
   private static final int WHEELS = 11;
   private static final int UPPER = 7;
   private static final int[] ORDER = new int[]{6, 5, 4, 3, 2, 1, 0, 10, 9, 8, 7};
   private static final double[] RHO = new double[11];
   private static final double TENSION_GROUND = 40000.0;
   private static final double DAMPING = 4.0;
   private static final double SETTLE_DAMPING = 20.0;
   private static final double SETTLE_STEP = 0.016666666666666666;
   private static final double SETTLE_STEPS = 60.0;
   private static final double MIN_STEP = 0.006666666666666667;
   private static final double MAX_STEP = 0.011111111111111112;
   private static final double RESET_GAP = 0.5;
   private static final double ACCEL_TAU = 0.03;
   private static final double DEMAND_TAU = 0.1;
   private static final double SPEED_TAU = 0.1;
   private static final double FULL_ACCEL = 3.0;
   private static final double RESISTANCE = 0.07;
   private static final double TURN_SHARE = 0.45;
   private static final double TURN_RATE = 0.35;
   private static final double CENTRIFUGAL = 0.2;
   private static final double MAX_ACCEL = 30.0;
   private static final double MAX_ALPHA = 40.0;
   private static final double MAX_APPARENT = 29.41995;
   private static final double LONGEST_SPAN;
   private static final double OFFSET;
   private final String hullId;
   private final String[][] wheelIds = new String[2][11];
   private final Bmp2Belt.Side[] sides = new Bmp2Belt.Side[]{new Bmp2Belt.Side(), new Bmp2Belt.Side()};
   private final double[] rhs = new double[NODES];
   private final double[] cp = new double[NODES];
   private final double[] dp = new double[NODES];
   private boolean started;
   private double time;
   private double beltSpeed;
   private WorldSnapshot last;
   private Vec3 velocity = Vec3.ZERO;
   private Vec3 omega = Vec3.ZERO;
   private Vec3 accel = Vec3.ZERO;
   private Vec3 alpha = Vec3.ZERO;
   private double gy;
   private double gz;
   private double wx;
   private double wy;
   private double wz;
   private double ax;
   private double ay;
   private double az;
   private double cx;
   private double cy;
   private double cz;

   public Bmp2Belt(String rigId) {
      this.hullId = rigId + "/hull";

      for (int side = 0; side < 2; side++) {
         for (int w = 0; w < 11; w++) {
            this.wheelIds[side][w] = rigId + "/roller/" + side + "/" + w;
         }
      }
   }

   public void advance(WorldSnapshot frame) {
      if (frame != this.last) {
         BodyState hull = frame.bodies().get(this.hullId);
         if (hull == null) {
            throw new IllegalArgumentException("Belt hull missing from the frame");
         } else {
            double now = frame.time();
            this.read(frame, hull);
            if (this.started && !(now < this.time - 0.5) && !(now > this.time + 0.5)) {
               double dt = now - this.time;
               if (dt >= 0.006666666666666667) {
                  this.integrate(hull, dt);
                  this.time = now;
               } else {
                  for (Bmp2Belt.Side side : this.sides) {
                     copy(side.toZ, side.fromZ);
                     copy(side.toY, side.fromY);
                     side.phase = side.phaseTo;
                     this.sample(side, 1.0);
                     this.finish(side);
                  }
               }

               this.last = frame;
            } else {
               this.settle(frame, hull);
               this.time = now;
               this.started = true;
               this.last = frame;
            }
         }
      }
   }

   private void read(WorldSnapshot frame, BodyState hull) {
      Quat inverse = hull.rotation().conjugate();

      for (int side = 0; side < 2; side++) {
         Bmp2Belt.Side s = this.sides[side];

         for (int w = 0; w < 11; w++) {
            BodyState body = frame.bodies().get(this.wheelIds[side][w]);
            if (body == null) {
               throw new IllegalArgumentException("Belt wheel missing from the frame");
            }

            Vec3 local = inverse.rotate(body.position().subtract(hull.position()));
            s.toZ[w] = local.z();
            s.toY[w] = local.y();
         }

         Quat spin = inverse.multiply(frame.bodies().get(this.wheelIds[side][2]).rotation());
         s.phaseTo = 2.0 * Math.atan2(spin.x(), spin.w()) * 15.0 / (Math.PI * 2);
      }
   }

   private static void copy(double[] from, double[] to) {
      System.arraycopy(from, 0, to, 0, from.length);
   }

   private void settle(WorldSnapshot frame, BodyState hull) {
      this.velocity = hull.linearVelocity();
      this.omega = hull.angularVelocity();
      this.accel = this.alpha = Vec3.ZERO;
      this.beltSpeed = 0.0;
      this.loads(hull, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO);

      for (Bmp2Belt.Side side : this.sides) {
         copy(side.toZ, side.fromZ);
         copy(side.toY, side.fromY);
         side.phase = side.stepPhase = side.phaseTo;
         side.demand = 0.0;
         side.tension = 16000.0;
         Arrays.fill(side.q, 0.0);
         Arrays.fill(side.w, 0.0);
      }

      for (int i = 0; i < 60.0; i++) {
         for (int k = 0; k < 2; k++) {
            Bmp2Belt.Side side = this.sides[k];
            this.sample(side, 1.0);
            this.solve(side, 0.016666666666666666, k == 0 ? 1.69459 : -1.69459, 20.0);
         }
      }

      for (int k = 0; k < 2; k++) {
         Arrays.fill(this.sides[k].w, 0.0);
         this.sample(this.sides[k], 1.0);
         this.finish(this.sides[k]);
      }
   }

   private void integrate(BodyState hull, double dt) {
      Quat rotation = hull.rotation();
      Vec3 linear = hull.linearVelocity();
      Vec3 angular = hull.angularVelocity();
      double blend = 1.0 - Math.exp(-dt / 0.03);
      this.accel = limit(this.accel.add(linear.subtract(this.velocity).multiply(1.0 / dt).subtract(this.accel).multiply(blend)), 30.0);
      this.alpha = limit(this.alpha.add(angular.subtract(this.omega).multiply(1.0 / dt).subtract(this.alpha).multiply(blend)), 40.0);
      this.velocity = linear;
      this.omega = angular;
      this.loads(hull, this.accel, this.alpha, angular);
      Vec3 forward = rotation.rotate(Vec3.Z);
      double speed = linear.dot(forward);
      double drive = Math.max(0.0, Math.min(1.0, (Math.max(Math.abs(speed), this.beltSpeed) - 0.25) / 0.5));
      double common = this.accel.dot(forward) * drive / 3.0 + 9.80665 * forward.y() / 3.0 + 0.07 * Math.tanh(speed / 1.5);
      double turn = drive * 0.45 * Math.tanh(rotation.conjugate().rotate(angular).y() / 0.35);
      double follow = 1.0 - Math.exp(-dt / 0.1);
      double moving = 0.0;

      for (int k = 0; k < 2; k++) {
         Bmp2Belt.Side s = this.sides[k];
         double d = s.phaseTo - s.stepPhase;
         d -= 15.0 * Math.rint(d / 15.0);
         moving += Math.abs(d) * 0.175 / dt / 2.0;
         s.stepPhase = s.phaseTo;
         double target = Math.max(-1.0, Math.min(1.0, common + (k == 0 ? -turn : turn)));
         s.demand = s.demand + (target - s.demand) * follow;
      }

      this.beltSpeed = this.beltSpeed + (moving - this.beltSpeed) * (1.0 - Math.exp(-dt / 0.1));
      int steps = Math.max(1, Math.min(8, (int)Math.ceil(dt / 0.011111111111111112)));
      double h = dt / steps;

      for (int k = 0; k < 2; k++) {
         Bmp2Belt.Side s = this.sides[k];
         double d = s.demand;
         double t = d >= 0.0 ? 16000.0 * Math.pow(0.3125, Math.min(1.0, d)) : 16000.0 * Math.pow(2.5, Math.min(1.0, -d));
         s.tension = Math.max(5000.0, t - 8.123697478991598 * this.beltSpeed * this.beltSpeed);

         for (int n = 1; n <= steps; n++) {
            double a = (double)n / steps;

            for (int w = 0; w < 11; w++) {
               s.path.cz[w] = s.fromZ[w] + (s.toZ[w] - s.fromZ[w]) * a;
               s.path.cy[w] = s.fromY[w] + (s.toY[w] - s.fromY[w]) * a;
            }

            this.sample(s, a);
            this.solve(s, h, k == 0 ? 1.69459 : -1.69459, 4.0);
         }

         copy(s.toZ, s.fromZ);
         copy(s.toY, s.fromY);
         s.phase = s.phaseTo;
         this.finish(s);
      }
   }

   private static Vec3 limit(Vec3 v, double max) {
      double l = v.length();
      return l > max ? v.multiply(max / l) : v;
   }

   private void loads(BodyState hull, Vec3 acceleration, Vec3 angularAcceleration, Vec3 rate) {
      Quat inverse = hull.rotation().conjugate();
      Vec3 g = inverse.rotate(new Vec3(0.0, -9.80665, 0.0).subtract(acceleration));
      Vec3 w = inverse.rotate(rate);
      Vec3 a = inverse.rotate(angularAcceleration);
      this.gy = g.y();
      this.gz = g.z();
      this.wx = w.x();
      this.wy = w.y();
      this.wz = w.z();
      this.ax = a.x();
      this.ay = a.y();
      this.az = a.z();
      Vec3 c = inverse.rotate(hull.centerOfMass().subtract(hull.position()));
      this.cx = c.x();
      this.cy = c.y();
      this.cz = c.z();
   }

   private void sample(Bmp2Belt.Side s, double alpha) {
      Bmp2Belt.Path p = s.path;
      if (alpha == 1.0) {
         for (int w = 0; w < 11; w++) {
            p.cz[w] = s.toZ[w];
            p.cy[w] = s.toY[w];
         }
      }

      p.build();
      s.spacing = p.perimeter / NODES;
      double origin = p.anchor() + OFFSET;

      for (int j = 0; j < NODES; j++) {
         p.at(origin - j * s.spacing);
         s.baseZ[j] = p.z;
         s.baseY[j] = p.y;
         s.outZ[j] = p.oz;
         s.outY[j] = p.oy;
         s.seg[j] = p.seg;
         s.along[j] = p.u;
      }
   }

   private void solve(Bmp2Belt.Side s, double h, double sideX, double damping) {
      int first = 0;

      for (int j = 0; j < NODES; j++) {
         if (s.seg[j] < 0) {
            first = j;
            break;
         }
      }

      int k = 0;

      while (k < NODES) {
         int i = (first + k) % NODES;
         if (s.seg[i] < 0) {
            s.q[i] = 0.0;
            s.w[i] = 0.0;
            k++;
         } else {
            int m = s.seg[i];
            int len = 1;

            while (k + len < NODES && s.seg[(first + k + len) % NODES] == m) {
               len++;
            }

            this.stretch(s, first + k, len, m, h, sideX, damping);
            k += len;
         }
      }
   }

   private void stretch(Bmp2Belt.Side s, int start, int len, int m, double h, double sideX, double damping) {
      double tension = m >= 7 ? s.tension : 40000.0;
      double beta = h * h * tension / (40.61848739495799 * s.spacing * s.spacing);
      double diag = 1.0 + 2.0 * beta;
      double length = s.path.length(m);
      double scale = 0.05 * (length / LONGEST_SPAN) * (length / LONGEST_SPAN);

      for (int n = 0; n < len; n++) {
         int i = (start + n) % NODES;
         double rx = sideX - this.cx;
         double ry = s.baseY[i] - this.cy;
         double rz = s.baseZ[i] - this.cz;
         double ux = this.wy * rz - this.wz * ry;
         double uy = this.wz * rx - this.wx * rz;
         double uz = this.wx * ry - this.wy * rx;
         double fy = Math.max(-29.41995, Math.min(29.41995, this.gy - (this.az * rx - this.ax * rz) - (this.wz * ux - this.wx * uz)));
         double fz = Math.max(-29.41995, Math.min(29.41995, this.gz - (this.ax * ry - this.ay * rx) - (this.wx * uy - this.wy * ux)));
         double hang = -(fz * s.outZ[i] + fy * s.outY[i]);
         this.rhs[n] = s.q[i] + h * s.w[i] * (1.0 - damping * h) + h * h * hang;
      }

      this.cp[0] = -beta / diag;
      this.dp[0] = this.rhs[0] / diag;

      for (int n = 1; n < len; n++) {
         double denominator = diag + beta * this.cp[n - 1];
         this.cp[n] = -beta / denominator;
         this.dp[n] = (this.rhs[n] + beta * this.dp[n - 1]) / denominator;
      }

      double next = 0.0;

      for (int n = len - 1; n >= 0; n--) {
         int i = (start + n) % NODES;
         double x = this.dp[n] - this.cp[n] * next;
         next = x;
         double f = length > 0.0 ? Math.max(0.0, Math.min(1.0, s.along[i] / length)) : 0.0;
         double cap = scale * 4.0 * f * (1.0 - f);
         double value = Math.max(0.0, Math.min(cap, x));
         s.w[i] = (value - s.q[i]) / h;
         s.q[i] = value;
      }
   }

   private void finish(Bmp2Belt.Side s) {
      for (int j = 0; j < NODES; j++) {
         s.posZ[j] = s.baseZ[j] - s.q[j] * s.outZ[j];
         s.posY[j] = s.baseY[j] - s.q[j] * s.outY[j];
      }

      for (int j = 0; j < NODES; j++) {
         int k = (j + 1) % NODES;
         s.padZ[j] = 0.5 * (s.posZ[j] + s.posZ[k]);
         s.padY[j] = 0.5 * (s.posY[j] + s.posY[k]);
         s.padAngle[j] = Math.atan2(-(s.posY[k] - s.posY[j]), s.posZ[k] - s.posZ[j]);
      }
   }

   public Bmp2TrackVisual.Pose pose(WorldSnapshot frame, int side, int index) {
      this.advance(frame);
      Bmp2Belt.Side s = this.sides[side];
      double at = ((index + s.phase) % NODES + NODES) % NODES;
      int j = (int)Math.floor(at) % NODES;
      int k = (j + 1) % NODES;
      double f = at - Math.floor(at);
      double turn = s.padAngle[k] - s.padAngle[j];
      turn -= (Math.PI * 2) * Math.rint(turn / (Math.PI * 2));
      return new Bmp2TrackVisual.Pose(
         new Vec3(side == 0 ? 1.69459 : -1.69459, s.padY[j] + (s.padY[k] - s.padY[j]) * f, s.padZ[j] + (s.padZ[k] - s.padZ[j]) * f),
         Quat.axisAngle(Vec3.X, s.padAngle[j] + turn * f)
      );
   }

   public Vec3 node(int side, int index) {
      Bmp2Belt.Side s = this.sides[side];
      return new Vec3(side == 0 ? 1.69459 : -1.69459, s.posY[index], s.posZ[index]);
   }

   public double sag(int side) {
      Bmp2Belt.Side s = this.sides[side];
      double max = 0.0;

      for (int j = 0; j < NODES; j++) {
         if (s.seg[j] >= 7) {
            max = Math.max(max, s.q[j]);
         }
      }

      return max;
   }

   public double span(int side) {
      Bmp2Belt.Side s = this.sides[side];
      double max = 0.0;

      for (int j = 0; j < NODES; j++) {
         if (s.seg[j] == 9) {
            max = Math.max(max, s.q[j]);
         }
      }

      return max;
   }

   public double tension(int side) {
      return this.sides[side].tension;
   }

   public double demand(int side) {
      return this.sides[side].demand;
   }

   public double spacing(int side) {
      return this.sides[side].spacing;
   }

   public double phase(int side) {
      return this.sides[side].phase;
   }

   static {
      for (int w = 0; w < 11; w++) {
         RHO[w] = Math.hypot(Bmp2Spec.loop().rollers().get(w).radius() + 0.038, 0.0875);
      }

      Bmp2Belt.Path path = new Bmp2Belt.Path();
      TrackLoop.Layout loop = Bmp2Spec.loop();

      for (int w = 0; w < 11; w++) {
         path.cz[w] = loop.rollers().get(w).center().z();
         path.cy[w] = loop.rollers().get(w).center().y();
      }

      path.build();
      double longest = 0.0;

      for (int m = 7; m < 11; m++) {
         longest = Math.max(longest, path.length(m));
      }

      LONGEST_SPAN = longest;
      Vec3 pin = loop.links().get(0).first();
      double best = Double.MAX_VALUE;
      double station = 0.0;

      for (double s = 0.0; s < path.perimeter; s += 0.001) {
         path.at(s);
         double d = Math.hypot(path.z - pin.z(), path.y - pin.y());
         if (d < best) {
            best = d;
            station = s;
         }
      }

      OFFSET = station - path.anchor();
   }

   private static final class Path {
      final double[] cz = new double[11];
      final double[] cy = new double[11];
      private final double[] nz = new double[11];
      private final double[] ny = new double[11];
      private final double[] arcStart = new double[11];
      private final double[] arcLen = new double[11];
      private final double[] kz = new double[11];
      private final double[] ky = new double[11];
      private final boolean[] corner = new boolean[11];
      private final double[] sz = new double[11];
      private final double[] sy = new double[11];
      private final double[] segLen = new double[11];
      private final double[] start = new double[23];
      double perimeter;
      double z;
      double y;
      double oz;
      double oy;
      double u;
      int seg;

      void build() {
         for (int m = 0; m < 11; m++) {
            int a = Bmp2Belt.ORDER[m];
            int b = Bmp2Belt.ORDER[(m + 1) % 11];
            double dz = this.cz[b] - this.cz[a];
            double dy = this.cy[b] - this.cy[a];
            double d = Math.hypot(dz, dy);
            double ez = dz / d;
            double ey = dy / d;
            double s = Math.max(-0.999, Math.min(0.999, (Bmp2Belt.RHO[a] - Bmp2Belt.RHO[b]) / d));
            double c = Math.sqrt(1.0 - s * s);
            this.nz[m] = ey * c + ez * s;
            this.ny[m] = -ez * c + ey * s;
         }

         for (int m = 0; m < 11; m++) {
            int p = (m + 11 - 1) % 11;
            int w = Bmp2Belt.ORDER[m];
            double iz = this.nz[p];
            double iy = this.ny[p];
            double oz = this.nz[m];
            double oy = this.ny[m];
            double turn = Math.atan2(iz * oy - iy * oz, iz * oz + iy * oy);
            if (turn >= 0.0) {
               this.corner[m] = false;
               this.arcStart[m] = Math.atan2(iy, iz);
               this.arcLen[m] = turn * Bmp2Belt.RHO[w];
            } else {
               this.corner[m] = true;
               this.arcLen[m] = 0.0;
               double k = Bmp2Belt.RHO[w] / (1.0 + iz * oz + iy * oy);
               this.kz[m] = this.cz[w] + (iz + oz) * k;
               this.ky[m] = this.cy[w] + (iy + oy) * k;
            }
         }

         double at = 0.0;

         for (int mx = 0; mx < 11; mx++) {
            int w = Bmp2Belt.ORDER[mx];
            int n = (mx + 1) % 11;
            int x = Bmp2Belt.ORDER[n];
            double tz = -this.ny[mx];
            double ty = this.nz[mx];
            double bz = this.corner[mx] ? this.kz[mx] : this.cz[w] + Bmp2Belt.RHO[w] * this.nz[mx];
            double by = this.corner[mx] ? this.ky[mx] : this.cy[w] + Bmp2Belt.RHO[w] * this.ny[mx];
            double ez = this.corner[n] ? this.kz[n] : this.cz[x] + Bmp2Belt.RHO[x] * this.nz[mx];
            double ey = this.corner[n] ? this.ky[n] : this.cy[x] + Bmp2Belt.RHO[x] * this.ny[mx];
            this.sz[mx] = bz;
            this.sy[mx] = by;
            this.segLen[mx] = Math.max(0.0, (ez - bz) * tz + (ey - by) * ty);
            this.start[2 * mx] = at;
            at += this.arcLen[mx];
            this.start[2 * mx + 1] = at;
            at += this.segLen[mx];
         }

         this.start[22] = at;
         this.perimeter = at;
      }

      double length(int segment) {
         return this.segLen[segment];
      }

      double anchor() {
         return this.start[15];
      }

      void at(double s) {
         s %= this.perimeter;
         if (s < 0.0) {
            s += this.perimeter;
         }

         int k = 0;

         while (k < 21 && s >= this.start[k + 1]) {
            k++;
         }

         int m = k >> 1;
         if ((k & 1) == 0) {
            int w = Bmp2Belt.ORDER[m];
            double theta = this.arcStart[m] + (s - this.start[k]) / Bmp2Belt.RHO[w];
            double c = Math.cos(theta);
            double n = Math.sin(theta);
            this.z = this.cz[w] + Bmp2Belt.RHO[w] * c;
            this.y = this.cy[w] + Bmp2Belt.RHO[w] * n;
            this.oz = c;
            this.oy = n;
            this.seg = -1;
            this.u = 0.0;
         } else {
            double t = s - this.start[k];
            this.z = this.sz[m] - this.ny[m] * t;
            this.y = this.sy[m] + this.nz[m] * t;
            this.oz = this.nz[m];
            this.oy = this.ny[m];
            this.seg = m;
            this.u = t;
         }
      }
   }

   private static final class Side {
      final Bmp2Belt.Path path = new Bmp2Belt.Path();
      final double[] fromZ = new double[11];
      final double[] fromY = new double[11];
      final double[] toZ = new double[11];
      final double[] toY = new double[11];
      final double[] q = new double[Bmp2Belt.NODES];
      final double[] w = new double[Bmp2Belt.NODES];
      final double[] baseZ = new double[Bmp2Belt.NODES];
      final double[] baseY = new double[Bmp2Belt.NODES];
      final double[] outZ = new double[Bmp2Belt.NODES];
      final double[] outY = new double[Bmp2Belt.NODES];
      final double[] along = new double[Bmp2Belt.NODES];
      final int[] seg = new int[Bmp2Belt.NODES];
      final double[] posZ = new double[Bmp2Belt.NODES];
      final double[] posY = new double[Bmp2Belt.NODES];
      final double[] padZ = new double[Bmp2Belt.NODES];
      final double[] padY = new double[Bmp2Belt.NODES];
      final double[] padAngle = new double[Bmp2Belt.NODES];
      double phase;
      double phaseTo;
      double stepPhase;
      double demand;
      double tension = 16000.0;
      double spacing;
   }
}
