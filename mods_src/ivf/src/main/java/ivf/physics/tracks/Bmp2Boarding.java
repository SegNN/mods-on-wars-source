package ivf.physics.tracks;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

public final class Bmp2Boarding {
   public static final List<Bmp2Boarding.Portal> PORTALS = build(
      Bmp2Crew.HATCHES, Bmp2Spec.solids(), i -> i < 6 ? TrackedSpec.Entry.ROOF : (i < 8 ? TrackedSpec.Entry.REAR : TrackedSpec.Entry.NONE)
   );
   public static final double MOUTH = 0.45;
   private static final Map<TrackedSpec, List<Bmp2Boarding.Portal>> CACHE = new IdentityHashMap<>();

   public static List<Bmp2Boarding.Portal> portals(TrackedSpec spec) {
      if (spec == TrackedSpec.BMP2) {
         return PORTALS;
      } else {
         synchronized (CACHE) {
            return CACHE.computeIfAbsent(spec, s -> build(s.hatches(), s.solids(), s::entry));
         }
      }
   }

   private static List<Bmp2Boarding.Portal> build(List<Bmp2Crew.Hatch> hatches, List<QmpBmp2Geometry.Solid> solids, IntFunction<TrackedSpec.Entry> entry) {
      ArrayList<Bmp2Boarding.Portal> portals = new ArrayList<>();

      for (int i = 0; i < hatches.size(); i++) {
         TrackedSpec.Entry kind = entry.apply(i);
         if (kind != TrackedSpec.Entry.NONE) {
            Bmp2Crew.Hatch hatch = hatches.get(i);
            String group = hatch.turret() ? "turret" : "hull";
            List<Vec3> points = solids.stream()
               .filter(s -> s.group().equals(group) && s.mesh().equals(hatch.mesh()))
               .flatMap(s -> s.shape().vertices().stream())
               .toList();
            if (points.isEmpty()) {
               throw new IllegalStateException("No solid for the entry " + hatch.mesh());
            }

            double minX = points.stream().mapToDouble(Vec3::x).min().orElseThrow();
            double maxX = points.stream().mapToDouble(Vec3::x).max().orElseThrow();
            double minY = points.stream().mapToDouble(Vec3::y).min().orElseThrow();
            double maxY = points.stream().mapToDouble(Vec3::y).max().orElseThrow();
            double minZ = points.stream().mapToDouble(Vec3::z).min().orElseThrow();
            double maxZ = points.stream().mapToDouble(Vec3::z).max().orElseThrow();
            boolean rear = kind == TrackedSpec.Entry.REAR;
            Vec3 center = new Vec3((minX + maxX) / 2.0, rear ? (minY + maxY) / 2.0 : minY, rear ? maxZ : (minZ + maxZ) / 2.0);
            portals.add(
               new Bmp2Boarding.Portal(
                  i,
                  center,
                  new Vec3(
                     Math.max(0.1, (maxX - minX) / 2.0 - 0.07),
                     rear ? Math.max(0.1, (maxY - minY) / 2.0 - 0.1) : 0.025,
                     rear ? 0.025 : Math.max(0.1, (maxZ - minZ) / 2.0 - 0.07)
                  ),
                  rear,
                  rear ? maxZ - minZ : maxY - minY
               )
            );
         }
      }

      return List.copyOf(portals);
   }

   private Bmp2Boarding() {
   }

   public record Portal(int hatch, Vec3 center, Vec3 half, boolean rear, double lid) {
      public Portal(int hatch, Vec3 center, Vec3 half, boolean rear) {
         this(hatch, center, half, rear, 0.0);
      }

      public double intersect(Vec3 start, Vec3 end) {
         Vec3 delta = end.subtract(start);
         double origin = this.rear ? start.z() : start.y();
         double d = this.rear ? delta.z() : delta.y();
         double plane = this.rear ? this.center.z() : this.center.y();
         if (this.rear ? !(d <= 1.0E-9) && !(origin >= plane) : !(d >= -1.0E-9) && !(origin <= plane)) {
            double t = (plane - origin) / d;
            if (!(t < 0.0) && !(t > 1.0)) {
               Vec3 p = start.lerp(end, t).subtract(this.center);
               return !(Math.abs(p.x()) <= this.half.x()) || (this.rear ? !(Math.abs(p.y()) <= this.half.y()) : !(Math.abs(p.z()) <= this.half.z()))
                  ? Double.POSITIVE_INFINITY
                  : t;
            } else {
               return Double.POSITIVE_INFINITY;
            }
         } else {
            return Double.POSITIVE_INFINITY;
         }
      }

      public double mouth(Vec3 start, Vec3 end, double depth) {
         Vec3 delta = end.subtract(start);
         double origin = this.rear ? start.z() : start.y();
         double d = this.rear ? delta.z() : delta.y();
         double plane = this.rear ? this.center.z() - this.lid - depth : this.center.y() + this.lid + depth;
         if (this.rear ? !(d <= 1.0E-9) && !(origin >= plane) : !(d >= -1.0E-9) && !(origin <= plane)) {
            double t = (plane - origin) / d;
            if (!(t < 0.0) && !(t > 1.0)) {
               Vec3 p = start.lerp(end, t).subtract(this.center);
               double margin = 0.05 + depth;
               return !(Math.abs(p.x()) <= this.half.x() + margin)
                     || (this.rear ? !(Math.abs(p.y()) <= this.half.y() + margin) : !(Math.abs(p.z()) <= this.half.z() + margin))
                  ? Double.POSITIVE_INFINITY
                  : t;
            } else {
               return Double.POSITIVE_INFINITY;
            }
         } else {
            return Double.POSITIVE_INFINITY;
         }
      }

      public boolean admits(int seat) {
         return this.admits(TrackedSpec.BMP2, seat);
      }

      public boolean admits(TrackedSpec spec, int seat) {
         return seat >= 0 && seat < spec.seats().size() && spec.seat(seat).entries().contains(this.hatch);
      }
   }
}
