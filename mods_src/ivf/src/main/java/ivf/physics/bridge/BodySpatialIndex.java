package ivf.physics.bridge;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class BodySpatialIndex {
   private final Map<BodySpatialIndex.Cell, List<BodyHandle>> grid = new HashMap<>();
   private final Map<BodyHandle, CollisionBox> bounds = new LinkedHashMap<>();
   private final List<BodyHandle> large = new ArrayList<>();

   public void rebuild(Map<BodyHandle, CollisionBox> boxes) {
      this.grid.clear();
      this.bounds.clear();
      this.large.clear();
      this.bounds.putAll(boxes);
      boxes.forEach((body, box) -> {
         List<BodySpatialIndex.Cell> cells = cells(box);
         if (cells == null) {
            this.large.add(body);
         } else {
            for (BodySpatialIndex.Cell cell : cells) {
               this.grid.computeIfAbsent(cell, k -> new ArrayList<>()).add(body);
            }
         }
      });
   }

   public List<BodyHandle> query(CollisionBox box) {
      List<BodySpatialIndex.Cell> cells = cells(box);
      LinkedHashSet<BodyHandle> candidates = new LinkedHashSet<>(this.large);
      if (cells == null) {
         candidates.addAll(this.bounds.keySet());
      } else {
         for (BodySpatialIndex.Cell cell : cells) {
            candidates.addAll(this.grid.getOrDefault(cell, List.of()));
         }
      }

      candidates.removeIf(body -> !intersects(box, this.bounds.get(body)));
      return List.copyOf(candidates);
   }

   private static boolean intersects(CollisionBox a, CollisionBox b) {
      return a.minimum().x() <= b.maximum().x()
         && b.minimum().x() <= a.maximum().x()
         && a.minimum().y() <= b.maximum().y()
         && b.minimum().y() <= a.maximum().y()
         && a.minimum().z() <= b.maximum().z()
         && b.minimum().z() <= a.maximum().z();
   }

   private static List<BodySpatialIndex.Cell> cells(CollisionBox box) {
      Vec3 lo = box.minimum();
      Vec3 hi = box.maximum();
      long x0 = (long)Math.floor(lo.x() / 8.0);
      long y0 = (long)Math.floor(lo.y() / 8.0);
      long z0 = (long)Math.floor(lo.z() / 8.0);
      long x1 = (long)Math.floor(hi.x() / 8.0);
      long y1 = (long)Math.floor(hi.y() / 8.0);
      long z1 = (long)Math.floor(hi.z() / 8.0);
      double count = (double)(x1 - x0 + 1L) * (y1 - y0 + 1L) * (z1 - z0 + 1L);
      if (!(count > 4096.0) && !(count < 1.0)) {
         ArrayList<BodySpatialIndex.Cell> cells = new ArrayList<>((int)count);

         for (long x = x0; x <= x1; x++) {
            for (long y = y0; y <= y1; y++) {
               for (long z = z0; z <= z1; z++) {
                  cells.add(new BodySpatialIndex.Cell(x, y, z));
               }
            }
         }

         return cells;
      } else {
         return null;
      }
   }

   private record Cell(long x, long y, long z) {
   }
}
