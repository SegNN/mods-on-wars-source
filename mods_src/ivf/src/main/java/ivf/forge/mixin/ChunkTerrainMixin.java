package ivf.forge.mixin;

import ivf.forge.TerrainRevision;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LevelChunk.class})
public abstract class ChunkTerrainMixin implements TerrainRevision {
   @Unique
   private long ivf$revision;
   @Unique
   private long[] ivf$sections;

   @Override
   public long ivf$terrainRevision() {
      return this.ivf$revision;
   }

   @Override
   public long ivf$sectionRevision(int blockY) {
      long[] sections = this.ivf$sections;
      if (sections == null) {
         return 0L;
      } else {
         int index = ((LevelHeightAccessor)(Object)this).getSectionIndex(blockY);
         return index >= 0 && index < sections.length ? sections[index] : 0L;
      }
   }

   @Inject(
      method = {"setBlockState"},
      at = {@At("RETURN")}
   )
   private void ivf$invalidateTerrain(BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> result) {
      if (result.getReturnValue() != null) {
         this.ivf$revision++;
         LevelHeightAccessor access = (LevelHeightAccessor)(Object)this;
         long[] sections = this.ivf$sections;
         if (sections == null) {
            this.ivf$sections = sections = new long[access.getSectionsCount()];
         }

         int index = access.getSectionIndex(pos.getY());
         if (index >= 0 && index < sections.length) {
            sections[index]++;
         }
      }
   }

   @Inject(
      method = {"replaceWithPacketData"},
      at = {@At("RETURN")},
      require = 0
   )
   private void ivf$replaceTerrain(CallbackInfo callback) {
      this.ivf$revision++;
      if (this.ivf$sections == null) {
         this.ivf$sections = new long[((LevelHeightAccessor)(Object)this).getSectionsCount()];
      }

      for (int i = 0; i < this.ivf$sections.length; i++) {
         this.ivf$sections[i]++;
      }
   }
}
