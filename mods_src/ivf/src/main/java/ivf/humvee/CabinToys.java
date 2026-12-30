package ivf.humvee;

import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CabinToys {
   public static final List<VehicleKit> TOYS = List.of(VehicleKit.TOY_SANTA, VehicleKit.TOY_PENDANT, VehicleKit.TOY_DOG, VehicleKit.TOY_TREE);
   public static final int MASK = VehicleKit.mask(TOYS);
   public static final String MODEL = "ivf:objmodels/kits/toys.obj";
   public static final String TEXTURE = "ivf:textures/kits/toys.png";
   private static final List<CabinToys.Stand> STANDS = List.of(
      new CabinToys.Stand(VehicleKit.TOY_SANTA, 0.185, 0.046, 0.04, 0.05, -0.16),
      new CabinToys.Stand(VehicleKit.TOY_TREE, 0.215, 0.058, 0.042, 0.24, -0.3),
      new CabinToys.Stand(VehicleKit.TOY_DOG, 0.125, 0.05, 0.082, 0.45, -0.62)
   );
   private static final double[] SIZES = new double[]{1.0, 0.85, 0.7, 0.55};
   private static final Map<String, Map<VehicleKit, CabinToys.Place>> LEDGES = Map.of(
      "tigr",
      Map.of(
         VehicleKit.TOY_SANTA,
         ledge(-0.47, 1.903, 0.905, -0.2, 0.75),
         VehicleKit.TOY_TREE,
         ledge(-0.635, 1.903, 0.905, -0.34, 0.7),
         VehicleKit.TOY_DOG,
         ledge(-0.8, 1.903, 0.905, -1.15, 0.7)
      ),
      "uaz469",
      Map.of(
         VehicleKit.TOY_SANTA,
         ledge(-0.17, 1.092, 0.603, -0.16, 0.8),
         VehicleKit.TOY_TREE,
         ledge(-0.345, 1.092, 0.603, -0.3, 0.75),
         VehicleKit.TOY_DOG,
         ledge(-0.53, 1.092, 0.6, -1.1, 0.75)
      ),
      "scout",
      Map.of(VehicleKit.TOY_DOG, ledge(-0.47, 0.947, 1.675, -1.05, 0.7)),
      "fordmustang69",
      Map.of(
         VehicleKit.TOY_SANTA,
         ledge(-0.13, 0.892, 2.24, -0.16, 0.6),
         VehicleKit.TOY_TREE,
         ledge(-0.31, 0.892, 2.24, -0.3, 0.55),
         VehicleKit.TOY_DOG,
         ledge(-0.5, 0.892, 2.243, -1.25, 0.6)
      )
   );
   private static final double PENDANT = 0.276;
   private static final double HOOK = 0.035;
   private static final double LEAN = Math.cos(0.4188790204786391);

   private CabinToys() {
   }

   private static CabinToys.Place ledge(double x, double y, double z, double turn, double size) {
      return new CabinToys.Place(new Vec3(x, y, z), turn, size, Vec3.Y);
   }

   public static CabinToys.Layout layout(HumveeVariant v, ObjModel body, CabinGarland.Holes holes) {
      Vec3[] front = CabinGarland.front(v);
      Vec3 left = front[0];
      Vec3 right = front[1];
      CabinGarland.Rays rays = CabinGarland.rays(v, body, holes);
      double z = Math.min(left.z(), right.z());
      double half = (left.x() - right.x()) / 2.0;
      double mid = (left.x() + right.x()) / 2.0;
      Vec3 eye = new Vec3(mid, left.y(), z);
      EnumMap<VehicleKit, CabinToys.Place> places = new EnumMap<>(VehicleKit.class);
      Vec3 hook = hook(rays, eye);
      if (hook != null) {
         places.put(VehicleKit.TOY_PENDANT, new CabinToys.Place(hook, -0.18, Math.max(0.7, Math.min(1.0, (hook.z() - z) / 0.62)), Vec3.Y));
      }

      Map<VehicleKit, CabinToys.Place> ledge = LEDGES.getOrDefault(v.family(), Map.of());
      places.putAll(ledge);
      ArrayList<Vec3> line = new ArrayList<>();

      for (double x = left.x() + 0.1; x > right.x() - 0.25; x -= 0.06) {
         Vec3 from = new Vec3(x, left.y(), z);
         double[] open = CabinGarland.opening(rays, from, true, 1, 0.0);
         if (open != null) {
            Vec3 p = CabinGarland.dash(rays, from, open[0]);
            if (p != null) {
               line.add(p);
            }
         }
      }

      if (!line.isEmpty()) {
         double y = line.stream().mapToDouble(Vec3::y).sorted().skip(line.size() / 2).findFirst().orElse(0.0);
         double far = line.stream().mapToDouble(Vec3::z).sorted().skip(line.size() / 2).findFirst().orElse(0.0);

         for (CabinToys.Stand s : STANDS) {
            if (!ledge.containsKey(s.kit())) {
               CabinToys.Place p = stand(rays, s, left, right, eye, mid - s.from() * Math.max(0.6, half * 2.1), y, far, places);
               if (p != null) {
                  places.put(s.kit(), p);
               }
            }
         }
      }

      return new CabinToys.Layout(places, eye);
   }

   private static Vec3 hook(CabinGarland.Rays rays, Vec3 eye) {
      for (double x : new double[]{0.0, -0.05, 0.05, -0.1, 0.1, -0.16, -0.22, 0.16}) {
         Vec3 from = eye.add(new Vec3(x, 0.0, 0.0));
         double[] open = CabinGarland.opening(rays, from, true, 1, 0.0);
         if (open != null) {
            Vec3 top = CabinGarland.at(rays, from, 0.0, open[1] + 0.06981317007977318);
            if (top != null) {
               Vec3 p = CabinGarland.lip(rays, top).add(new Vec3(0.0, 0.0, -0.035));
               double up = rays.cast(p, Vec3.Y, 0.3, true);
               if (up > 0.0) {
                  p = p.add(new Vec3(0.0, up, 0.0));
               }

               if (rays.cast(p.add(new Vec3(0.0, -0.01, 0.0)), new Vec3(0.0, -1.0, 0.0), 0.276, true) < 0.0) {
                  return p;
               }
            }
         }
      }

      return null;
   }

   private static CabinToys.Place stand(
      CabinGarland.Rays rays, CabinToys.Stand s, Vec3 left, Vec3 right, Vec3 eye, double want, double y, double far, Map<VehicleKit, CabinToys.Place> taken
   ) {
      CabinToys.Place best = null;
      double cost = 1.0E9;

      for (double size : SIZES) {
         double w = s.wide() * size;
         double d = s.deep() * size;
         double h = s.height() * size;
         double c = Math.cos(s.turn());
         double n = Math.sin(s.turn());
         double small = (1.0 - size) * 0.75;

         for (double x = right.x() - 0.32; x <= left.x() - 0.22; x += 0.03) {
            for (double z = far + 0.14; z >= far - 0.45; z -= 0.02) {
               double price = Math.abs(x - want) + Math.abs(z - (far - 0.05)) * 0.55 + small;
               if (!(price >= cost)) {
                  Vec3[] p = foot(rays, x, z, y, w, d, c, n);
                  if (p != null) {
                     Vec3 at = p[0];
                     Vec3 up = p[1];
                     double lean = price + (1.0 - up.y()) * 1.5;
                     if (!(lean >= cost)
                        && !taken.values().stream().anyMatch(q -> Math.hypot(q.at().x() - at.x(), q.at().z() - at.z()) < w + 0.075 && q.at().y() < eye.y())
                        && free(rays, at, up, w, d, h)
                        && seen(rays, left, at.add(up.multiply(h * 0.75)))
                        && seen(rays, eye, at.add(up.multiply(h * 0.55)))) {
                        best = new CabinToys.Place(at, s.turn(), size, up);
                        cost = lean;
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private static Vec3[] foot(CabinGarland.Rays rays, double x, double z, double y, double w, double d, double c, double n) {
      Vec3[] p = new Vec3[5];

      for (int i = 4; i >= 0; i--) {
         double a = i == 4 ? 0.0 : (i != 0 && i != 3 ? -w : w);
         double b = i == 4 ? 0.0 : (i < 2 ? d : -d);
         Vec3 from = new Vec3(x + a * c + b * n, y + 0.13, z - a * n + b * c);
         double t = rays.cast(from, new Vec3(0.0, -1.0, 0.0), 0.33, true);
         if (t < 0.0 || rays.normal.y() < 0.5) {
            return null;
         }

         p[i] = from.add(new Vec3(0.0, -t, 0.0));
      }

      Vec3 up = p[0].subtract(p[2]).cross(p[1].subtract(p[3])).normalized();
      if (up.y() < 0.0) {
         up = up.multiply(-1.0);
      }

      if (up.y() < LEAN) {
         return null;
      } else {
         double top = -1.0E9;
         double low = 1.0E9;

         for (Vec3 q : p) {
            double h = q.subtract(p[4]).dot(up);
            top = Math.max(top, h);
            low = Math.min(low, h);
         }

         return top - low > 0.018 ? null : new Vec3[]{p[4].add(up.multiply(top - Math.min(0.006, (top - low) * 0.5))), up};
      }
   }

   private static boolean free(CabinGarland.Rays rays, Vec3 at, Vec3 up, double w, double d, double h) {
      Vec3 foot = at.add(up.multiply(0.035));

      for (int i = 0; i < 5; i++) {
         Vec3 p = foot.add(new Vec3(i == 4 ? 0.0 : ((i & 1) == 0 ? w : -w), 0.0, i == 4 ? 0.0 : (i < 2 ? d : -d)));
         if (rays.cast(p, up, h - 0.02, true) > 0.0 || rays.pane(p, up, h - 0.01)) {
            return false;
         }
      }

      for (double y : new double[]{h * 0.5, h * 0.92}) {
         for (int ix = 0; ix < 4; ix++) {
            Vec3 way = new Vec3(ix == 0 ? 1.0 : (ix == 1 ? -1.0 : 0.0), 0.0, ix == 2 ? 1.0 : (ix == 3 ? -1.0 : 0.0));
            double r = (ix < 2 ? w : d) * 1.05;
            Vec3 p = at.add(up.multiply(y));
            if (rays.cast(p, way, r, true) > 0.0 || rays.pane(p, way, r + 0.012)) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean seen(CabinGarland.Rays rays, Vec3 eye, Vec3 p) {
      Vec3 d = p.subtract(eye);
      double l = d.length();
      d = d.multiply(1.0 / l);
      return rays.cast(eye, d, l, true) < 0.0 && !rays.pane(eye, d, l);
   }

   public record Layout(Map<VehicleKit, CabinToys.Place> places, Vec3 eye) {
      public Layout(Map<VehicleKit, CabinToys.Place> places, Vec3 eye) {
         places = Map.copyOf(places);
         this.places = places;
         this.eye = eye;
      }
   }

   public record Place(Vec3 at, double yaw, double size, Vec3 up) {
   }

   private record Stand(VehicleKit kit, double height, double wide, double deep, double from, double turn) {
   }
}
