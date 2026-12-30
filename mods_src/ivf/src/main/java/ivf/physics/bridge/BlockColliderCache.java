package ivf.physics.bridge;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class BlockColliderCache implements AutoCloseable {
   private final PhysicsWorld world;
   private final String namespace;
   private final int maximumCells;
   private final Map<BlockColliderCache.Cell, BlockColliderCache.Entry> entries = new LinkedHashMap<>();
   private boolean closed;

   public BlockColliderCache(PhysicsWorld world, String namespace, int maximumCells) {
      this.world = Objects.requireNonNull(world);
      if (namespace != null && !namespace.isBlank() && maximumCells >= 1 && maximumCells <= 7000) {
         this.namespace = namespace;
         this.maximumCells = maximumCells;
      } else {
         throw new IllegalArgumentException("Terrain cache budget/ID");
      }
   }

   public void synchronize(Collection<BlockColliderCache.Cell> requested, BlockColliderCache.Source source) {
      if (this.closed) {
         throw new IllegalStateException("Closed terrain cache");
      } else {
         Set<BlockColliderCache.Cell> cells = new LinkedHashSet<>(requested);
         if (cells.size() > this.maximumCells) {
            throw new IllegalArgumentException("Terrain region exceeds " + this.maximumCells + " cells");
         } else {
            Map<BlockColliderCache.Cell, List<CollisionBox>> prepared = new LinkedHashMap<>();

            for (BlockColliderCache.Cell cell : cells) {
               prepared.put(cell, List.copyOf(source.read(cell).orElseThrow(() -> new BlockColliderCache.UnavailableRegionException(cell))));
            }

            ArrayList<BlockColliderCache.Cell> obsolete = new ArrayList<>();
            this.entries.forEach((cellx, e) -> {
               if (!prepared.containsKey(cellx) || !e.boxes().equals(prepared.get(cellx))) {
                  obsolete.add(cellx);
               }
            });

            for (BlockColliderCache.Cell cell : obsolete) {
               this.world.removeBody(this.entries.remove(cell).handle());
            }

            for (Map.Entry<BlockColliderCache.Cell, List<CollisionBox>> item : prepared.entrySet()) {
               if (!this.entries.containsKey(item.getKey()) && !item.getValue().isEmpty()) {
                  String id = this.namespace + "/block/" + item.getKey().x() + "/" + item.getKey().y() + "/" + item.getKey().z();
                  List<ShapeChild> shapes = new ArrayList<>();

                  for (int i = 0; i < item.getValue().size(); i++) {
                     CollisionBox box = item.getValue().get(i);
                     shapes.add(new ShapeChild("box/" + i, box.center(), Quat.IDENTITY, new ShapeSpec.Box(box.halfExtents())));
                  }

                  BodyHandle body = this.world
                     .addBody(new BodyDefinition(id, shapes, null, item.getKey().origin(), Quat.IDENTITY, Vec3.ZERO, Vec3.ZERO, 0.8, 0.0));
                  this.entries.put(item.getKey(), new BlockColliderCache.Entry(item.getValue(), body));
               }
            }
         }
      }
   }

   public int bodyCount() {
      return this.entries.size();
   }

   public List<BodyHandle> bodies() {
      return this.entries.values().stream().map(BlockColliderCache.Entry::handle).toList();
   }

   public static Set<BlockColliderCache.Cell> cells(CollisionBox bounds, int border, int maximum) {
      if (border >= 0 && border <= 8 && maximum >= 1) {
         long x0 = (long)Math.floor(bounds.minimum().x()) - border;
         long y0 = (long)Math.floor(bounds.minimum().y()) - border;
         long z0 = (long)Math.floor(bounds.minimum().z()) - border;
         long x1 = (long)Math.floor(bounds.maximum().x()) + border;
         long y1 = (long)Math.floor(bounds.maximum().y()) + border;
         long z1 = (long)Math.floor(bounds.maximum().z()) + border;
         if (x0 >= -2147483648L
            && y0 >= -2147483648L
            && z0 >= -2147483648L
            && x1 <= 2147483647L
            && y1 <= 2147483647L
            && z1 <= 2147483647L
            && !((double)(x1 - x0 + 1L) * (y1 - y0 + 1L) * (z1 - z0 + 1L) > maximum)) {
            Set<BlockColliderCache.Cell> result = new LinkedHashSet<>();

            for (long x = x0; x <= x1; x++) {
               for (long y = y0; y <= y1; y++) {
                  for (long z = z0; z <= z1; z++) {
                     result.add(new BlockColliderCache.Cell((int)x, (int)y, (int)z));
                  }
               }
            }

            return Collections.unmodifiableSet(result);
         } else {
            throw new IllegalArgumentException("Collision region budget/range");
         }
      } else {
         throw new IllegalArgumentException("Region budget");
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         for (BlockColliderCache.Entry e : this.entries.values()) {
            this.world.removeBody(e.handle());
         }

         this.entries.clear();
         this.closed = true;
      }
   }

   public record Cell(int x, int y, int z) {
      public Vec3 origin() {
         return new Vec3(this.x, this.y, this.z);
      }
   }

   private record Entry(List<CollisionBox> boxes, BodyHandle handle) {
   }

   @FunctionalInterface
   public interface Source {
      Optional<List<CollisionBox>> read(BlockColliderCache.Cell var1);
   }

   public static final class UnavailableRegionException extends IllegalStateException {
      private static final long serialVersionUID = 1L;

      public UnavailableRegionException(BlockColliderCache.Cell cell) {
         super("Collision chunk unavailable at " + cell);
      }
   }
}
