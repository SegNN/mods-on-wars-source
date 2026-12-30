package com.flpv.data;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.LongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StructureCollisionWorld {
   private static final double EPS = 1.0E-6;
   private static final double SURFACE_TOLERANCE = 0.001;
   private static final int MAX_DEBUG_BOXES = 20000;
   private static final Map<Level, StructureCollisionWorld.LevelIndex> LEVELS = new WeakHashMap<>();

   private StructureCollisionWorld() {
   }

   public static void register(Level var0, long var1, FLPVStructures var3, double var4, double var6, double var8, int var10) {
      if (var0 != null && var1 > 0L && var3 != null) {
         StructureCollisionWorld.Instance var11 = createInstance(var1, var3, var4, var6, var8, var10);
         synchronized (LEVELS) {
            StructureCollisionWorld.LevelIndex var13 = LEVELS.computeIfAbsent(var0, var0x -> new StructureCollisionWorld.LevelIndex());
            StructureCollisionWorld.Instance var14 = var13.instances.put(var1, var11);
            if (var14 != null) {
               unindexChunks(var13, var14);
            }

            indexChunks(var13, var11);
         }

         FLPV.LOGGER
            .info(
               "Registered {} structure collider id={} side={} bounds={} movementParts={} projectileParts={}",
               new Object[]{var3.name(), var1, var0.isClientSide ? "client" : "server", var11.bounds, var11.movementParts.size(), var11.projectileParts.size()}
            );
      }
   }

   public static void unregister(Level var0, long var1) {
      if (var0 != null && var1 > 0L) {
         synchronized (LEVELS) {
            StructureCollisionWorld.LevelIndex var4 = LEVELS.get(var0);
            if (var4 != null) {
               StructureCollisionWorld.Instance var5 = var4.instances.remove(var1);
               if (var5 != null) {
                  unindexChunks(var4, var5);
               }

               if (var4.instances.isEmpty()) {
                  LEVELS.remove(var0);
               }
            }
         }
      }
   }

   public static void clear(Level var0) {
      if (var0 != null) {
         synchronized (LEVELS) {
            LEVELS.remove(var0);
         }
      }
   }

   public static void clearAll() {
      synchronized (LEVELS) {
         LEVELS.clear();
      }
   }

   public static List<VoxelShape> movementShapes(Level var0, AABB var1) {
      if (var0 != null && var1 != null) {
         List<StructureCollisionWorld.Instance> var2 = candidates(var0, var1);
         if (var2.isEmpty()) {
            return Collections.emptyList();
         } else {
            ArrayList<VoxelShape> var3 = new ArrayList<>();

            for (StructureCollisionWorld.Instance var5 : var2) {
               for (StructureCollisionWorld.CollisionPart var7 : var5.movementParts) {
                  if (var7.bounds.intersects(var1)) {
                     var3.add(var7.shape);
                  }
               }
            }

            return var3.isEmpty() ? Collections.emptyList() : var3;
         }
      } else {
         return Collections.emptyList();
      }
   }

   public static StructureCollisionWorld.StructureHit raycastProjectile(Level var0, Vec3 var1, Vec3 var2) {
      return raycast(var0, var1, var2, false);
   }

   public static boolean isProjectileCollisionAt(Level var0, Vec3 var1) {
      if (var0 != null && var1 != null) {
         AABB var2 = new AABB(var1, var1).inflate(0.001);

         for (StructureCollisionWorld.Instance var4 : candidates(var0, var2)) {
            for (StructureCollisionWorld.CollisionPart var6 : var4.projectileParts) {
               if (var6.bounds.inflate(0.001).intersects(var2)) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isMovementCollisionNear(Level var0, Vec3 var1) {
      if (var0 != null && var1 != null) {
         AABB var2 = new AABB(var1, var1).inflate(0.001);

         for (StructureCollisionWorld.Instance var4 : candidates(var0, var2)) {
            for (StructureCollisionWorld.CollisionPart var6 : var4.movementParts) {
               if (var6.bounds.inflate(0.001).intersects(var2)) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static StructureCollisionWorld.StructureHit raycastMovement(Level var0, Vec3 var1, Vec3 var2) {
      return raycast(var0, var1, var2, true);
   }

   public static List<AABB> debugMovementBoxes(Level var0, AABB var1) {
      return debugBoxes(var0, var1, true);
   }

   public static List<AABB> debugProjectileBoxes(Level var0, AABB var1) {
      return debugBoxes(var0, var1, false);
   }

   private static List<AABB> debugBoxes(Level var0, AABB var1, boolean var2) {
      if (var0 != null && var1 != null) {
         ArrayList<AABB> var3 = new ArrayList<>();

         for (StructureCollisionWorld.Instance var5 : candidates(var0, var1)) {
            for (StructureCollisionWorld.CollisionPart var8 : var2 ? var5.movementParts : var5.projectileParts) {
               if (var8.bounds.intersects(var1)) {
                  var3.add(var8.bounds);
                  if (var3.size() >= 20000) {
                     return var3;
                  }
               }
            }
         }

         return var3.isEmpty() ? Collections.emptyList() : var3;
      } else {
         return Collections.emptyList();
      }
   }

   private static StructureCollisionWorld.StructureHit raycast(Level var0, Vec3 var1, Vec3 var2, boolean var3) {
      if (var0 != null && var1 != null && var2 != null) {
         AABB var4 = new AABB(
               Math.min(var1.x, var2.x),
               Math.min(var1.y, var2.y),
               Math.min(var1.z, var2.z),
               Math.max(var1.x, var2.x),
               Math.max(var1.y, var2.y),
               Math.max(var1.z, var2.z)
            )
            .inflate(1.0E-6);
         StructureCollisionWorld.StructureHit var5 = null;
         double var6 = Double.POSITIVE_INFINITY;

         for (StructureCollisionWorld.Instance var9 : candidates(var0, var4)) {
            for (StructureCollisionWorld.CollisionPart var12 : var3 ? var9.movementParts : var9.projectileParts) {
               if (var12.bounds.intersects(var4) || var12.bounds.contains(var1)) {
                  Optional<Vec3> var13 = var12.bounds.clip(var1, var2);
                  Vec3 var14 = var13.orElse(var12.bounds.contains(var1) ? var1 : null);
                  if (var14 != null) {
                     double var15 = var1.distanceToSqr(var14);
                     if (var15 < var6) {
                        var6 = var15;
                        var5 = new StructureCollisionWorld.StructureHit(var9.id, var14, hitDirection(var12.bounds, var14, var1, var2));
                     }
                  }
               }
            }
         }

         return var5;
      } else {
         return null;
      }
   }

   private static List<StructureCollisionWorld.Instance> candidates(Level var0, AABB var1) {
      synchronized (LEVELS) {
         StructureCollisionWorld.LevelIndex var3 = LEVELS.get(var0);
         if (var3 != null && !var3.instances.isEmpty()) {
            int var4 = (int)Math.floor(var1.minX) >> 4;
            int var5 = (int)Math.floor(var1.maxX) >> 4;
            int var6 = (int)Math.floor(var1.minZ) >> 4;
            int var7 = (int)Math.floor(var1.maxZ) >> 4;
            LinkedHashSet<Long> var8 = null;

            for (int var9 = var4; var9 <= var5; var9++) {
               for (int var10 = var6; var10 <= var7; var10++) {
                  Set<Long> var11 = var3.chunks.get(ChunkPos.asLong(var9, var10));
                  if (var11 != null) {
                     if (var8 == null) {
                        var8 = new LinkedHashSet<>();
                     }

                     var8.addAll(var11);
                  }
               }
            }

            if (var8 == null) {
               return Collections.emptyList();
            } else {
               ArrayList<StructureCollisionWorld.Instance> var15 = new ArrayList<>();

               for (Long var17 : var8) {
                  StructureCollisionWorld.Instance var12 = var3.instances.get(var17);
                  if (var12 != null && (var12.bounds.intersects(var1) || var12.bounds.contains(var1.getCenter()))) {
                     var15.add(var12);
                  }
               }

               return var15;
            }
         } else {
            return Collections.emptyList();
         }
      }
   }

   private static void indexChunks(StructureCollisionWorld.LevelIndex var0, StructureCollisionWorld.Instance var1) {
      forEachChunk(var1.bounds, var2 -> var0.chunks.computeIfAbsent(var2, var0xx -> new LinkedHashSet<>()).add(var1.id));
   }

   private static void unindexChunks(StructureCollisionWorld.LevelIndex var0, StructureCollisionWorld.Instance var1) {
      forEachChunk(var1.bounds, var2 -> {
         Set var4 = var0.chunks.get(var2);
         if (var4 != null) {
            var4.remove(var1.id);
            if (var4.isEmpty()) {
               var0.chunks.remove(var2);
            }
         }
      });
   }

   private static void forEachChunk(AABB var0, LongConsumer var1) {
      int var2 = (int)Math.floor(var0.minX) >> 4;
      int var3 = (int)Math.floor(var0.maxX) >> 4;
      int var4 = (int)Math.floor(var0.minZ) >> 4;
      int var5 = (int)Math.floor(var0.maxZ) >> 4;

      for (int var6 = var2; var6 <= var3; var6++) {
         for (int var7 = var4; var7 <= var5; var7++) {
            var1.accept(ChunkPos.asLong(var6, var7));
         }
      }
   }

   private static StructureCollisionWorld.Instance createInstance(long var0, FLPVStructures var2, double var3, double var5, double var7, int var9) {
      BlockPos var10 = new BlockPos((int)Math.floor(var3), (int)Math.round(var5), (int)Math.floor(var7));
      List var11 = worldParts(StructureCollisionGeometry.collisionTemplateFor(var2, var9), var10);
      List var12 = worldParts(StructureCollisionGeometry.projectileCollisionTemplateFor(var2, var9), var10);
      if (var11.isEmpty()) {
         AABB var13 = StructureCollisionGeometry.worldBoundsFor(var2, var3, var5, var7, var9 * 90.0F);
         if (var13.getSize() > 1.0E-6) {
            var11 = List.of(new StructureCollisionWorld.CollisionPart(var13, Shapes.create(var13)));
            var12 = var11;
         }
      }

      AABB var14 = combinedBounds(var11, var12);
      return new StructureCollisionWorld.Instance(var0, var2, var14, List.copyOf(var11), List.copyOf(var12));
   }

   private static List<StructureCollisionWorld.CollisionPart> worldParts(StructureCollisionGeometry.CollisionTemplate var0, BlockPos var1) {
      if (var0 != null && !var0.relativeBoxes().isEmpty()) {
         ArrayList<StructureCollisionWorld.CollisionPart> var2 = new ArrayList<>();

         for (Entry<BlockPos, List<AABB>> var4 : var0.relativeBoxes().entrySet()) {
            BlockPos var5 = var1.offset(var4.getKey());

            for (AABB var7 : var4.getValue()) {
               AABB var8 = var7.move(var5.getX(), var5.getY(), var5.getZ());
               if (var8.getSize() > 1.0E-6) {
                  var2.add(new StructureCollisionWorld.CollisionPart(var8, Shapes.create(var8)));
               }
            }
         }

         return var2;
      } else {
         return Collections.emptyList();
      }
   }

   private static AABB combinedBounds(List<StructureCollisionWorld.CollisionPart> var0, List<StructureCollisionWorld.CollisionPart> var1) {
      AABB var2 = null;

      for (StructureCollisionWorld.CollisionPart var4 : var0) {
         var2 = var2 == null ? var4.bounds : minmax(var2, var4.bounds);
      }

      for (StructureCollisionWorld.CollisionPart var6 : var1) {
         var2 = var2 == null ? var6.bounds : minmax(var2, var6.bounds);
      }

      return var2 == null ? new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0) : var2;
   }

   private static AABB minmax(AABB var0, AABB var1) {
      return new AABB(
         Math.min(var0.minX, var1.minX),
         Math.min(var0.minY, var1.minY),
         Math.min(var0.minZ, var1.minZ),
         Math.max(var0.maxX, var1.maxX),
         Math.max(var0.maxY, var1.maxY),
         Math.max(var0.maxZ, var1.maxZ)
      );
   }

   private static Direction hitDirection(AABB var0, Vec3 var1, Vec3 var2, Vec3 var3) {
      double var4 = 1.0E-4;
      if (Math.abs(var1.x - var0.minX) <= var4) {
         return Direction.WEST;
      } else if (Math.abs(var1.x - var0.maxX) <= var4) {
         return Direction.EAST;
      } else if (Math.abs(var1.y - var0.minY) <= var4) {
         return Direction.DOWN;
      } else if (Math.abs(var1.y - var0.maxY) <= var4) {
         return Direction.UP;
      } else if (Math.abs(var1.z - var0.minZ) <= var4) {
         return Direction.NORTH;
      } else if (Math.abs(var1.z - var0.maxZ) <= var4) {
         return Direction.SOUTH;
      } else {
         Vec3 var6 = var3.subtract(var2);
         return Direction.getNearest(-var6.x, -var6.y, -var6.z);
      }
   }

   public static FLPVStructures projectileStructureAt(Level var0, Vec3 var1) {
      if (var0 != null && var1 != null) {
         AABB var2 = new AABB(var1, var1).inflate(0.001);

         for (StructureCollisionWorld.Instance var4 : candidates(var0, var2)) {
            for (StructureCollisionWorld.CollisionPart var6 : var4.projectileParts) {
               if (var6.bounds.inflate(0.001).intersects(var2)) {
                  return var4.structure;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static int roofOver(Level var0, int var1, int var2, int var3) {
      if (var0 == null) {
         return Integer.MIN_VALUE;
      } else {
         AABB var4 = new AABB(var1, var3, var2, var1 + 1.0, var3 + 1.0, var2 + 1.0);
         int var5 = Integer.MIN_VALUE;

         for (StructureCollisionWorld.Instance var7 : candidates(var0, var4)) {
            FLPVStructures var8 = var7.structure;
            if (var8 == FLPVStructures.MAIN_TENT_STRUCTURE
               || var8 == FLPVStructures.AMMO
               || var8 == FLPVStructures.MAINTENANCE
               || var8 == FLPVStructures.PVD_TENT
               || var8 == FLPVStructures.PVD_CORE) {
               AABB var9 = var7.bounds;
               if (!(var1 + 0.5 < var9.minX)
                  && !(var1 + 0.5 > var9.maxX)
                  && !(var2 + 0.5 < var9.minZ)
                  && !(var2 + 0.5 > var9.maxZ)
                  && !(var9.maxY < var3)
                  && !(var9.minY > var3 + 2.0)) {
                  var5 = Math.max(var5, (int)Math.ceil(var9.maxY));
               }
            }
         }

         return var5;
      }
   }

   public static FLPVStructures structureNear(Level var0, Vec3 var1) {
      if (var0 != null && var1 != null) {
         AABB var2 = new AABB(var1, var1).inflate(0.001);

         for (StructureCollisionWorld.Instance var4 : candidates(var0, var2)) {
            for (StructureCollisionWorld.CollisionPart var6 : var4.movementParts) {
               if (var6.bounds.inflate(0.001).intersects(var2)) {
                  return var4.structure;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private record CollisionPart(AABB bounds, VoxelShape shape) {
   }

   private record Instance(
      long id,
      FLPVStructures structure,
      AABB bounds,
      List<StructureCollisionWorld.CollisionPart> movementParts,
      List<StructureCollisionWorld.CollisionPart> projectileParts
   ) {
   }

   private static final class LevelIndex {
      private final Map<Long, StructureCollisionWorld.Instance> instances = new LinkedHashMap<>();
      private final Map<Long, Set<Long>> chunks = new LinkedHashMap<>();
   }

   public record StructureHit(long structureId, Vec3 location, Direction direction) {
   }
}
