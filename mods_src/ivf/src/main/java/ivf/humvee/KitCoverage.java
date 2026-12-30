package ivf.humvee;

import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.model.ObjParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class KitCoverage {
   public static final double GAP = 0.15;
   public static final double MIN_HALF = 0.03;
   private static final Map<String, List<KitCoverage.Box>> CACHE = new ConcurrentHashMap<>();
   private static final Map<String, ObjModel> MODELS = new ConcurrentHashMap<>();
   static final double FLAT = 0.1;

   private KitCoverage() {
   }

   public static List<KitCoverage.Box> boxes(String key, VehicleKit kit, KitCoverage.Models models) {
      VehicleKit.Fit fit = kit.fit(key).orElse(null);
      return fit == null ? List.of() : CACHE.computeIfAbsent(key + "|" + kit.id(), k -> compute(fit, models));
   }

   public static List<KitCoverage.Box> boxes(String key, int mask, KitCoverage.Models models) {
      ArrayList<KitCoverage.Box> result = new ArrayList<>();

      for (VehicleKit kit : VehicleKit.fromMask(mask)) {
         result.addAll(boxes(key, kit, models));
      }

      return result;
   }

   public static Vec3[] massCentre(String key, VehicleKit kit, KitCoverage.Models models, Vec3 ring) {
      List<KitCoverage.Box> boxes = boxes(key, kit, models);
      if (boxes.isEmpty()) {
         return null;
      } else {
         Vec3 sum = Vec3.ZERO;
         double weight = 0.0;
         Vec3 lo = null;
         Vec3 hi = null;

         for (KitCoverage.Box b : boxes) {
            Vec3 c = b.turret() ? b.center().add(ring) : b.center();
            double w = Math.max(1.0E-4, 8.0 * b.half().x() * b.half().y() * b.half().z() + 0.01);
            sum = sum.add(c.multiply(w));
            weight += w;
            Vec3 min = c.subtract(b.half());
            Vec3 max = c.add(b.half());
            lo = lo == null ? min : new Vec3(Math.min(lo.x(), min.x()), Math.min(lo.y(), min.y()), Math.min(lo.z(), min.z()));
            hi = hi == null ? max : new Vec3(Math.max(hi.x(), max.x()), Math.max(hi.y(), max.y()), Math.max(hi.z(), max.z()));
         }

         return new Vec3[]{sum.multiply(1.0 / weight), hi.subtract(lo)};
      }
   }

   public static void warm(String key, KitCoverage.Models models) {
      for (VehicleKit kit : VehicleKit.values()) {
         try {
            boxes(key, kit, models);
         } catch (RuntimeException var7) {
         }
      }
   }

   public static void warmed() {
      MODELS.clear();
   }

   private static List<KitCoverage.Box> compute(VehicleKit.Fit fit, KitCoverage.Models models) {
      ArrayList<KitCoverage.Box> result = new ArrayList<>();
      if (fit.part() != null) {
         ObjModel part = model(fit.part().model());
         ArrayList<Vec3> points = new ArrayList<>();

         for (ObjModel.Mesh m : part.meshes()) {
            for (ObjModel.Vertex v : m.vertices()) {
               points.add(v.position().add(fit.part().offset()));
            }
         }

         for (Vec3[] b : pieces(points)) {
            result.add(new KitCoverage.Box(b[0], b[1], fit.part().turret()));
         }

         return List.copyOf(result);
      } else {
         ObjModel hull = model(models.hull());
         ObjModel turret = models.turret() == null ? null : model(models.turret());

         for (String name : fit.meshes()) {
            ArrayList<Vec3> points = new ArrayList<>();
            boolean onTurret = false;

            for (ObjModel.Mesh m : hull.meshes()) {
               if (m.name().equals(name)) {
                  for (ObjModel.Vertex v : m.vertices()) {
                     points.add(v.position().add(models.hullOffset()));
                  }
               }
            }

            if (points.isEmpty() && turret != null) {
               onTurret = true;

               for (ObjModel.Mesh mx : turret.meshes()) {
                  if (mx.name().equals(name)) {
                     for (ObjModel.Vertex v : mx.vertices()) {
                        points.add(v.position());
                     }
                  }
               }
            }

            if (points.isEmpty()) {
               throw new IllegalStateException("The model of " + fit.kit() + " has no object " + name);
            }

            for (Vec3[] b : pieces(points)) {
               result.add(new KitCoverage.Box(b[0], b[1], onTurret));
            }
         }

         return List.copyOf(result);
      }
   }

   static List<Vec3[]> pieces(List<Vec3> triangles) {
      int n = triangles.size();
      int[] parent = new int[n];
      int i = 0;

      while (i < n) {
         parent[i] = i++;
      }

      HashMap<String, Integer> first = new HashMap<>();

      for (int ix = 0; ix < n; ix++) {
         Vec3 p = triangles.get(ix);
         String key = Math.round(p.x() * 10000.0) + "," + Math.round(p.y() * 10000.0) + "," + Math.round(p.z() * 10000.0);
         Integer seen = first.putIfAbsent(key, ix);
         if (seen != null) {
            union(parent, seen, ix);
         }

         if (ix % 3 != 0) {
            union(parent, ix - ix % 3, ix);
         }
      }

      LinkedHashMap<Integer, double[]> boxes = new LinkedHashMap<>();

      for (int ix = 0; ix < n; ix++) {
         Vec3 px = triangles.get(ix);
         double[] b = boxes.computeIfAbsent(
            find(parent, ix), kx -> new double[]{Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE}
         );
         b[0] = Math.min(b[0], px.x());
         b[1] = Math.min(b[1], px.y());
         b[2] = Math.min(b[2], px.z());
         b[3] = Math.max(b[3], px.x());
         b[4] = Math.max(b[4], px.y());
         b[5] = Math.max(b[5], px.z());
      }

      ArrayList<double[]> list = new ArrayList<>(boxes.values());
      boolean merged = true;

      while (merged) {
         merged = false;

         for (int ix = 0; ix < list.size(); ix++) {
            int j = ix + 1;

            while (j < list.size()) {
               double[] a = list.get(ix);
               double[] b = list.get(j);
               double gap = 0.0;

               for (int k = 0; k < 3; k++) {
                  gap = Math.max(gap, Math.max(a[k] - b[k + 3], b[k] - a[k + 3]));
               }

               double thin = Double.MAX_VALUE;

               for (int k = 0; k < 3; k++) {
                  thin = Math.min(thin, Math.max(a[k + 3], b[k + 3]) - Math.min(a[k], b[k]));
               }

               if (gap < 0.15 && thin <= Math.max(thinnest(a), thinnest(b)) + 0.1) {
                  for (int k = 0; k < 3; k++) {
                     a[k] = Math.min(a[k], b[k]);
                     a[k + 3] = Math.max(a[k + 3], b[k + 3]);
                  }

                  list.set(j, list.get(list.size() - 1));
                  list.remove(list.size() - 1);
                  merged = true;
               } else {
                  j++;
               }
            }
         }
      }

      ArrayList<Vec3[]> result = new ArrayList<>();

      for (double[] b : list) {
         result.add(
            new Vec3[]{
               new Vec3((b[0] + b[3]) / 2.0, (b[1] + b[4]) / 2.0, (b[2] + b[5]) / 2.0),
               new Vec3(Math.max(0.03, (b[3] - b[0]) / 2.0), Math.max(0.03, (b[4] - b[1]) / 2.0), Math.max(0.03, (b[5] - b[2]) / 2.0))
            }
         );
      }

      return result;
   }

   private static double thinnest(double[] b) {
      return Math.min(b[3] - b[0], Math.min(b[4] - b[1], b[5] - b[2]));
   }

   private static int find(int[] parent, int i) {
      while (parent[i] != i) {
         parent[i] = parent[parent[i]];
         i = parent[i];
      }

      return i;
   }

   private static void union(int[] parent, int a, int b) {
      a = find(parent, a);
      b = find(parent, b);
      if (a != b) {
         parent[Math.max(a, b)] = Math.min(a, b);
      }
   }

   static ObjModel model(String location) {
      return MODELS.computeIfAbsent(location, l -> {
         String path = "/assets/" + l.replaceFirst(":", "/");

         try {
            ObjModel var3;
            try (InputStream in = KitCoverage.class.getResourceAsStream(path)) {
               if (in == null) {
                  throw new IllegalStateException("Missing model " + path);
               }

               var3 = new ObjParser(ObjParser.Policy.VISUAL_EXPORT).parse(new InputStreamReader(in, StandardCharsets.UTF_8), path);
            }

            return var3;
         } catch (IOException var7) {
            throw new UncheckedIOException(path, var7);
         }
      });
   }

   public record Box(Vec3 center, Vec3 half, boolean turret) {
      public Vec3 min() {
         return this.center.subtract(this.half);
      }

      public Vec3 max() {
         return this.center.add(this.half);
      }

      public KitCoverage.Box grow(double margin) {
         return new KitCoverage.Box(this.center, this.half.add(new Vec3(margin, margin, margin)), this.turret);
      }

      public boolean contains(Vec3 p) {
         return Math.abs(p.x() - this.center.x()) <= this.half.x()
            && Math.abs(p.y() - this.center.y()) <= this.half.y()
            && Math.abs(p.z() - this.center.z()) <= this.half.z();
      }

      public boolean crosses(Vec3 a, Vec3 b) {
         double t0 = 0.0;
         double t1 = 1.0;
         double[] o = new double[]{a.x(), a.y(), a.z()};
         double[] d = new double[]{b.x() - a.x(), b.y() - a.y(), b.z() - a.z()};
         double[] lo = new double[]{this.center.x() - this.half.x(), this.center.y() - this.half.y(), this.center.z() - this.half.z()};
         double[] hi = new double[]{this.center.x() + this.half.x(), this.center.y() + this.half.y(), this.center.z() + this.half.z()};

         for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1.0E-12) {
               if (o[i] < lo[i] || o[i] > hi[i]) {
                  return false;
               }
            } else {
               double u = (lo[i] - o[i]) / d[i];
               double v = (hi[i] - o[i]) / d[i];
               if (u > v) {
                  double s = u;
                  u = v;
                  v = s;
               }

               t0 = Math.max(t0, u);
               t1 = Math.min(t1, v);
               if (t0 > t1) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   public record Models(String hull, String turret, Vec3 hullOffset) {
   }
}
