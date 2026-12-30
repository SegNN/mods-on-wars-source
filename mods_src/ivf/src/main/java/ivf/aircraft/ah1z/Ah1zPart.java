package ivf.aircraft.ah1z;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;

public enum Ah1zPart {
   FUSELAGE(null),
   TAIL_BOOM(FUSELAGE),
   WING_LEFT(FUSELAGE),
   WING_RIGHT(FUSELAGE),
   SKID_LEFT(FUSELAGE),
   SKID_RIGHT(FUSELAGE),
   TAIL_SKID(TAIL_BOOM);

   private final Ah1zPart carrier;
   public static final double DECK_END = -4.6;

   private Ah1zPart(Ah1zPart carrier) {
      this.carrier = carrier;
   }

   public Ah1zPart carrier() {
      return this.carrier;
   }

   public String key() {
      return "/" + this.name().toLowerCase(Locale.ROOT);
   }

   public static Ah1zPart ofKey(String key) {
      for (Ah1zPart p : values()) {
         if (p.key().equals(key)) {
            return p;
         }
      }

      return null;
   }

   public static Ah1zPart.Region region(Vec3 c, Vec3 min, Vec3 max) {
      double x = c.x();
      double y = c.y();
      double z = c.z();
      double ax = Math.abs(x);
      String side = x > 0.0 ? "left" : "right";
      if (max.y() < 1.2 && ax > 0.75) {
         return new Ah1zPart.Region(x > 0.0 ? SKID_LEFT : SKID_RIGHT, "skid-" + side);
      } else if (ax > 0.85 && y >= 1.6 && y <= 2.6 && z >= -1.5 && z <= 1.4 && max.y() < 2.65) {
         return new Ah1zPart.Region(x > 0.0 ? WING_LEFT : WING_RIGHT, "wing_" + side);
      } else if (y > 2.3 && ax > 0.3 && ax < 1.7 && z >= -4.6 && z <= 1.2) {
         return new Ah1zPart.Region(FUSELAGE, "nacelle-" + side);
      } else if (y > 3.7 && ax < 0.7 && z >= -3.0 && z <= 2.0) {
         return new Ah1zPart.Region(FUSELAGE, "mast");
      } else if (z < -3.2 && y > 2.6 && z > -4.6) {
         return new Ah1zPart.Region(FUSELAGE, "fuselage");
      } else if (z < -3.2) {
         if (ax < 0.15 && max.y() < 1.7 && z < -10.9) {
            return new Ah1zPart.Region(TAIL_SKID, "tail_skid");
         } else if (ax < 0.3 && y > 2.55 && z < -9.2) {
            return new Ah1zPart.Region(TAIL_BOOM, "fin");
         } else {
            return ax > 0.25 && z < -9.2 && y > 1.85 && y < 2.15 ? new Ah1zPart.Region(TAIL_BOOM, "stabilizer") : new Ah1zPart.Region(TAIL_BOOM, "tail_boom");
         }
      } else {
         return new Ah1zPart.Region(FUSELAGE, "fuselage");
      }
   }

   public static Ah1zPart[] ofTriangles(List<Vec3> positions) {
      int n = positions.size() / 3;
      HashMap<List<Long>, Integer> keys = new HashMap<>();
      int[] vertex = new int[positions.size()];
      ArrayList<Vec3> points = new ArrayList<>();

      for (int i = 0; i < positions.size(); i++) {
         Vec3 p = positions.get(i);
         List<Long> k = List.of(Math.round(p.x() * 10000.0), Math.round(p.y() * 10000.0), Math.round(p.z() * 10000.0));
         vertex[i] = keys.computeIfAbsent(k, q -> {
            points.add(p);
            return points.size() - 1;
         });
      }

      int[] parent = new int[points.size()];
      int i = 0;

      while (i < parent.length) {
         parent[i] = i++;
      }

      for (int t = 0; t < n; t++) {
         for (int k = 1; k < 3; k++) {
            union(parent, vertex[3 * t], vertex[3 * t + k]);
         }
      }

      HashMap<Integer, List<Integer>> members = new HashMap<>();

      for (int v = 0; v < points.size(); v++) {
         members.computeIfAbsent(find(parent, v), q -> new ArrayList<>()).add(v);
      }

      HashMap<Integer, Ah1zPart> part = new HashMap<>();

      for (Entry<Integer, List<Integer>> e : members.entrySet()) {
         double sx = 0.0;
         double sy = 0.0;
         double sz = 0.0;
         double x0 = 1.0E9;
         double y0 = 1.0E9;
         double z0 = 1.0E9;
         double x1 = -1.0E9;
         double y1 = -1.0E9;
         double z1 = -1.0E9;

         for (int v : e.getValue()) {
            Vec3 p = points.get(v);
            sx += p.x();
            sy += p.y();
            sz += p.z();
            x0 = Math.min(x0, p.x());
            y0 = Math.min(y0, p.y());
            z0 = Math.min(z0, p.z());
            x1 = Math.max(x1, p.x());
            y1 = Math.max(y1, p.y());
            z1 = Math.max(z1, p.z());
         }

         int m = e.getValue().size();
         part.put(e.getKey(), region(new Vec3(sx / m, sy / m, sz / m), new Vec3(x0, y0, z0), new Vec3(x1, y1, z1)).part());
      }

      Ah1zPart[] out = new Ah1zPart[n];

      for (int t = 0; t < n; t++) {
         out[t] = part.get(find(parent, vertex[3 * t]));
      }

      return out;
   }

   private static int find(int[] parent, int a) {
      while (parent[a] != a) {
         parent[a] = parent[parent[a]];
         a = parent[a];
      }

      return a;
   }

   private static void union(int[] parent, int a, int b) {
      a = find(parent, a);
      b = find(parent, b);
      if (a != b) {
         parent[a] = b;
      }
   }

   public record Region(Ah1zPart part, String name) {
   }
}
