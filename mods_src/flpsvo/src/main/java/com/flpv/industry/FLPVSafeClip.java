package com.flpv.industry;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;

public final class FLPVSafeClip {
   private FLPVSafeClip() {
   }

   public static BlockHitResult clip(final ServerLevel var0, ClipContext var1) {
      return (new BlockGetter() {
         public BlockEntity getBlockEntity(BlockPos var1) {
            return null;
         }

         public BlockState getBlockState(BlockPos var1) {
            LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.getX() >> 4, var1.getZ() >> 4);
            return var2 == null ? Blocks.AIR.defaultBlockState() : var2.getBlockState(var1);
         }

         public FluidState getFluidState(BlockPos var1) {
            return this.getBlockState(var1).getFluidState();
         }

         public int getHeight() {
            return var0.getHeight();
         }

         public int getMinBuildHeight() {
            return var0.getMinBuildHeight();
         }
      }).clip(var1);
   }
}
