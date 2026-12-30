package com.flpv.inbound.warhead;

import com.flpv.inbound.entity.DebrisEntity;
import com.flpv.inbound.registry.BlockDataMap;
import com.flpv.inbound.registry.ModDataMaps;
import com.flpv.inbound.util.Terrain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class DebrisSpawner {
   private static List<BlockState> burnStates;

   private DebrisSpawner() {
   }

   public static List<BlockState> palette(ServerLevel var0, BlockDataMap<List<Integer>> var1) {
      record Piece(int slot, String block, BlockState state) {
      }

      ArrayList<Piece> var2 = new ArrayList<>();

      var1.entries().forEach((var1x, var2x) -> {
         BlockState var3 = var1x.defaultBlockState();

         for (int var5 : var2x) {
            var2.add(new Piece(var5, BuiltInRegistries.BLOCK.getKey(var1x).toString(), var3));
         }
      });
      var2.sort(Comparator.comparingInt(Piece::slot).thenComparing(Piece::block));
      return var2.stream().map(Piece::state).toList();
   }

   private static List<BlockState> burning() {
      if (burnStates == null) {
         BlockState var0 = Blocks.CAMPFIRE.defaultBlockState();
         if (var0.hasProperty(BlockStateProperties.LIT)) {
            var0 = (BlockState)var0.setValue(BlockStateProperties.LIT, true);
         }

         burnStates = List.of(var0, Blocks.FIRE.defaultBlockState(), Blocks.FIRE.defaultBlockState());
      }

      return burnStates;
   }

   public static int drone(ServerLevel var0, Vec3 var1, GroundMaterial var2) {
      return spawnGround(var0, var1, var2.debris(), false, 0.7, 0.3, 0.8)
         + spawn(var0, var1, palette(var0, ModDataMaps.DEBRIS_DRONE), false, 0.7, 0.3, 0.8)
         + spawnBurning(var0, var1, 0.7, 0.3, 0.8);
   }

   public static int missile(ServerLevel var0, Vec3 var1, GroundMaterial var2) {
      return spawnGround(var0, var1, var2.debris(), false, 1.0, 0.4, 1.1)
         + spawnCharred(var0, var1, 1.0, 0.4, 1.1)
         + spawn(var0, var1, palette(var0, ModDataMaps.DEBRIS_MISSILE), false, 1.0, 0.4, 1.1)
         + spawnBurning(var0, var1, 1.0, 0.4, 1.1);
   }

   public static int wreck(ServerLevel var0, Vec3 var1, Vec3 var2, double var3) {
      RandomSource var5 = var0.random;
      List<BlockState> var6 = var3 > 2.5 ? palette(var0, ModDataMaps.DEBRIS_MISSILE) : palette(var0, ModDataMaps.DEBRIS_DRONE);
      byte var7 = 1;
      Vec3 var8 = var2.lengthSqr() > 4.0 ? var2.normalize().scale(2.0) : var2;
      double var9 = Math.min(2.5, 0.4 + var3 * 0.3);
      int var11 = 0;

      for (int var12 = 0; var12 < var7; var12++) {
         for (BlockState var14 : var6) {
            var11 += wreckPiece(var0, var1, var14, false, true, var8, var9, var5);
         }

         for (BlockState var17 : palette(var0, ModDataMaps.DEBRIS_EMBERS)) {
            var11 += wreckPiece(var0, var1, var17, true, true, var8, var9, var5);
         }

         for (BlockState var18 : burning()) {
            var11 += wreckPiece(var0, var1, var18, true, false, var8, var9, var5);
         }
      }

      return var11;
   }

   private static int wreckPiece(ServerLevel var0, Vec3 var1, BlockState var2, boolean var3, boolean var4, Vec3 var5, double var6, RandomSource var8) {
      Vec3 var9 = var1.add((var8.nextDouble() - 0.5) * var6 * 2.0, (var8.nextDouble() - 0.5) * var6, (var8.nextDouble() - 0.5) * var6 * 2.0);
      var0.addFreshEntity(DebrisEntity.create(var0, var9, var2, var3, var4, var5.add(velocity(var8, 0.45, -0.15, 0.35))));
      return 1;
   }

   private static int spawn(ServerLevel var0, Vec3 var1, List<BlockState> var2, boolean var3, double var4, double var6, double var8) {
      for (BlockState var11 : var2) {
         var0.addFreshEntity(DebrisEntity.create(var0, start(var0.random, var1), var11, var3, true, velocity(var0.random, var4, var6, var8)));
      }

      return var2.size();
   }

   private static int spawnGround(ServerLevel var0, Vec3 var1, List<BlockState> var2, boolean var3, double var4, double var6, double var8) {
      BlockPos var10 = BlockPos.containing(var1.add(0.0, -1.0E-5, 0.0));
      boolean var11 = Terrain.ready(var0, var10) && SurfaceBlocks.solid(var0, var10, var0.getBlockState(var10)) && SurfaceBlocks.cohesive(var0.getBlockState(var10));

      for (BlockState var13 : var2) {
         var0.addFreshEntity(DebrisEntity.ground(var0, start(var0.random, var1), var13, var3, true, velocity(var0.random, var4, var6, var8), var11));
      }

      return var2.size();
   }

   private static int spawnCharred(ServerLevel var0, Vec3 var1, double var2, double var4, double var6) {
      return spawnGround(var0, var1, palette(var0, ModDataMaps.DEBRIS_EMBERS), true, var2, var4, var6)
         + spawnGround(var0, var1, palette(var0, ModDataMaps.DEBRIS_ASH), false, var2, var4, var6);
   }

   private static int spawnBurning(ServerLevel var0, Vec3 var1, double var2, double var4, double var6) {
      for (BlockState var9 : burning()) {
         var0.addFreshEntity(DebrisEntity.create(var0, start(var0.random, var1), var9, true, false, velocity(var0.random, var2, var4, var6)));
      }

      return burning().size();
   }

   private static Vec3 start(RandomSource var0, Vec3 var1) {
      return var1.add((var0.nextDouble() - 0.5) * 2.4, 1.5 + var0.nextDouble() * 1.5, (var0.nextDouble() - 0.5) * 2.4);
   }

   private static Vec3 velocity(RandomSource var0, double var1, double var3, double var5) {
      return new Vec3((var0.nextDouble() * 2.0 - 1.0) * var1, var3 + var0.nextDouble() * (var5 - var3), (var0.nextDouble() * 2.0 - 1.0) * var1);
   }
}
