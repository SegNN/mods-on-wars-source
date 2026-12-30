package ivf.physics.tracks;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.List;

public final class QmpTread {
   static final double[] REST_Y = new double[]{0.6338, 0.6338, 0.6338, 0.6338, 0.6338, 0.6338, 1.1434, 1.4448, 1.4448, 1.4448, 1.2323};
   static final double[] REST_Z = new double[]{2.6795, 1.867, 1.0545, 0.242, -0.6643, -1.5643, -2.4001, -1.2697, 0.6678, 2.2303, 3.6365};
   public static final double[] RADIUS = new double[]{0.4282, 0.4282, 0.4282, 0.4282, 0.4282, 0.4282, 0.4902, 0.1591, 0.1591, 0.1591, 0.3094};
   public static final double SPACING = 0.285;
   public static final double THICKNESS = 0.078125;
   public static final double HALF_WIDTH = 0.176343;
   public static final double MODEL_LENGTH = 0.3125;
   public static final double DROOP = 70.0;
   public static final QmpTread.Spec BMP2 = new QmpTread.Spec(REST_Y, REST_Z, RADIUS, 0.285, 0.078125, 0.176343, 0.3125, 70.0, 6, 2);
   private static final double ARC_STEP = Math.toRadians(4.0);
   private static final double LOOP_ARC = 250.0;
   private static final int PASSES = 96;
   private static final QmpTread.Rest REST = rest(BMP2);
   public static final int LINKS;
   public static final double REST_SPACING = REST.spacing;
   private final QmpTread.Spec spec;
   private final int links;
   private final String hullId;
   private final String[][] wheelIds;
   private final QmpTread.Side[] sides;
   private WorldSnapshot last;
   private double time = Double.NaN;

   public QmpTread(String rigId) {
      this(rigId, BMP2);
   }

   public QmpTread(String rigId, QmpTread.Spec spec) {
      this.spec = spec;
      this.links = spec == BMP2 ? LINKS : rest(spec).links;
      this.hullId = rigId + "/hull";
      this.wheelIds = new String[2][spec.wheels()];
      this.sides = new QmpTread.Side[]{new QmpTread.Side(spec, this.links), new QmpTread.Side(spec, this.links)};

      for (int side = 0; side < 2; side++) {
         for (int w = 0; w < spec.wheels(); w++) {
            this.wheelIds[side][w] = rigId + "/roller/" + side + "/" + w;
         }
      }
   }

   private ru.front.field.TrackSurface surface;
   private double[] supports;
   private ru.front.field.TreadFit contactFit;
   public void bindGround(ru.front.field.TrackSurface value){this.surface=value;}

   /** Native low-cost IVF route. Preserve the upper return and the roller phase,
    * but fit the bottom pins to the true collision surface across the full width. */
   private void onTerrain(QmpTread.Side s,BodyState hull){
      if(surface==null)return;
      Vec3 up=hull.rotation().rotate(Vec3.Y);
      if(up.y()<.55)return;
      int n=s.jy.length;
      if(supports==null||supports.length!=n)supports=new double[n];
      double hi=-1e9,lo=1e9;
      for(double p:s.jy){hi=Math.max(hi,p);lo=Math.min(lo,p);}
      Vec3 cross=hull.rotation().rotate(Vec3.X).multiply(this.spec.halfWidth()*.94);
      double skin=.53*this.spec.thickness();
      for(int i=0;i<n;i++){
         supports[i]=Double.NEGATIVE_INFINITY;
         if(s.jy[i]>lo+.62*(hi-lo))continue;
         Vec3 v=hull.worldPoint(new Vec3(s.x,s.jy[i],s.jz[i]));
         double y=v.y();
         for(int j=-1;j<=1;j++){
            double top=surface.height(v.x()+cross.x()*j,v.z()+cross.z()*j,y+1.04,y-.16);
            supports[i]=Math.max(supports[i],s.jy[i]+(top-y-cross.y()*j+skin)/up.y());
         }
      }
      for(int sign:new int[]{1,-1}){
         int a=sign>0?0:n-1;
         for(int c=0;c<2*n;c++){
            int b=(a+sign+n)%n;
            if(s.jy[a]<lo+.62*(hi-lo)&&s.jy[b]<lo+.62*(hi-lo))
               supports[b]=Math.max(supports[b],supports[a]-.65*Math.abs(s.jz[b]-s.jz[a]));
            a=b;
         }
      }
      for(int i=0;i<n;i++)s.jy[i]=Math.max(s.jy[i],supports[i]);
      for(int i=0;i<n;i++){
         int j=(i+1)%n;
         double angle=Math.atan2(s.jy[j]-s.jy[i],s.jz[i]-s.jz[j]);
         s.poses[i]=new Pose(new Vec3(s.x,(s.jy[i]+s.jy[j])*.5,(s.jz[i]+s.jz[j])*.5),Quat.axisAngle(Vec3.X,angle));
      }
      if(contactFit==null)contactFit=new ru.front.field.TreadFit(n);
      contactFit.begin();
      for(int i=0;i<n;i++){
         var pose=s.poses[i];
         if(pose.position().y()>lo+.78*(hi-lo))continue;
         contactFit.contact(i,surface,hull.worldPoint(pose.position()),hull.rotation().multiply(pose.rotation()),
             spec.halfWidth(),spec.thickness()*.5,spec.spacing()*.48,-1);
      }
      contactFit.solve(spec.spacing(),-1);
      Quat inverse=hull.rotation().conjugate();
      for(int i=0;i<n;i++){
         var delta=contactFit.offset(i);
         if(delta.position().y()>0){
            var pose=s.poses[i];
            s.poses[i]=new Pose(pose.position().add(inverse.rotate(delta.position())),pose.rotation().multiply(delta.rotation()));
         }
      }
   }

