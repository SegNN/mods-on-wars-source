package com.flpv.inbound.client.fx;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

final class FuelCells {
   private final Long2IntOpenHashMap columns = new Long2IntOpenHashMap();
   private final Long2IntOpenHashMap chunks = new Long2IntOpenHashMap();

   void index(Collection<List<BlockPos>> var1) {
      this.columns.clear();
      this.chunks.clear();

      for (List<BlockPos> var3 : var1) {
         for (BlockPos var5 : var3) {
            long var6 = BlockPos.asLong(var5.getX(), 0, var5.getZ());
            if (this.columns.containsKey(var6)) {
               this.columns.put(var6, Math.max(this.columns.get(var6), var5.getY()));
            } else {
               this.columns.put(var6, var5.getY());
               this.chunks.addTo(ChunkPos.asLong(var5.getX() >> 4, var5.getZ() >> 4), 1);
            }
         }
      }
   }

   boolean inChunk(long var1) {
      return !this.chunks.isEmpty() && this.chunks.containsKey(var1);
   }

   boolean covers(int var1, int var2, int var3) {
      long var4 = BlockPos.asLong(var1, 0, var3);
      return this.columns.containsKey(var4) && var2 <= this.columns.get(var4);
   }

   void clear() {
      this.columns.clear();
      this.chunks.clear();
   }
}
