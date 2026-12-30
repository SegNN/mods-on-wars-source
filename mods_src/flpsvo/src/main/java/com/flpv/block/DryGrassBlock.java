package com.flpv.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DryGrassBlock extends BushBlock implements BonemealableBlock {
   private static final VoxelShape SHORT = Block.box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0);
   private static final VoxelShape TALL = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
   private final boolean tall;

   public DryGrassBlock(boolean var1, Properties var2) {
      super(var2);
      this.tall = var1;
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return (this.tall ? TALL : SHORT).move(var1.getOffset(var2, var3).x, 0.0, var1.getOffset(var2, var3).z);
   }

   protected boolean mayPlaceOn(BlockState var1, BlockGetter var2, BlockPos var3) {
      return var1.is(BlockTags.SAND)
         || var1.is(BlockTags.TERRACOTTA)
         || var1.is(BlockTags.DIRT)
         || super.mayPlaceOn(var1, var2, var3);
   }

   public boolean isValidBonemealTarget(LevelReader var1, BlockPos var2, BlockState var3, boolean var4) {
      return !this.tall;
   }

   public boolean isBonemealSuccess(Level var1, RandomSource var2, BlockPos var3, BlockState var4) {
      return true;
   }

   public void performBonemeal(ServerLevel var1, RandomSource var2, BlockPos var3, BlockState var4) {
      var1.setBlock(var3, ((Block)FLPVBlocks.TALL_DRY_GRASS.get()).defaultBlockState(), 3);
   }
}