   public int links() {
      return this.links;
   }

   public static int links(QmpTread.Spec spec) {
      return spec == BMP2 ? LINKS : rest(spec).links;
   }

   public QmpTread.Pose pose(WorldSnapshot frame, int side, int index) {
      this.advance(frame);
      return this.sides[side].poses[index];
   }

   public QmpTread.Pose[] strip(WorldSnapshot frame, int side) {
      this.advance(frame);
      return thrown(this.sides[side], this.spec.spacing());
   }

   public int underWheels(WorldSnapshot frame, int side) {
      this.advance(frame);
      QmpTread.Side s = this.sides[side];
      QmpTread.Pose[] strip = thrown(s, this.spec.spacing());
      double rear = Double.MAX_VALUE;

      for (int w = 0; w < this.spec.roadWheels(); w++) {
         rear = Math.min(rear, s.cz[w]);
      }

      int count = 0;

      for (QmpTread.Pose p : strip) {
         if (p.position().z() >= rear) {
            count++;
         }
      }

      return count;
   }

   public QmpTread.Spec spec() {
      return this.spec;
   }

   static QmpTread.Pose[] anchor(BodyState hull, QmpTread.Pose[] local) {
      QmpTread.Pose[] out = new QmpTread.Pose[local.length];

      for (int i = 0; i < out.length; i++) {
         out[i] = new QmpTread.Pose(hull.position().add(hull.rotation().rotate(local[i].position())), hull.rotation().multiply(local[i].rotation()));
      }

      return out;
   }

   public static QmpTread.Pose[] relative(BodyState hull, QmpTread.Pose[] world) {
      Quat inverse = hull.rotation().conjugate();
      QmpTread.Pose[] out = new QmpTread.Pose[world.length];

      for (int i = 0; i < out.length; i++) {
         out[i] = new QmpTread.Pose(inverse.rotate(world[i].position().subtract(hull.position())), inverse.multiply(world[i].rotation()));
      }

      return out;
   }

   static QmpTread.Pose[] thrown(QmpTread.Side s, double spacing) {
      QmpTread.Pose low = s.poses[0];
      double front = Double.NEGATIVE_INFINITY;

      for (QmpTread.Pose p : s.poses) {
         if (p.position().y() < low.position().y()) {
            low = p;
         }
      }

      for (QmpTread.Pose px : s.poses) {
         if (px.position().y() < low.position().y() + 0.06) {
            front = Math.max(front, px.position().z());
         }
      }

      double pitch = s.poses.length < 2 ? spacing : s.poses[0].position().subtract(s.poses[1].position()).length();
      if (!(pitch > 0.05) || !(pitch < 1.0)) {
         pitch = spacing;
      }

      QmpTread.Pose[] out = new QmpTread.Pose[s.poses.length];

      for (int i = 0; i < out.length; i++) {
         out[i] = new QmpTread.Pose(new Vec3(low.position().x(), low.position().y(), front - i * pitch), low.rotation());
      }

      return out;
   }

   public double travel(int side) {
      return this.sides[side].travel;
   }

