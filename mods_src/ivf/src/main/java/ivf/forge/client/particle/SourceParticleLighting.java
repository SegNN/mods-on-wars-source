package ivf.forge.client.particle;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class SourceParticleLighting {
   private static final Long2IntOpenHashMap LIGHT = new Long2IntOpenHashMap(2048);
   private static final Direction[] NEIGHBORS = Direction.values();
   static boolean active;
   private static ClientLevel level;

   private SourceParticleLighting() {
   }

   static void begin() {
      LIGHT.clear();
      level = null;
      active = true;
   }

   static void invalidate() {
      LIGHT.clear();
   }

   static void end() {
      active = false;
      level = null;
   }

   static int get(ClientLevel current, long block) {
      if (level != current) {
         LIGHT.clear();
         level = current;
      }

      return LIGHT.get(block);
   }

   static void put(long block, int light) {
      LIGHT.put(block, light);
   }

   static int sample(ClientLevel current, long key) {
      int light = active ? get(current, key) : -1;
      if (light >= 0) {
         return light;
      } else {
         BlockPos block = BlockPos.of(key);
         boolean loaded = current.hasChunkAt(block);
         light = loaded ? LevelRenderer.getLightColor(current, block) : 0;
         if (loaded && current.getBlockState(block).isSolidRender(current, block)) {
            MutableBlockPos neighbor = new MutableBlockPos();

            for (Direction direction : NEIGHBORS) {
               neighbor.setWithOffset(block, direction);
               if (current.hasChunkAt(neighbor)) {
                  BlockState state = current.getBlockState(neighbor);
                  if (!state.isSolidRender(current, neighbor) || state.getLightEmission(current, neighbor) != 0) {
                     int adjacent = LevelRenderer.getLightColor(current, neighbor);
                     light = Math.max(light & 65535, adjacent & 65535) | Math.max(light >>> 16, adjacent >>> 16) << 16;
                  }
               }
            }
         }

         if (active) {
            put(key, light);
         }

         return light;
      }
   }

   static {
      LIGHT.defaultReturnValue(-1);
   }
}
