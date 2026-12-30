package ivf.humvee;

import java.util.List;

public final class GlassCracks {
   public static final double PIXEL = 0.010416666666666666;
   private static final int WHITE = -1379339;
   private static final int CRACK = -4205864;
   private static final int PALE = -6441024;
   private static final int DEEP = -8480091;
   private static final int FROST = -2891291;
   private static final int HOLE = -15591654;
   private static final int RIM = -7362898;
   private static final int SEAL = -14868446;
   private static final int SEAL_LIGHT = -14144466;

   private GlassCracks() {
   }

   public static GlassCracks.Picture paint(GlassWindows.Window w, List<GlassState.Impact> impacts, boolean out, boolean armoured) {
      if (out) {
         GlassCracks.Canvas c = new GlassCracks.Canvas(w.framed());
         shards(c, w, armoured);
         return new GlassCracks.Picture(c.width, c.height, c.p);
      } else {
         GlassCracks.Canvas c = new GlassCracks.Canvas(w);

         for (GlassState.Impact i : impacts) {
            net(c, i, armoured);
         }

         for (GlassState.Impact i : impacts) {
            mark(c, i, armoured);
         }

         return new GlassCracks.Picture(c.width, c.height, c.p);
      }
   }

   private static double[] crack(GlassCracks.Canvas c, double x, double y, double angle, double reach, double bend, boolean strong, int branches) {
      double d = 0.0;

      while (d < reach) {
         angle += (c.next() - 0.5) * bend;
         double dx = Math.cos(angle);
         double dy = Math.sin(angle);
         double k = 1.0 / Math.max(Math.abs(dx), Math.abs(dy));
         x += dx * k;
         y += dy * k;
         d += k;
         c.put(x, y, strong && d < reach * 0.6 ? -1379339 : -4205864, false);
         if (branches > 0 && d > reach * 0.18 && c.next() < 0.09) {
            branches--;
            crack(c, x, y, angle + (c.next() < 0.5 ? -1 : 1) * (0.55 + c.next() * 0.6), reach * (0.25 + c.next() * 0.3), bend, false, 0);
         }
      }

      return new double[]{x, y};
   }

   private static void net(GlassCracks.Canvas c, GlassState.Impact m, boolean armoured) {
      c.seed = Math.round(m.u() * 1024.0F) * 73856093L ^ Math.round(m.v() * 1024.0F) * 19349663L ^ c.w.index() * 83492791L;
      c.next();
      double cx = c.x(m.u());
      double cy = c.y(m.v());
      double size = m.radius() / 0.010416666666666666;
      double length = (armoured ? (m.through() ? 0.13 : 0.07) : (c.w.side() == 2 ? 0.15 : 0.2)) / 0.010416666666666666 + size * 3.0;
      int rays = (armoured ? 5 : 4) + (int)(c.next() * 3.0);
      double turn = c.next() * Math.PI;
      double ring = (armoured ? 0.022 : 0.03) / 0.010416666666666666 + size;

      for (int k = 0; k < rays; k++) {
         crack(c, cx, cy, turn + (Math.PI * 2) * (k + (c.next() - 0.5) * 0.6) / rays, length * (0.45 + c.next() * 0.75), 0.34, true, 2);
      }

      double from = c.next() * 2.0 * Math.PI;
      double arc = Math.PI * (armoured ? 1.5 : 0.9);

      for (double t = 0.0; t < arc; t += 0.8 / ring) {
         double w = ring * (1.0 + 0.18 * Math.sin(t * 3.0 + turn));
         c.put(cx + Math.cos(from + t) * w, cy + Math.sin(from + t) * w * 0.9, -4205864, false);
      }
   }

   private static void mark(GlassCracks.Canvas c, GlassState.Impact m, boolean armoured) {
      double cx = Math.round(c.x(m.u()));
      double cy = Math.round(c.y(m.v()));
      double r = Math.max(m.through() ? 1.0 : 1.5, m.radius() / 0.010416666666666666 * (m.through() ? 1.0 : 1.2));
      int R = (int)Math.ceil(r + 1.0);

      for (int y = (int)cy - R; y <= cy + R; y++) {
         for (int x = (int)cx - R; x <= cx + R; x++) {
            double d = Math.hypot(x - cx, y - cy);
            if (m.through()) {
               if (d <= r + 0.01) {
                  c.put(x, y, -15591654, true);
               } else if (d <= r + 1.0 && (x * 5 + y * 3 & 3) < 2) {
                  c.put(x, y, -1379339, true);
               }
            } else if (d <= r) {
               c.put(x, y, d < r * 0.45 ? -7362898 : -2891291, true);
            } else if (d <= r + 1.0 && (x * 7 + y * 3 & 3) == 0) {
               c.put(x, y, -4205864, true);
            }
         }
      }
   }

