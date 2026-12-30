package ivf.aircraft.mi8;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;

public enum Mi8Part {
   FUSELAGE(null),
   TAIL_BOOM(FUSELAGE),
   GEAR_NOSE(FUSELAGE),
   GEAR_LEFT(FUSELAGE),
   GEAR_RIGHT(FUSELAGE);

   private final Mi8Part carrier;

   private Mi8Part(Mi8Part carrier) {
      this.carrier = carrier;
   }

   public Mi8Part carrier() {
      return this.carrier;
   }

   public String key() {
      return "/" + this.name().toLowerCase(Locale.ROOT);
   }

   public static Mi8Part ofKey(String key) {
      for (Mi8Part p : values()) {
         if (p.key().equals(key)) {
            return p;
         }
      }

      return null;
   }

   public boolean gear() {
      return this == GEAR_NOSE || this == GEAR_LEFT || this == GEAR_RIGHT;
   }

   public static Mi8Part.Region region(Vec3 c, Vec3 min, Vec3 max) {
      double x = c.x();
      double y = c.y();
      double z = c.z();
      double ax = Math.abs(x);
      String side = x > 0.0 ? "left" : "right";
      if (!(z >= -3.6) || !(z <= -1.8) || (!(ax > 2.4) || !(y < 1.2)) && (!(ax > 1.55) || !(min.y() < 0.5))) {
         if (ax < 0.45 && z >= 2.2 && z <= 3.7 && min.y() < 0.3 && max.y() < 1.2) {
            return new Mi8Part.Region(GEAR_NOSE, "gear-nose");
         } else if (z < -6.6) {
            return new Mi8Part.Region(TAIL_BOOM, z < -15.3 ? "fin" : "tail_boom");
         } else if (ax > 1.6 && y < 1.95 && z >= -3.7 && z <= 2.7) {
            return new Mi8Part.Region(FUSELAGE, "tank-" + side);
         } else if (y > 4.3 && ax < 0.55 && z >= -2.6 && z <= 0.2) {
            return new Mi8Part.Region(FUSELAGE, "mast");
         } else {
            return y >= 3.55 && z < 3.6 && z > -6.6 ? new Mi8Part.Region(FUSELAGE, "engine-" + side) : new Mi8Part.Region(FUSELAGE, z > 3.0 ? "nose" : "cabin");
         }
      } else {
         return new Mi8Part.Region(x > 0.0 ? GEAR_LEFT : GEAR_RIGHT, (ax > 2.4 ? "wheel-" : "gear-") + side);
      }
   }

   public static Mi8Part[] ofTriangles(List<Vec3> positions) {
      Mi8Part.Region[] regions = regionsOfTriangles(positions);
      Mi8Part[] out = new Mi8Part[regions.length];

      for (int t = 0; t < out.length; t++) {
         out[t] = regions[t].part();
      }

      return out;
   }

   public static Mi8Part.Region[] regionsOfTriangles(List<Vec3> positions) {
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

      HashMap<Integer, Mi8Part.Region> part = new HashMap<>();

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
         part.put(e.getKey(), region(new Vec3(sx / m, sy / m, sz / m), new Vec3(x0, y0, z0), new Vec3(x1, y1, z1)));
      }

      Mi8Part.Region[] out = new Mi8Part.Region[n];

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

   public record Region(Mi8Part part, String name) {
   }
}
