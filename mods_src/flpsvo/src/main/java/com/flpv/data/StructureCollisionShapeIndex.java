package com.flpv.data;

import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StructureCollisionShapeIndex {
   private static final Map<StructureCollisionShapeIndex.Key, VoxelShape> MOVEMENT_SHAPES = new ConcurrentHashMap<>();
   private static final Map<StructureCollisionShapeIndex.Key, VoxelShape> PROJECTILE_SHAPES = new ConcurrentHashMap<>();
   private static final Map<BlockPos, VoxelShape> MOVEMENT_SHAPES_BY_POS = new ConcurrentHashMap<>();
   private static final Map<BlockPos, VoxelShape> PROJECTILE_SHAPES_BY_POS = new ConcurrentHashMap<>();

   private StructureCollisionShapeIndex() {
   }

   public static VoxelShape shapeFor(BlockGetter var0, BlockPos var1) {
      return var0 instanceof Level var2
         ? MOVEMENT_SHAPES.getOrDefault(key(var2, var1), Shapes.empty())
         : MOVEMENT_SHAPES_BY_POS.getOrDefault(var1, Shapes.empty());
   }

   public static VoxelShape projectileShapeFor(BlockGetter var0, BlockPos var1) {
      return var0 instanceof Level var2
         ? PROJECTILE_SHAPES.getOrDefault(key(var2, var1), Shapes.empty())
         : PROJECTILE_SHAPES_BY_POS.getOrDefault(var1, Shapes.empty());
   }

   public static void putAll(Level var0, Map<BlockPos, VoxelShape> var1) {
      putAll(var0, var1, var1);
   }

   public static void putAll(Level var0, Map<BlockPos, VoxelShape> var1, Map<BlockPos, VoxelShape> var2) {
      if (var0 != null) {
         putShapes(var0, var1, MOVEMENT_SHAPES, MOVEMENT_SHAPES_BY_POS);
         putShapes(var0, var2, PROJECTILE_SHAPES, PROJECTILE_SHAPES_BY_POS);
      }
   }

   private static void putShapes(
      Level var0, Map<BlockPos, VoxelShape> var1, Map<StructureCollisionShapeIndex.Key, VoxelShape> var2, Map<BlockPos, VoxelShape> var3
   ) {
      if (var1 != null && !var1.isEmpty()) {
         for (Entry var5 : var1.entrySet()) {
            if (var5.getValue() != null && !((VoxelShape)var5.getValue()).isEmpty()) {
               BlockPos var6 = ((BlockPos)var5.getKey()).immutable();
               var2.put(key(var0, var6), (VoxelShape)var5.getValue());
               var3.put(var6, (VoxelShape)var5.getValue());
            }
         }
      }
   }

   public static void removeAll(Level var0, Iterable<BlockPos> var1) {
      if (var0 != null && var1 != null) {
         for (BlockPos var3 : var1) {
            BlockPos var4 = var3.immutable();
            MOVEMENT_SHAPES.remove(key(var0, var4));
            PROJECTILE_SHAPES.remove(key(var0, var4));
            rebuildFallbackShape(var4, MOVEMENT_SHAPES, MOVEMENT_SHAPES_BY_POS);
            rebuildFallbackShape(var4, PROJECTILE_SHAPES, PROJECTILE_SHAPES_BY_POS);
         }
      }
   }

   public static void clear(Level var0) {
      if (var0 != null) {
         clear(var0, MOVEMENT_SHAPES, MOVEMENT_SHAPES_BY_POS);
         clear(var0, PROJECTILE_SHAPES, PROJECTILE_SHAPES_BY_POS);
      }
   }

   public static void clearAll() {
      MOVEMENT_SHAPES.clear();
      PROJECTILE_SHAPES.clear();
      MOVEMENT_SHAPES_BY_POS.clear();
      PROJECTILE_SHAPES_BY_POS.clear();
   }

   private static void clear(Level var0, Map<StructureCollisionShapeIndex.Key, VoxelShape> var1, Map<BlockPos, VoxelShape> var2) {
      ResourceKey var3 = var0.dimension();
      boolean var4 = var0.isClientSide;
      KeySetView<BlockPos, Boolean> var5 = ConcurrentHashMap.newKeySet();
      Iterator var6 = var1.keySet().iterator();

      while (var6.hasNext()) {
         StructureCollisionShapeIndex.Key var7 = (StructureCollisionShapeIndex.Key)var6.next();
         if (var7.dimension().equals(var3) && var7.clientSide() == var4) {
            var5.add(var7.pos());
            var6.remove();
         }
      }

      for (BlockPos var8 : var5) {
         rebuildFallbackShape(var8, var1, var2);
      }
   }

   private static void rebuildFallbackShape(BlockPos var0, Map<StructureCollisionShapeIndex.Key, VoxelShape> var1, Map<BlockPos, VoxelShape> var2) {
      for (Entry var4 : var1.entrySet()) {
         if (((StructureCollisionShapeIndex.Key)var4.getKey()).pos().equals(var0)) {
            var2.put(var0, (VoxelShape)var4.getValue());
            return;
         }
      }

      var2.remove(var0);
   }

   private static StructureCollisionShapeIndex.Key key(Level var0, BlockPos var1) {
      return new StructureCollisionShapeIndex.Key(var0.dimension(), var0.isClientSide, var1.immutable());
   }

   private record Key(ResourceKey<Level> dimension, boolean clientSide, BlockPos pos) {
   }
}
