package com.flpv.inbound.client.map;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.level.ChunkEvent.Load;
import org.jetbrains.annotations.Nullable;

final class LoadedChunksTerrain implements TerrainSource {
   private static final int MAX_WATER_DEPTH = 16;
   private static final int MAX_COLORLESS = 8;
   private static final Set<Long> arrived = new HashSet<>();
   @Nullable
   private static ClientLevel arrivedIn;

   static void onChunkLoad(Load var0) {
      if (var0.getLevel() instanceof ClientLevel var2) {
         if (var2 != arrivedIn) {
            arrived.clear();
            arrivedIn = var2;
         }

         arrived.add(var0.getChunk().getPos().toLong());
      }
   }

   static void clearArrivals() {
      arrived.clear();
      arrivedIn = null;
   }

   @Override
   public boolean offThread() {
      return false;
   }

   @Override
   public long refreshNanos() {
      return 30000000000L;
   }

   @Override
   public void changes(ClientLevel var1, TerrainSource.ChunkSink var2) {
      if (!arrived.isEmpty()) {
         if (var1 == arrivedIn) {
            for (long var4 : arrived) {
               var2.changed(ChunkPos.getX(var4), ChunkPos.getZ(var4));
            }
         }

         arrived.clear();
      }
   }

   @Override
   public boolean arrivals() {
      return true;
   }

   @Override
   public TerrainSource.Reader open(final ClientLevel var1) {
      return new TerrainSource.Reader() {
         private final MutableBlockPos pos = new MutableBlockPos();

         @Nullable
         @Override
         public TerrainSource.Column column(int var1x, int var2) {
            if (!var1.hasChunk(var1x >> 4, var2 >> 4)) {
               return null;
            } else {
               int var3 = var1.getHeight(Types.MOTION_BLOCKING, var1x, var2);
               int var4 = Math.max(var1.getMinBuildHeight(), var3 - 8);

               for (int var5 = var3 - 1; var5 >= var4; var5--) {
                  BlockState var6 = var1.getBlockState(this.pos.set(var1x, var5, var2));
                  MapColor var7 = var6.getMapColor(var1, this.pos);
                  if (var7 != MapColor.NONE) {
                     return new TerrainSource.Column(
                        var5 + 1, var7, var6.getFluidState().is(FluidTags.WATER) ? this.waterDepth(var1, var1x, var5, var2) : 0
                     );
                  }
               }

               return null;
            }
         }

         private int waterDepth(ClientLevel var1x, int var2, int var3, int var4) {
            int var5 = 1;

            while (var5 < 16 && var1.getFluidState(this.pos.set(var2, var3 - var5, var4)).is(FluidTags.WATER)) {
               var5++;
            }

            return var5;
         }

         @Override
         public void close() {
         }
      };
   }
}
