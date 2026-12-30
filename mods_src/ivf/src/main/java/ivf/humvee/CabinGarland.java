package ivf.humvee;

import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CabinGarland {
   public static final List<String> FAMILIES = List.of(
      "humvee",
      "tigr",
      "scorpion",
      "maxxpro",
      "varta",
      "m939",
      "kamaz4350",
      "ural4320",
      "ural4320_s60",
      "bm21",
      "himars",
      "toyota",
      "scout",
      "merc230",
      "fordmustang69",
      "uaz469",
      "uaz452",
      "vaz2107",
      "paz3205",
      "gazelle",
      "landcruiser",
      "suburban"
   );
   public static final float[][] COLOURS = new float[][]{
      {1.0F, 0.1F, 0.07F}, {0.1F, 1.0F, 0.22F}, {0.12F, 0.32F, 1.0F}, {1.0F, 0.58F, 0.07F}, {1.0F, 0.14F, 0.72F}
   };
   private static final double FACE = 0.33;
   static final double PITCH = 0.075;
   static final double OFF = 0.014;
   static final double BACK = 2.6;
   static final int MAX_BULBS = 230;
   static final double DEG = Math.PI / 180.0;
   private static final double EYE = 1.62;
   private static final double GLINT = 5.0;
   private static final double RIM = 0.012;
   private static final Vec3[] SIX = new Vec3[]{
      new Vec3(0.0, 1.0, 0.0), new Vec3(0.0, 0.0, 1.0), new Vec3(1.0, 0.0, 0.0), new Vec3(-1.0, 0.0, 0.0), new Vec3(0.0, -1.0, 0.0), new Vec3(0.0, 0.0, -1.0)
   };

   private CabinGarland() {
   }

   public static CabinGarland.Layout layout(HumveeVariant v, ObjModel body, CabinGarland.Holes holes) {
      Vec3[] front = front(v);
      Vec3 left = front[0];
      Vec3 right = front[1];
      double z = left.z();
      CabinGarland.Rays rays = rays(v, body, holes);
      ArrayList<List<Vec3>> hung = new ArrayList<>();
      screen(rays, left, right, v.family().equals("varta") ? 0.08726646259971647 : 0.12217304763960307, hung);
      ceiling(rays, left, right, hung);
      ArrayList<Vec3> eyes = new ArrayList<>();

      for (int i = 0; i < v.seats().size(); i++) {
         if (!v.standingSeat(i)) {
            eyes.add(eye(v, i));
         }
      }

      return lamps(rays, hung, eyes, new Vec3(0.0, left.y(), z));
   }

   static CabinGarland.Rays rays(HumveeVariant v, ObjModel body, CabinGarland.Holes holes) {
      Vec3 e = eye(v, 0);
      return new CabinGarland.Rays(v, body, holes, new Vec3(-2.0, e.y() - 1.3, e.z() - 2.6 - 1.0), new Vec3(2.0, e.y() + 1.2, e.z() + 2.2));
   }

   static Vec3[] front(HumveeVariant v) {
      Vec3 left = eye(v, 0);
      Vec3 right = left;

      for (int i = 1; i < v.seats().size(); i++) {
         if (!v.standingSeat(i) && !(Math.abs(v.seats().get(i).z() - v.seats().get(0).z()) > 0.45)) {
            double f = v.seatFacing(i);
            if (Double.isNaN(f) || !(Math.abs(f) > 30.0)) {
               Vec3 e = eye(v, i);
               if (e.x() < right.x()) {
                  right = e;
               }
            }
         }
      }

      if (right.x() > -0.1) {
         right = new Vec3(-left.x(), left.y(), left.z());
      }

      return new Vec3[]{left, right};
   }

   static Vec3 eye(HumveeVariant v, int seat) {
      return v.seats().get(seat).add(v.eyeOffset(seat, 1.62)).add(v.eyeShift(seat));
   }

   private static void screen(CabinGarland.Rays rays, Vec3 left, Vec3 right, double over, List<List<Vec3>> hung) {
      ArrayList<Vec3> frame = new ArrayList<>();
      ArrayList<Vec3> dash = new ArrayList<>();
      List<Vec3> l = side(rays, left, 1);
      List<Vec3> r = side(rays, right, -1);

      for (int i = l.size() - 1; i >= 0; i--) {
         frame.add(l.get(i));
      }

      int n = Math.max(4, (int)Math.round((left.x() - right.x() + 0.5) / 0.17));

      for (int i = 0; i <= n; i++) {
         double x = left.x() + 0.28 - (left.x() - right.x() + 0.56) * i / n;
         Vec3 from = new Vec3(x, left.y(), Math.min(left.z(), right.z()));
         double[] open = opening(rays, from, true, 1, 0.0);
         if (open != null) {
            Vec3 top = at(rays, from, 0.0, open[1] + over);
            if (top != null) {
               frame.add(lip(rays, top));
            }

            Vec3 low = dash(rays, from, open[0]);
            if (low != null) {
               dash.add(low);
            }
         }
      }

      frame.addAll(r);
      if (frame.size() > 2) {
         hung.add(smooth(frame, 0.55));
      }

      if (dash.size() > 3) {
         level(dash);
      }

      if (dash.size() > 2) {
         hung.add(smooth(dash, 0.5));
      }
   }

   static Vec3 lip(CabinGarland.Rays rays, Vec3 p) {
      if (!over(rays, p)) {
         return p;
      } else {
         for (double s = 0.02; s < 0.4; s += 0.02) {
            Vec3 q = p.add(new Vec3(0.0, 0.0, -s));
            if (!over(rays, q)) {
               return q.add(new Vec3(0.0, 0.0, -0.012));
            }
         }

         return p;
      }
   }

   private static void level(List<Vec3> dash) {
      double y = dash.stream().mapToDouble(Vec3::y).sorted().skip(dash.size() / 2).findFirst().orElse(0.0);
      double z = dash.stream().mapToDouble(Vec3::z).sorted().skip(dash.size() / 2).findFirst().orElse(0.0);
      dash.removeIf(p -> Math.abs(p.y() - y) > 0.13 || p.z() - z > 0.16 || z - p.z() > 0.4);
   }

   static Vec3 dash(CabinGarland.Rays rays, Vec3 eye, double low) {
      double a = low - 0.06981317007977318;
      double d = rays.cast(eye, way(0.0, a), 2.4, true);

      for (double b = a - 0.026179938779914945; b > -1.1344640137963142 && b > a - 0.24434609527920614; b -= 0.026179938779914945) {
         double q = rays.cast(eye, way(0.0, b), 2.4, true);
         if (q > 0.0 && !rays.pane(eye, way(0.0, b), q) && (d < 0.0 || q < d * Math.sin(-a) / Math.sin(-b) - 0.12)) {
            a = b - 0.03490658503988659;
            d = rays.cast(eye, way(0.0, a), 2.4, true);
         }
      }

      for (double bx = a + 0.03490658503988659; bx > a - 0.22689280275926285; bx -= Math.PI / 180.0) {
         Vec3 top = at(rays, eye, 0.0, bx);
         if (top != null && rays.normal.y() > 0.6) {
            return top;
         }
      }

      Vec3 p = at(rays, eye, 0.0, a);
      return p != null && (!(rays.normal.y() < 0.2) || !(rays.normal.z() > -0.3)) ? p : null;
   }

   private static List<Vec3> side(CabinGarland.Rays rays, Vec3 eye, int side) {
      ArrayList<Vec3> out = new ArrayList<>();
      double[] v = opening(rays, eye, true, 1, 0.0);
      if (v == null) {
         return out;
      } else {
         for (int i = 0; i <= 4; i++) {
            double pitch = v[1] - (v[1] - v[0]) * (0.08 + 0.84 * i / 4.0);
            double[] h = opening(rays, eye, false, side, pitch);
            if (h != null) {
               Vec3 p = at(rays, eye, side * (h[1] + 0.061086523819801536), pitch);
               if (p != null) {
                  out.add(p);
               }
            }
         }

         return out;
      }
   }

   static double[] opening(CabinGarland.Rays rays, Vec3 eye, boolean vertical, int side, double pitch) {
      double step = 0.02181661564992912;
      double start = Double.NaN;

      for (double a : vertical ? new double[]{0.0, -6.0, 6.0, -12.0, 12.0, -18.0, 18.0, -24.0} : new double[]{0.0, 4.0, 8.0, 12.0, 16.0, 20.0}) {
         double t = a * (Math.PI / 180.0);
         if (open(rays, eye, vertical ? 0.0 : side * t, vertical ? t : pitch)) {
            start = t;
            break;
         }
      }

      if (Double.isNaN(start)) {
         return null;
      } else {
         double lo = start;
         double hi = start;
         double most = vertical ? Math.PI * 5.0 / 12.0 : Math.PI * 4.0 / 9.0;

         for (double ax = start + step; ax <= most && ax - hi < 0.08726646259971647; ax += step) {
            if (open(rays, eye, vertical ? 0.0 : side * ax, vertical ? ax : pitch)) {
               hi = ax;
            }
         }

         if (vertical) {
            for (double axx = start - step; axx >= -Math.PI / 3 && lo - axx < 0.08726646259971647; axx -= step) {
               if (open(rays, eye, 0.0, axx)) {
                  lo = axx;
               }
            }
         }

         return !(hi >= most - step) && (!vertical || !(lo <= (-Math.PI / 3) + step)) ? new double[]{vertical ? lo : 0.0, hi} : null;
      }
   }

   private static Vec3 way(double yaw, double pitch) {
      return new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
   }

   private static boolean open(CabinGarland.Rays rays, Vec3 eye, double yaw, double pitch) {
      Vec3 d = way(yaw, pitch);
      double t = rays.cast(eye, d, reach(pitch), true);
      return t < 0.0 || rays.pane(eye, d, t);
   }

   private static double reach(double pitch) {
      return pitch > 0.20943951023931956 ? 2.3 : (pitch < -0.13962634015954636 ? 1.45 : 1.7);
   }

   static Vec3 at(CabinGarland.Rays rays, Vec3 eye, double yaw, double pitch) {
      Vec3 d = way(yaw, pitch);
      double t = rays.cast(eye, d, 2.4, true);
      return !(t < 0.12) && !rays.pane(eye, d, yaw == 0.0 ? t : t - 0.05) ? eye.add(d.multiply(t)).add(rays.normal.multiply(0.014)) : null;
   }

   private static void ceiling(CabinGarland.Rays rays, Vec3 left, Vec3 right, List<List<Vec3>> hung) {
      double y = left.y();
      double z0 = Math.min(left.z(), right.z());
      double front = z0;

      while (front < z0 + 1.2 && (rays.up(0.0, y, front + 0.05) > 0.0 || rays.up(0.4, y, front + 0.05) > 0.0)) {
         front += 0.05;
      }

      double wall = rays.cast(new Vec3(0.0, y, z0), new Vec3(0.0, 0.0, -1.0), 3.0, true);
      double back = z0 - (wall < 0.0 ? 2.6 : Math.min(2.6, wall - 0.06));
      ArrayList<Vec3> l = new ArrayList<>();
      ArrayList<Vec3> r = new ArrayList<>();
      ArrayList<Vec3> across = new ArrayList<>();
      int n = Math.max(2, (int)Math.round((front - 0.08 - back) / 0.24));

      for (int i = 0; i <= n; i++) {
         double z = front - 0.08 + (back - front + 0.08) * i / n;
         Vec3 a = edge(rays, y, z, 1);
         Vec3 b = edge(rays, y, z, -1);
         if (a != null) {
            l.add(a);
         }

         if (b != null) {
            r.add(b);
         }
      }

      int rows = Math.max(1, (int)Math.round((front - 0.35 - back) / 0.55));

      for (int i = 0; i <= rows && !l.isEmpty() && !r.isEmpty(); i++) {
         double zx = front - 0.35 + (back - front + 0.35) * i / rows;
         double wide = Math.min(wide(l, zx), wide(r, zx)) * (i % 2 == 0 ? 0.84 : -0.84);
         if (i > 0) {
            for (int k = 1; k < 4; k++) {
               double q = -wide + 2.0 * wide * k / 4.0;
               double w = zx + (front - 0.35 - back) / rows * (1.0 - k / 4.0);
               double h = rays.up(q, y, w);
               if (h > 0.0) {
                  across.add(new Vec3(q, y + h - 0.014, w));
               }
            }
         }

         double h = rays.up(wide, y, zx);
         if (h > 0.0) {
            across.add(new Vec3(wide, y + h - 0.014, zx));
         }
      }

      if (l.size() > 1) {
         hung.add(smooth(l, 0.6));
      }

      if (r.size() > 1) {
         hung.add(smooth(r, 0.6));
      }

      if (across.size() > 2) {
         hung.add(across);
      }
   }

   private static double wide(List<Vec3> edge, double z) {
      return edge.stream().min(Comparator.comparingDouble(p -> Math.abs(p.z() - z))).map(p -> Math.abs(p.x())).orElse(0.0);
   }

   private static Vec3 edge(CabinGarland.Rays rays, double y, double z, int side) {
      double x = 0.15;
      double h = rays.up(side * x, y, z);

      while (h < 0.0 && x < 0.7) {
         h = rays.up(side * (x += 0.15), y, z);
      }

      if (h < 0.0) {
         return null;
      } else {
         for (double q = x + 0.04; q < 1.35; q += 0.04) {
            double g = rays.up(side * q, y, z);
            if (g < 0.0 || g < h - 0.14 || g > h + 0.12) {
               break;
            }

            x = q;
            h = g;
         }

         double wall = rays.cast(new Vec3(0.0, y + h - 0.05, z), new Vec3(side, 0.0, 0.0), 1.5, false);
         if (wall > 0.0) {
            x = Math.min(x, wall);
         }

         x -= 0.035;
         h = rays.up(side * x, y, z);
         return !(x < 0.2) && !(h < 0.0) ? new Vec3(side * x, y + h - 0.014, z) : null;
      }
   }

   private static List<Vec3> smooth(List<Vec3> in, double jump) {
      ArrayList<Vec3> out = new ArrayList<>();

      for (int i = 0; i < in.size(); i++) {
         Vec3 p = in.get(i);
         if (i > 0 && i + 1 < in.size()) {
            Vec3 mid = in.get(i - 1).add(in.get(i + 1)).multiply(0.5);
            double gap = in.get(i + 1).subtract(in.get(i - 1)).length();
            if (p.subtract(mid).length() > Math.max(0.13, gap * 0.75)) {
               continue;
            }
         }

         if (out.isEmpty() || !(p.subtract(out.get(out.size() - 1)).length() < 0.05)) {
            if (!out.isEmpty() && p.subtract(out.get(out.size() - 1)).length() > jump) {
               if (out.size() > in.size() / 2) {
                  break;
               }

               out.clear();
            }

            out.add(p);
         }
      }

      return out;
   }

   private static CabinGarland.Layout lamps(CabinGarland.Rays rays, List<List<Vec3>> hung, List<Vec3> eyes, Vec3 centre) {
      double length = 0.0;

      for (List<Vec3> line : hung) {
         for (int i = 0; i + 1 < line.size(); i++) {
            length += line.get(i + 1).subtract(line.get(i)).length();
         }
      }

      double pitch = Math.max(0.075, length / 230.0);
      double next = pitch * 0.5;
      int colour = 0;
      ArrayList<CabinGarland.Span> spans = new ArrayList<>();
      ArrayList<CabinGarland.Bulb> bulbs = new ArrayList<>();

      for (List<Vec3> line : hung) {
         for (int i = 0; i + 1 < line.size(); i++) {
            Vec3 a = line.get(i);
            Vec3 b = line.get(i + 1);
            double len = b.subtract(a).length();
            boolean steep = Math.abs(b.y() - a.y()) > len * 0.6;
            boolean lies = over(rays, a) && over(rays, b);
            double sag = lies ? 0.0 : (steep ? 0.004 : Math.min(0.045, len * 0.17));
            spans.add(new CabinGarland.Span(a, b, sag));

            for (; next < len; next += pitch) {
               double t = next / len;
               Vec3 p = point(spans.get(spans.size() - 1), t, new Vec3(0.0, -1.0, 0.0));
               if (!eyes.stream().anyMatch(e -> e.subtract(p).length() < 0.33)) {
                  bulbs.add(lamp(rays, spans.size() - 1, t, colour++ % COLOURS.length, lies, p));
               }
            }

            next -= len;
         }

         next = pitch * 0.5;
      }

      return new CabinGarland.Layout(spans, bulbs, centre);
   }

   private static boolean over(CabinGarland.Rays rays, Vec3 p) {
      return rays.cast(p, new Vec3(0.0, -1.0, 0.0), 0.05, true) > 0.0 && rays.normal.y() > 0.5;
   }

   public static Vec3 point(CabinGarland.Span s, double t, Vec3 down) {
      return s.a().add(s.b().subtract(s.a()).multiply(t)).add(down.multiply(s.sag() * 4.0 * t * (1.0 - t)));
   }

   private static CabinGarland.Bulb lamp(CabinGarland.Rays rays, int span, double t, int colour, boolean lies, Vec3 p) {
      double best = 0.17;
      Vec3 at = null;
      Vec3 normal = null;

      for (Vec3 d : SIX) {
         double h = rays.cast(p, d, best, true);
         if (h > 0.0) {
            best = h;
            at = p.add(d.multiply(h));
            normal = rays.normal;
         }
      }

      if (at == null) {
         return new CabinGarland.Bulb(span, t, colour, lies, null, null, 0.0, 0.0);
      } else {
         Vec3 u = (Math.abs(normal.y()) > 0.9 ? Vec3.X : Vec3.Y).cross(normal).normalized();
         Vec3 w = normal.cross(u);

         double radius;
         for (radius = 0.19; radius > 0.05; radius *= 0.72) {
            int held = 0;

            for (int i = 0; i < 4; i++) {
               Vec3 q = at.add(u.multiply((i < 2 ? 1 : -1) * radius * 0.62)).add(w.multiply((i % 2 == 0 ? 1 : -1) * radius * 0.62)).add(normal.multiply(0.03));
               double h = rays.cast(q, normal.multiply(-1.0), 0.05, true);
               if (h > 0.0) {
                  held++;
               }
            }

            if (held == 4) {
               break;
            }
         }

         return radius <= 0.05
            ? new CabinGarland.Bulb(span, t, colour, lies, null, null, 0.0, 0.0)
            : new CabinGarland.Bulb(span, t, colour, lies, at.add(normal.multiply(0.004)), normal, radius, 1.0 - best / 0.17 * 0.65);
      }
   }

   public record Bulb(int span, double t, int colour, boolean lies, Vec3 splash, Vec3 normal, double radius, double strength) {
   }

   @FunctionalInterface
   public interface Holes {
      boolean at(double var1, double var3);
   }

   public record Layout(List<CabinGarland.Span> spans, List<CabinGarland.Bulb> bulbs, Vec3 centre) {
      public Layout(List<CabinGarland.Span> spans, List<CabinGarland.Bulb> bulbs, Vec3 centre) {
         spans = List.copyOf(spans);
         bulbs = List.copyOf(bulbs);
         this.spans = spans;
         this.bulbs = bulbs;
         this.centre = centre;
      }
   }

   static final class Rays {
      private static final int N = 9;
      private final double[] tri;
      private final int fixed;
      private final int count;
      private final int all;
      Vec3 normal = Vec3.Y;

      Rays(HumveeVariant v, ObjModel body, CabinGarland.Holes holes, Vec3 min, Vec3 max) {
         HashSet<String> panels = new HashSet<>();

         for (HumveeSpec.Panel p : v.panels()) {
            panels.add(p.mesh());
         }

         double[] data = new double[body.triangleCount() * 9];
         this.fixed = collect(v, body, holes, panels, false, false, min, max, data, 0);
         this.count = collect(v, body, holes, panels, true, false, min, max, data, this.fixed);
         this.all = collect(v, body, holes, panels, false, true, min, max, data, this.count);
         this.tri = Arrays.copyOf(data, this.all * 9);
      }

      private static int collect(
         HumveeVariant v, ObjModel body, CabinGarland.Holes holes, Set<String> panels, boolean moving, boolean panes, Vec3 min, Vec3 max, double[] out, int n
      ) {
         double s = 1.0;

         for (ObjModel.Mesh m : body.meshes()) {
            String name = m.name();
            boolean panel = panels.contains(name);
            if (panel == moving && !name.startsWith("#") && !name.startsWith("kit:") && (!name.startsWith("wheel_") || panel) && !name.equals(v.steeringMesh())
               )
             {
               List<ObjModel.Vertex> l = m.vertices();

               for (int i = 0; i + 2 < l.size(); i += 3) {
                  Vec3 a = l.get(i).position().multiply(s);
                  Vec3 b = l.get(i + 1).position().multiply(s);
                  Vec3 c = l.get(i + 2).position().multiply(s);
                  if (!(Math.max(a.x(), Math.max(b.x(), c.x())) < min.x())
                     && !(Math.min(a.x(), Math.min(b.x(), c.x())) > max.x())
                     && !(Math.max(a.y(), Math.max(b.y(), c.y())) < min.y())
                     && !(Math.min(a.y(), Math.min(b.y(), c.y())) > max.y())
                     && !(Math.max(a.z(), Math.max(b.z(), c.z())) < min.z())
                     && !(Math.min(a.z(), Math.min(b.z(), c.z())) > max.z())
                     && (name.startsWith("glass:") || glass(l.get(i), l.get(i + 1), l.get(i + 2), holes)) == panes) {
                     int k = n++ * 9;
                     out[k] = a.x();
                     out[k + 1] = a.y();
                     out[k + 2] = a.z();
                     out[k + 3] = b.x() - a.x();
                     out[k + 4] = b.y() - a.y();
                     out[k + 5] = b.z() - a.z();
                     out[k + 6] = c.x() - a.x();
                     out[k + 7] = c.y() - a.y();
                     out[k + 8] = c.z() - a.z();
                  }
               }
            }
         }

         return n;
      }

      private static boolean glass(ObjModel.Vertex a, ObjModel.Vertex b, ObjModel.Vertex c, CabinGarland.Holes holes) {
         int clear = 0;
         int all = 0;

         for (int i = 1; i < 8; i++) {
            for (int j = 1; i + j < 9; j++) {
               double u = i / 9.0;
               double w = j / 9.0;
               double r = 1.0 - u - w;
               all++;
               if (holes.at(a.u() * r + b.u() * u + c.u() * w, a.v() * r + b.v() * u + c.v() * w)) {
                  clear++;
               }
            }
         }

         return clear * 5 > all * 2;
      }

      double up(double x, double y, double z) {
         return this.cast(new Vec3(x, y, z), Vec3.Y, 1.05, true);
      }

      double cast(Vec3 o, Vec3 d, double max, boolean still) {
         return this.cast(o, d, max, 0, still ? this.fixed : this.count);
      }

      boolean pane(Vec3 o, Vec3 d, double t) {
         Vec3 kept = this.normal;
         boolean out = this.cast(o, d, t - 0.012, this.count, this.all) > 0.0;
         this.normal = kept;
         return out;
      }

      private double cast(Vec3 o, Vec3 d, double max, int from, int to) {
         double best = max;
         double ox = o.x();
         double oy = o.y();
         double oz = o.z();
         double dx = d.x();
         double dy = d.y();
         double dz = d.z();
         int hit = -1;
         int i = from * 9;

         for (int e = to * 9; i < e; i += 9) {
            double px = dy * this.tri[i + 8] - dz * this.tri[i + 7];
            double py = dz * this.tri[i + 6] - dx * this.tri[i + 8];
            double pz = dx * this.tri[i + 7] - dy * this.tri[i + 6];
            double det = this.tri[i + 3] * px + this.tri[i + 4] * py + this.tri[i + 5] * pz;
            if (!(det > -1.0E-12) || !(det < 1.0E-12)) {
               double tx = ox - this.tri[i];
               double ty = oy - this.tri[i + 1];
               double tz = oz - this.tri[i + 2];
               double u = (tx * px + ty * py + tz * pz) / det;
               if (!(u < -1.0E-6) && !(u > 1.000001)) {
                  double qx = ty * this.tri[i + 5] - tz * this.tri[i + 4];
                  double qy = tz * this.tri[i + 3] - tx * this.tri[i + 5];
                  double qz = tx * this.tri[i + 4] - ty * this.tri[i + 3];
                  double w = (dx * qx + dy * qy + dz * qz) / det;
                  if (!(w < -1.0E-6) && !(u + w > 1.000001)) {
                     double t = (this.tri[i + 6] * qx + this.tri[i + 7] * qy + this.tri[i + 8] * qz) / det;
                     if (t > 1.0E-4 && t < best) {
                        best = t;
                        hit = i;
                     }
                  }
               }
            }
         }

         if (hit < 0) {
            return -1.0;
         } else {
            Vec3 n = new Vec3(this.tri[hit + 3], this.tri[hit + 4], this.tri[hit + 5]).cross(new Vec3(this.tri[hit + 6], this.tri[hit + 7], this.tri[hit + 8]));
            double l = n.length();
            if (l < 1.0E-12) {
               return -1.0;
            } else {
               Vec3 var51 = n.multiply(1.0 / l);
               this.normal = var51.dot(d) > 0.0 ? var51.multiply(-1.0) : var51;
               return best;
            }
         }
      }
   }

   public record Span(Vec3 a, Vec3 b, double sag) {
   }
}
