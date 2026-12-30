package ivf.humvee;

import ivf.physics.math.Vec3;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public final class GlassWindows {
   public static final int MAX = 32;
   private static final Map<String, List<GlassWindows.Window>> TABLE = load();
   private static final Map<HumveeVariant, List<GlassWindows.Window>> OF = new ConcurrentHashMap<>();

   private GlassWindows() {
   }

   public static List<GlassWindows.Window> of(HumveeVariant variant) {
      List<GlassWindows.Window> w = OF.get(variant);
      if (w != null) {
         return w;
      } else {
         w = List.of();

         for (String key : new String[]{variant.id(), variant.modelName(), variant.family()}) {
            if (key != null && TABLE.containsKey(key)) {
               w = TABLE.get(key);
               break;
            }
         }

         if (w.isEmpty()) {
            for (HumveeVariant other : HumveeVariant.values()) {
               if (other.family().equals(variant.family()) && TABLE.containsKey(other.id())) {
                  w = TABLE.get(other.id());
                  break;
               }
            }
         }

         OF.put(variant, w);
         return w;
      }
   }

   public static boolean armoured(HumveeVariant variant) {
      return VehicleArmor.glassMm(variant) > 20.0;
   }

   private static Map<String, List<GlassWindows.Window>> load() {
      TreeMap<String, List<GlassWindows.Window>> out = new TreeMap<>();

      try {
         label87: {
            TreeMap reader;
            try (InputStream in = GlassWindows.class.getResourceAsStream("/assets/ivf/glass/windows.txt")) {
               if (in != null) {
                  String line;
                  try (BufferedReader readerx = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                     while ((line = readerx.readLine()) != null) {
                        if (!line.isBlank() && !line.startsWith("#")) {
                           String[] f = line.split("\\|");
                           List<GlassWindows.Window> list = out.computeIfAbsent(f[0].trim(), k -> new ArrayList<>());
                           if (list.size() < 32) {
                              Vec3 r = vector(f[3]);
                              Vec3 u = vector(f[4]);
                              double w = r.length();
                              double h = u.length();
                              r = r.multiply(1.0 / w);
                              u = u.multiply(1.0 / h);
                              double[] c = numbers(f[7]);
                              list.add(
                                 new GlassWindows.Window(
                                    list.size(),
                                    f[1].trim(),
                                    vector(f[2]),
                                    r,
                                    u,
                                    vector(f[5]).normalized(),
                                    w,
                                    h,
                                    Double.parseDouble(f[6].trim()),
                                    c,
                                    f.length > 8 ? numbers(f[8]) : new double[c.length / 2]
                                 )
                              );
                           }
                        }
                     }
                     break label87;
                  }
               }

               reader = out;
            }

            return reader;
         }
      } catch (IOException var17) {
         throw new IllegalStateException("The table of the windows", var17);
      }

      out.replaceAll((k, v) -> List.copyOf(v));
      return out;
   }

   private static double[] numbers(String s) {
      String[] a = s.trim().split("\\s+");
      double[] n = new double[a.length];

      for (int i = 0; i < n.length; i++) {
         n[i] = Double.parseDouble(a[i]);
      }

      return n;
   }

   private static Vec3 vector(String s) {
      double[] n = numbers(s);
      return new Vec3(n[0], n[1], n[2]);
   }

   public record Window(
      int index, String part, Vec3 centre, Vec3 right, Vec3 up, Vec3 normal, double halfWidth, double halfHeight, double depth, double[] corners, double[] rim
   ) {
      public double u(Vec3 p) {
         return p.subtract(this.centre).dot(this.right);
      }

      public double v(Vec3 p) {
         return p.subtract(this.centre).dot(this.up);
      }

      public int side() {
         return GlassPanes.paneOf(this.centre, this.normal);
      }

      public boolean contains(double u, double v, double slack) {
         return this.inset(u, v) >= -slack;
      }

      public double inset(double u, double v) {
         double least = Double.POSITIVE_INFINITY;
         int n = this.corners.length / 2;

         for (int i = 0; i < n; i++) {
            double ax = this.corners[2 * i];
            double ay = this.corners[2 * i + 1];
            int j = (i + 1) % n;
            double dx = this.corners[2 * j] - ax;
            double dy = this.corners[2 * j + 1] - ay;
            double length = Math.sqrt(dx * dx + dy * dy);
            if (!(length < 1.0E-6)) {
               least = Math.min(least, (dx * (v - ay) - dy * (u - ax)) / length);
            }
         }

         return least;
      }

      public double area() {
         double a = 0.0;
         int n = this.corners.length / 2;

         for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            a += this.corners[2 * i] * this.corners[2 * j + 1] - this.corners[2 * j] * this.corners[2 * i + 1];
         }

         return Math.abs(a) / 2.0;
      }

      public GlassWindows.Window framed() {
         int n = this.corners.length / 2;
         double[] c = (double[])this.corners.clone();

         for (int i = 0; i < n; i++) {
            int a = (i + n - 1) % n;
            int b = (i + 1) % n;
            double ax = this.corners[2 * i] - this.corners[2 * a];
            double ay = this.corners[2 * i + 1] - this.corners[2 * a + 1];
            double bx = this.corners[2 * b] - this.corners[2 * i];
            double by = this.corners[2 * b + 1] - this.corners[2 * i + 1];
            double la = Math.hypot(ax, ay);
            double lb = Math.hypot(bx, by);
            if (!(la < 1.0E-6) && !(lb < 1.0E-6)) {
               ax /= la;
               ay /= la;
               bx /= lb;
               by /= lb;
               double turn = ax * by - ay * bx;
               if (!(Math.abs(turn) < 0.2)) {
                  double ra = this.rim[a];
                  double rb = this.rim[i];
                  c[2 * i] = this.corners[2 * i] + (ax * rb - bx * ra) / turn;
                  c[2 * i + 1] = this.corners[2 * i + 1] + (ay * rb - by * ra) / turn;
               }
            }
         }

         double w = 0.0;
         double h = 0.0;

         for (int ix = 0; ix < n; ix++) {
            w = Math.max(w, Math.abs(c[2 * ix]));
            h = Math.max(h, Math.abs(c[2 * ix + 1]));
         }

         return new GlassWindows.Window(this.index, this.part, this.centre, this.right, this.up, this.normal, w, h, this.depth, c, new double[this.rim.length]);
      }

      public Vec3 at(double u, double v) {
         return this.centre.add(this.right.multiply(u)).add(this.up.multiply(v));
      }
   }
}
