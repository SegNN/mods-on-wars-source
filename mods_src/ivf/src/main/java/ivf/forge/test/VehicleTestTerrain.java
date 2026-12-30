package ivf.forge.test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

final class VehicleTestTerrain {
   private static ServerLevel level;
   private static BlockPos origin;
   private static int length = -1;
   private static BlockState[] before;
   private static final List<ChunkPos> forced = new ArrayList<>();
   private static final List<ChunkPos> needed = new ArrayList<>();
   private static final int LOW = -1;
   private static final int HIGH = 7;
   private static final int HALF_WIDTH = 16;
   static final int ABOVE_TERRAIN = 291;
   private static int halfWidth = 16;

   private VehicleTestTerrain() {
   }

   static void whenReady(GameTestHelper h, Runnable run) {
      ServerLevel world = level;
      BlockPos p = origin;
      int width = halfWidth;
      int road = length;
      whenReady(h, level, List.copyOf(needed), origin.getY(), () -> {
         clear(world, p, width, road);
         run.run();
      });
   }

   private static void clear(ServerLevel world, BlockPos p, int width, int road) {
      AABB box = new AABB(
         p.getX() - width, p.getY() + -1, p.getZ() - 16, p.getX() + width + 1, p.getY() + 7 + 1, p.getZ() + road + 1
      );

      for (Entity e : world.getEntities(
         (Entity)null, box, ex -> ex instanceof ItemEntity || ex instanceof FallingBlockEntity || ex instanceof LivingEntity && !(ex instanceof Player)
      )) {
         e.discard();
      }
   }

   static void whenReady(GameTestHelper h, ServerLevel world, List<ChunkPos> chunks, int y, Runnable run) {
      if (chunks.stream().allMatch(c -> world.isPositionEntityTicking(new BlockPos(c.getMinBlockX() + 8, y, c.getMinBlockZ() + 8)) && world.areEntitiesLoaded(c.toLong()))) {
         run.run();
      } else {
         readyChunks(world);
         LockSupport.parkNanos(50000000L);
         h.runAfterDelay(1L, () -> whenReady(h, world, chunks, y, run));
      }
   }

   static void readyChunks(ServerLevel world) {
      for (int pass = 0; pass < 2; pass++) {
         world.getChunkSource().tick(() -> true, false);
         int i = 0;

         while (i < 4096 && world.getChunkSource().pollTask()) {
            i++;
         }
      }
   }

   static int surface(ServerLevel world, int x, int z) {
      world.getChunk(x >> 4, z >> 4);
      return world.getHeight(Types.MOTION_BLOCKING, x, z);
   }

   private static int index(int x, int y, int z) {
      return ((x + halfWidth) * 9 + (y - -1)) * (length + 17) + z + 16;
   }

   static BlockPos track(GameTestHelper h, int length, int step, boolean singleBlock) {
      return track(h, h.absolutePos(new BlockPos(6, 291, 6)), length, step, singleBlock);
   }

   static BlockPos track(GameTestHelper h, BlockPos p, int length, int step, boolean singleBlock) {
      return track(h, p, length, step, singleBlock, 16);
   }

   static BlockPos track(GameTestHelper h, int length, int step, boolean singleBlock, int halfWidth) {
      return track(h, h.absolutePos(new BlockPos(6, 291, 6)), length, step, singleBlock, halfWidth);
   }

   static BlockPos track(GameTestHelper h, BlockPos p, int length, int step, boolean singleBlock, int halfWidth) {
      release();
      VehicleTestTerrain.halfWidth = halfWidth;
      ServerLevel world = h.getLevel();

      for (int cx = p.getX() - halfWidth >> 4; cx <= p.getX() + halfWidth >> 4; cx++) {
         for (int cz = p.getZ() - 16 >> 4; cz <= p.getZ() + length + 12 >> 4; cz++) {
            ChunkPos chunk = new ChunkPos(cx, cz);
            needed.add(chunk);
            if (!world.getForcedChunks().contains(chunk.toLong())) {
               world.setChunkForced(cx, cz, true);
               forced.add(chunk);
            }

            world.getChunk(cx, cz);
         }
      }

      int i = 0;

      while (i < 256 && world.getChunkSource().pollTask()) {
         i++;
      }

      level = world;
      origin = p;
      VehicleTestTerrain.length = length;
      before = new BlockState[(2 * halfWidth + 1) * 9 * (length + 17)];

      for (int x = -halfWidth; x <= halfWidth; x++) {
         for (int y = -1; y <= 7; y++) {
            for (int z = -16; z <= length; z++) {
               before[index(x, y, z)] = world.getBlockState(p.offset(x, y, z));
            }
         }
      }

      for (int x = -halfWidth; x <= halfWidth; x++) {
         for (int z = -16; z <= length; z++) {
            for (int y = 0; y <= 7; y++) {
               world.setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }

            world.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      if (singleBlock) {
         world.setBlockAndUpdate(p.offset(0, 0, 12), Blocks.STONE.defaultBlockState());
      } else if (step > 0) {
         for (int x = -halfWidth; x <= halfWidth; x++) {
            for (int z = 12; z <= length; z++) {
               for (int y = 0; y < step; y++) {
                  world.setBlockAndUpdate(p.offset(x, y, z), Blocks.STONE.defaultBlockState());
               }
            }
         }
      }

      readyChunks(world);
      return p;
   }

   static void release() {
      if (level != null && before != null) {
         for (int x = -halfWidth; x <= halfWidth; x++) {
            for (int y = -1; y <= 7; y++) {
               for (int z = -16; z <= length; z++) {
                  BlockState original = before[index(x, y, z)];
                  BlockPos pos = origin.offset(x, y, z);
                  if (original != null && level.getBlockState(pos) != original) {
                     level.setBlockAndUpdate(pos, original);
                  }
               }
            }
         }

         for (ChunkPos chunk : forced) {
            level.setChunkForced(chunk.x, chunk.z, false);
         }
      }

      forced.clear();
      needed.clear();
      level = null;
      origin = null;
      length = -1;
      before = null;
      halfWidth = 16;
   }
}