   public Vec3 joint(int side, int index) {
      QmpTread.Side s = this.sides[side];
      return new Vec3(s.x, s.jy[index], s.jz[index]);
   }

   public double cut(int side) {
      return this.sides[side].cut;
   }

   public void advance(WorldSnapshot frame) {
      if (frame != this.last) {
         BodyState hull = frame.bodies().get(this.hullId);
         if (hull == null) {
            throw new IllegalArgumentException("Tread hull missing from the frame");
         } else {
            boolean reset = Double.isNaN(this.time) || Math.abs(frame.time() - this.time) > 1.0;
            this.time = frame.time();
            this.last = frame;
            Quat inverse = hull.rotation().conjugate();
            int roads = this.spec.roadWheels();
            int travelWheel = this.spec.travelWheel();

            for (int k = 0; k < 2; k++) {
               QmpTread.Side s = this.sides[k];
               double x = 0.0;

               for (int w = 0; w < this.spec.wheels(); w++) {
                  BodyState body = frame.bodies().get(this.wheelIds[k][w]);
                  if (body == null) {
                     throw new IllegalArgumentException("Tread wheel missing from the frame");
                  }

                  Vec3 local = inverse.rotate(body.position().subtract(hull.position()));
                  s.cy[w] = local.y();
                  s.cz[w] = local.z();
                  if (w < roads) {
                     x += local.x();
                  }
               }

               s.x = x / roads;
               Quat spin = inverse.multiply(frame.bodies().get(this.wheelIds[k][travelWheel]).rotation());
               double angle = 2.0 * Math.atan2(spin.x(), spin.w());
               if (reset || Double.isNaN(s.angle)) {
                  s.angle = angle;
               }

               double delta = angle - s.angle;
               delta -= (Math.PI * 2) * Math.rint(delta / (Math.PI * 2));
               s.travel = s.travel + delta * (this.spec.radius()[travelWheel] + this.spec.thickness());
               s.angle = angle;
               layout(s);
               onTerrain(s,hull);
            }
         }
      }
   }

   static QmpTread.Side solve(double[] cy, double[] cz, double travel) {
      return solve(BMP2, cy, cz, travel);
   }

   static QmpTread.Side solve(QmpTread.Spec spec, double[] cy, double[] cz, double travel) {
      QmpTread.Side s = new QmpTread.Side(spec, links(spec));
      System.arraycopy(cy, 0, s.cy, 0, spec.wheels());
      System.arraycopy(cz, 0, s.cz, 0, spec.wheels());
      s.travel = travel;
      layout(s);
      return s;
   }

   private static void layout(QmpTread.Side s) {
      QmpTread.Spec spec = s.spec;
      int count = s.jy.length;
      double top = Double.POSITIVE_INFINITY;

      for (int w = spec.roadWheels(); w < spec.wheels(); w++) {
         top = Math.min(top, s.cy[w] + spec.radius()[w]);
      }

      for (int w = 0; w < spec.roadWheels(); w++) {
         s.cy[w] = Math.min(s.cy[w], top - spec.radius()[w]);
      }

      double[] route = route(spec, s.cy, s.cz);
      int n = route.length / 2;
      double[] distance = new double[n + 1];

      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         distance[i + 1] = distance[i] + Math.hypot(route[2 * j] - route[2 * i], route[2 * j + 1] - route[2 * i + 1]);
      }

      double length = distance[n];
      double pitch = length / count;
      double phase = s.travel / pitch;
      phase -= Math.floor(phase);
      if (phase >= 1.0) {
         phase = 0.0;
      }

      int segment = 0;

      for (int i = 0; i < count; i++) {
         double at = (i + phase) * pitch;
         at -= length * Math.floor(at / length);
         if (at < distance[segment]) {
            segment = 0;
         }

         while (segment < n - 1 && distance[segment + 1] < at) {
            segment++;
         }

         int b = (segment + 1) % n;
         double span = distance[segment + 1] - distance[segment];
         double t = span > 1.0E-12 ? (at - distance[segment]) / span : 0.0;
         s.jy[i] = route[2 * segment] + (route[2 * b] - route[2 * segment]) * t;
         s.jz[i] = route[2 * segment + 1] + (route[2 * b + 1] - route[2 * segment + 1]) * t;
      }

      clearWheels(s, pitch);
      s.cut = 0.0;
      double[] radius = spec.radius();