   private static void shards(GlassCracks.Canvas c, GlassWindows.Window glass, boolean armoured) {
      for (int y = 0; y < c.height; y++) {
         for (int x = 0; x < c.width; x++) {
            if (!glass.contains(c.u(x), c.v(y), 0.0)) {
               c.put(x, y, (x * 3 + y * 5 & 15) == 0 ? -14144466 : -14868446, true);
            }
         }
      }

      c.seed = c.w.index() * 83492791L + 771L;
      c.next();
      double[] q = c.w.corners();
      int n = q.length / 2;
      int narrow = Math.min(c.width, c.height);
      double most = narrow * (armoured ? 0.42 : 0.34);
      double gap = narrow < 14 ? 0.5 : 0.24;

      for (int e = 0; e < n; e++) {
         double ax = c.x(q[2 * e]);
         double ay = c.y(q[2 * e + 1]);
         int f = (e + 1) % n;
         double bx = c.x(q[2 * f]);
         double by = c.y(q[2 * f + 1]);
         double dx = bx - ax;
         double dy = by - ay;
         double length = Math.hypot(dx, dy);
         if (!(length < 2.0)) {
            dx /= length;
            dy /= length;
            double nx = dy;
            double ny = -dx;
            if (c.w.inset(c.u((ax + bx) / 2.0 + dy * 2.0), c.v((ay + by) / 2.0 + ny * 2.0)) < 0.0) {
               nx = -dy;
               ny = -ny;
            }

            double s = -2.0;

            while (s < length) {
               double wide = (0.05 + c.next() * c.next() * 0.15) / 0.010416666666666666;
               if (c.next() < gap) {
                  s += wide * 0.7;
               } else {
                  double tall = Math.min(
                     most, (0.03 + c.next() * c.next() * (armoured ? 0.26 : 0.22) + (!(s < 4.0) && !(s > length - 9.0) ? 0.0 : 0.04)) / 0.010416666666666666
                  );
                  double lean = (c.next() - 0.5) * wide * 1.2;
                  double tip = s + wide / 2.0 + lean;

                  for (double h = 0.0; h <= tall; h += 0.5) {
                     double t = h / tall;
                     double from = s + (tip - s) * t;
                     double to = s + wide + (tip - s - wide) * t;

                     for (double k = from; k <= to; k += 0.5) {
                        double xx = ax + dx * k + nx * h;
                        double y = ay + dy * k + ny * h;
                        boolean edge = k - from < 0.8 || to - k < 0.8 || tall - h < 1.0;
                        c.put(xx, y, edge ? -1379339 : (h < 1.5 ? -8480091 : -6441024), true);
                     }
                  }

                  s += wide * (0.7 + c.next() * 0.5);
               }
            }
         }
      }
   }

   private static final class Canvas {
      final GlassWindows.Window w;
      final int width;
      final int height;
      final int[] p;
      long seed;

      Canvas(GlassWindows.Window w) {
         this.w = w;
         this.width = Math.max(2, (int)Math.ceil(2.0 * w.halfWidth() / 0.010416666666666666));
         this.height = Math.max(2, (int)Math.ceil(2.0 * w.halfHeight() / 0.010416666666666666));
         this.p = new int[this.width * this.height];
      }

      double u(double x) {
         return (x + 0.5) * 0.010416666666666666 - this.w.halfWidth();
      }

      double v(double y) {
         return this.w.halfHeight() - (y + 0.5) * 0.010416666666666666;
      }

      double x(double u) {
         return (u + this.w.halfWidth()) / 0.010416666666666666 - 0.5;
      }

      double y(double v) {
         return (this.w.halfHeight() - v) / 0.010416666666666666 - 0.5;
      }

      boolean inside(int x, int y) {
         return x >= 0 && y >= 0 && x < this.width && y < this.height && this.w.contains(this.u(x), this.v(y), 0.0);
      }

      void put(double x, double y, int color, boolean over) {
         int i = (int)Math.round(x);
         int j = (int)Math.round(y);
         if (this.inside(i, j) && (over || this.p[j * this.width + i] == 0)) {
            this.p[j * this.width + i] = color;
         }
      }

      double next() {
         this.seed = this.seed * 6364136223846793005L + 1442695040888963407L;
         return (this.seed >>> 33 & 16777215L) / 1.6777216E7;
      }
   }

   public record Picture(int width, int height, int[] pixels) {
   }
}