      for (int i = 0; i < count; i++) {
         int j = (i + 1) % count;
         double dy = s.jy[j] - s.jy[i];
         double dz = s.jz[j] - s.jz[i];
         double len2 = Math.max(1.0E-12, dy * dy + dz * dz);

         for (int w = 0; w < spec.wheels(); w++) {
            double t = Math.max(0.0, Math.min(1.0, ((s.cy[w] - s.jy[i]) * dy + (s.cz[w] - s.jz[i]) * dz) / len2));
            s.cut = Math.max(s.cut, radius[w] - Math.hypot(s.jy[i] + dy * t - s.cy[w], s.jz[i] + dz * t - s.cz[w]));
         }
      }

      for (int i = 0; i < count; i++) {
         int j = (i + 1) % count;
         double dy = s.jy[j] - s.jy[i];
         double dz = s.jz[j] - s.jz[i];
         double angle = Math.atan2(dy, -dz);
         s.poses[i] = new QmpTread.Pose(new Vec3(s.x, (s.jy[i] + s.jy[j]) * 0.5, (s.jz[i] + s.jz[j]) * 0.5), Quat.axisAngle(Vec3.X, angle));
      }
   }

   private static void clearWheels(QmpTread.Side s, double pitch) {
      double maxLength = pitch * 2.0;
      QmpTread.Spec spec = s.spec;
      int count = s.jy.length;
      double thickness = spec.thickness();
      double[] radius = spec.radius();

      for (int pass = 0; pass < 96; pass++) {
         double largest = 0.0;

         for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            double dy = s.jy[j] - s.jy[i];
            double dz = s.jz[j] - s.jz[i];
            double length = Math.hypot(dy, dz);
            if (length > maxLength) {
               double c = (length - maxLength) / length * 0.5;
               s.jy[i] = s.jy[i] + dy * c;
               s.jz[i] = s.jz[i] + dz * c;
               s.jy[j] = s.jy[j] - dy * c;
               s.jz[j] = s.jz[j] - dz * c;
               largest = Math.max(largest, length - maxLength);
            }
         }

         for (int ix = 0; ix < count; ix++) {
            int j = (ix + 1) % count;

            for (int w = 0; w < spec.wheels(); w++) {
               double r = radius[w];
               double reach = r + thickness + 0.001;
               if (!(s.cy[w] < Math.min(s.jy[ix], s.jy[j]) - reach)
                  && !(s.cy[w] > Math.max(s.jy[ix], s.jy[j]) + reach)
                  && !(s.cz[w] < Math.min(s.jz[ix], s.jz[j]) - reach)
                  && !(s.cz[w] > Math.max(s.jz[ix], s.jz[j]) + reach)) {
                  double dy = s.jy[j] - s.jy[ix];
                  double dz = s.jz[j] - s.jz[ix];
                  double length = Math.hypot(dy, dz);
                  if (!(length < 1.0E-9)) {
                     double inY = -dz / length;
                     double inZ = dy / length;
                     double t = Math.max(0.0, Math.min(1.0, ((s.cy[w] - s.jy[ix]) * dy + (s.cz[w] - s.jz[ix]) * dz) / (length * length)));
                     double meshY = Math.max(-thickness, Math.min(0.0, (s.cy[w] - s.jy[ix]) * inY + (s.cz[w] - s.jz[ix]) * inZ));
                     double ny = s.jy[ix] + dy * t + meshY * inY - s.cy[w];
                     double nz = s.jz[ix] + dz * t + meshY * inZ - s.cz[w];
                     double d = Math.hypot(ny, nz);
                     double penetration = r + 0.001 - d;
                     if (!(penetration <= 1.0E-7)) {
                        if (d < 1.0E-9) {
                           ny = -inY;
                           nz = -inZ;
                           d = 1.0;
                        }

                        double w0 = 1.0 - t;
                        double inverse = 1.0 / (w0 * w0 + t * t);
                        double py = ny / d * penetration * inverse;
                        double pz = nz / d * penetration * inverse;
                        s.jy[ix] = s.jy[ix] + py * w0;
                        s.jz[ix] = s.jz[ix] + pz * w0;
                        s.jy[j] = s.jy[j] + py * t;
                        s.jz[j] = s.jz[j] + pz * t;
                        largest = Math.max(largest, penetration);
                     }
                  }
               }
            }
         }

         for (int ix = 0; ix < count; ix++) {
            double lift = floor(s, s.jz[ix], pitch) - s.jy[ix];
            if (lift > 0.0) {
               s.jy[ix] = s.jy[ix] + lift;
               largest = Math.max(largest, lift);
            }
         }

         if (largest < 1.0E-6) {
            break;
         }
      }
   }

   private static double floor(QmpTread.Side s, double z, double pitch) {
      double[] radius = s.spec.radius();
      int last = s.spec.roadWheels() - 1;
      double front = s.cy[0] - radius[0];
      double rear = s.cy[last] - radius[last];
      if (z >= s.cz[0]) {
         return front;
      } else if (z >= s.cz[0] - pitch) {
         return Math.min(front, lerp(s.cy[1] - radius[1], front, (z - s.cz[1]) / (s.cz[0] - s.cz[1])));
      } else if (z <= s.cz[last]) {
         return rear;
      } else {
         return z <= s.cz[last] + pitch
            ? Math.min(rear, lerp(s.cy[last - 1] - radius[last - 1], rear, (z - s.cz[last - 1]) / (s.cz[last] - s.cz[last - 1])))
            : Double.NaN;
      }
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   static double[] route(double[] cy, double[] cz) {
      return route(BMP2, cy, cz);
   }

   static double[] route(QmpTread.Spec spec, double[] cy, double[] cz) {
      int WHEELS = spec.wheels();
      double[] RADIUS = spec.radius();
      double DROOP = spec.droop();
      double[] start = new double[WHEELS];
      double[] end = new double[WHEELS];
      int[] act = new int[WHEELS];
      int m = WHEELS;
      int i = 0;

      while (i < WHEELS) {
         act[i] = i++;
      }

      i = 0;

      while (true) {
         for (int p = 0; p < m; p++) {
            end[act[p]] = endAngle(RADIUS, cy, cz, act[p], act[(p + 1) % m]);
         }

         end[0] = 180.0;
         int loop = -1;

         for (int p = 1; p < m; p++) {
            int ix = act[p];
            start[ix] = p == 1 ? 180.0 : end[act[p - 1]];

            while (end[ix] < start[ix] - 30.0) {
               end[ix] += 360.0;
            }

            while (end[ix] > start[ix] + 330.0) {
               end[ix] -= 360.0;
            }

            if (end[ix] - start[ix] > 250.0 && loop < 0) {
               loop = p;
            }

            if (end[ix] < start[ix]) {
               double mid = end[ix] + (start[ix] - end[ix]) / 2.0;
               start[ix] = end[ix] = mid;
            }
         }

         if (loop < 0 || m <= 3 || i >= WHEELS) {
            start[0] = end[act[m - 1]];
            ArrayList<double[]> points = new ArrayList<>();

            for (int p = 0; p < m; p++) {
               int ix = act[p];
               double from = start[ix];
               double to = end[ix] + (ix == 0 ? 360 : 0);
               int steps = Math.max(1, (int)Math.ceil(Math.toRadians(Math.abs(to - from)) / ARC_STEP));

               for (int k = 0; k <= steps; k++) {
                  double a = Math.toRadians(from + (to - from) * k / steps);
                  add(points, cy[ix] + RADIUS[ix] * Math.cos(a), cz[ix] + RADIUS[ix] * Math.sin(a));
               }

               int next = act[(p + 1) % m];
               double endY = cy[ix] + RADIUS[ix] * Math.cos(Math.toRadians(end[ix]));
               double endZ = cz[ix] + RADIUS[ix] * Math.sin(Math.toRadians(end[ix]));
               double nextY = cy[next] + RADIUS[next] * Math.cos(Math.toRadians(start[next]));
               double nextZ = cz[next] + RADIUS[next] * Math.sin(Math.toRadians(start[next]));
               if (top(end[ix]) && top(start[next])) {
                  double span = Math.hypot(nextY - endY, nextZ - endZ);
                  double arc = 2.0 * DROOP * Math.sinh(span / 2.0 / DROOP);
                  double edge = DROOP * Math.cosh(span / 2.0 / DROOP);
                  int samples = Math.max(2, (int)Math.ceil(arc / 0.05));

                  for (int k = 1; k < samples; k++) {
                     double sArc = -arc / 2.0 + arc * k / samples;
                     double z = DROOP * asinh(sArc / DROOP);
                     double y = DROOP * Math.cosh(z / DROOP);
                     add(points, endY + (nextY - endY) * (sArc + arc / 2.0) / arc + y - edge, endZ + z + span / 2.0);
                  }
               }
            }

            double[] result = new double[points.size() * 2];

            for (int ix = 0; ix < points.size(); ix++) {
               result[2 * ix] = points.get(ix)[0];
               result[2 * ix + 1] = points.get(ix)[1];
            }

            return result;
         }

         System.arraycopy(act, loop + 1, act, loop, m - loop - 1);
         m--;
         i++;
      }
   }

   private static boolean top(double angle) {
      double a = angle % 360.0;
      return a < 10.0 || a > 350.0;
   }

   private static double asinh(double v) {
      return Math.log(v + Math.sqrt(v * v + 1.0));
   }

   private static void add(List<double[]> points, double y, double z) {
      if (!points.isEmpty()) {
         double[] p = points.get(points.size() - 1);
         if (Math.hypot(p[0] - y, p[1] - z) < 1.0E-8) {
            return;
         }
      }

      points.add(new double[]{y, z});
   }

   private static double endAngle(double[] radius, double[] cy, double[] cz, int a, int b) {
      double ra = radius[a];
      double rb = radius[b];
      if (ra == rb) {
         return Math.toDegrees(Math.atan2(cz[b] - cz[a], cy[b] - cy[a])) - 90.0;
      } else {
         double distance = Math.hypot(cz[b] - cz[a], cy[b] - cy[a]);
         boolean nextLarger = ra < rb;
         double r1y = nextLarger ? cy[a] : cy[b];
         double r1z = nextLarger ? cz[a] : cz[b];
         double r2y = nextLarger ? cy[b] : cy[a];
         double r2z = nextLarger ? cz[b] : cz[a];
         double r1 = nextLarger ? ra : rb;
         double r2 = nextLarger ? rb : ra;
         double centre = Math.atan2(r2z - r1z, r2y - r1y);
         double ratio = distance > 1.0E-9 ? (r2 - r1) / distance : 0.0;
         double inscribed = Math.asin(Math.max(-1.0, Math.min(1.0, ratio)));
         return Math.toDegrees(centre + (nextLarger ? -inscribed - (Math.PI / 2) : inscribed + (Math.PI / 2)));
      }
   }

   private static QmpTread.Rest rest(QmpTread.Spec spec) {
      double[] route = route(spec, spec.restY(), spec.restZ());
      int n = route.length / 2;
      double length = 0.0;

      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         length += Math.hypot(route[2 * j] - route[2 * i], route[2 * j + 1] - route[2 * i + 1]);
      }

      double SPACING = spec.spacing();
      double delta = SPACING + length % SPACING / (length / SPACING);
      int links = (int)Math.round(length / delta);
      return new QmpTread.Rest(links, length / links);
   }

   static {
      LINKS = REST.links;
   }

   public record Pose(Vec3 position, Quat rotation) {
   }

   private record Rest(int links, double spacing) {
   }

   static final class Side {
      final QmpTread.Spec spec;
      double travel;
      double angle = Double.NaN;
      double x;
      double cut;
      final double[] cy;
      final double[] cz;
      final double[] jy;
      final double[] jz;
      final QmpTread.Pose[] poses;

      Side(QmpTread.Spec spec, int links) {
         this.spec = spec;
         this.cy = new double[spec.wheels()];
         this.cz = new double[spec.wheels()];
         this.jy = new double[links];
         this.jz = new double[links];
         this.poses = new QmpTread.Pose[links];
      }
   }

   public record Spec(
      double[] restY,
      double[] restZ,
      double[] radius,
      double spacing,
      double thickness,
      double halfWidth,
      double modelLength,
      double droop,
      int roadWheels,
      int travelWheel
   ) {
      public Spec(
         double[] restY,
         double[] restZ,
         double[] radius,
         double spacing,
         double thickness,
         double halfWidth,
         double modelLength,
         double droop,
         int roadWheels,
         int travelWheel
      ) {
         if (restY.length == restZ.length && restY.length == radius.length && restY.length >= roadWheels + 2 && travelWheel >= 0 && travelWheel < roadWheels) {
            this.restY = restY;
            this.restZ = restZ;
            this.radius = radius;
            this.spacing = spacing;
            this.thickness = thickness;
            this.halfWidth = halfWidth;
            this.modelLength = modelLength;
            this.droop = droop;
            this.roadWheels = roadWheels;
            this.travelWheel = travelWheel;
         } else {
            throw new IllegalArgumentException("Tread spec");
         }
      }

      public int wheels() {
         return this.restY.length;
      }
   }
}
