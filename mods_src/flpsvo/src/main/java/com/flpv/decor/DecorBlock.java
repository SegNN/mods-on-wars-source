package com.flpv.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DecorBlock extends HorizontalDirectionalBlock {
   private final boolean wall;
   private final int tall;
   private final VoxelShape[] shapes = new VoxelShape[4];
   private final double[] box;

   public DecorBlock(Properties var1, boolean var2, int var3, double... var4) {
      super(var1);
      this.wall = var2;
      this.tall = var3;
      this.box = var4;
      double var5 = var4[0];
      double var7 = var4[1];
      double var9 = var4[2];
      double var11 = var4[3];
      double var13 = var4[4];
      double var15 = var4[5];
      this.shapes[Direction.NORTH.get2DDataValue()] = Block.box(var5, var7, var9, var11, var13, var15);
      this.shapes[Direction.SOUTH.get2DDataValue()] = Block.box(16.0 - var11, var7, 16.0 - var15, 16.0 - var5, var13, 16.0 - var9);
      this.shapes[Direction.EAST.get2DDataValue()] = Block.box(16.0 - var15, var7, var5, 16.0 - var9, var13, var11);
      this.shapes[Direction.WEST.get2DDataValue()] = Block.box(var9, var7, 16.0 - var11, var15, var13, 16.0 - var5);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   public boolean wall() {
      return this.wall;
   }

   public int tall() {
      return this.tall;
   }

   public double box(int var1) {
      return this.box[var1];
   }

   public double pivot(int var1) {
      return var1 == 0 ? 8.0 : (var1 == 1 ? (this.wall ? Math.round((this.box[1] + this.box[4]) / 2.0) : 0.0) : (this.wall ? 16.0 : 8.0));
   }

   public boolean solid() {
      return this.hasCollision;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      Level var2 = var1.getLevel();

      for (int var3 = 1; var3 < this.tall; var3++) {
         BlockPos var4 = var1.getClickedPos().above(var3);
         if (!var2.isOutsideBuildHeight(var4) && !var2.getBlockState(var4).canBeReplaced()) {
            if (var1.getPlayer() != null && !var2.isClientSide) {
               var1.getPlayer().displayClientMessage(Component.translatable("flpv.decor.tall", new Object[]{this.tall}), true);
            }

            return null;
         }
      }

      Direction var5 = var1.getClickedFace();
      BlockState var6 = var2.getBlockState(var1.getClickedPos().relative(var5.getOpposite()));
      return this.wall && var6.is(this)
         ? (BlockState)this.defaultBlockState().setValue(FACING, (Direction)var6.getValue(FACING))
         : (BlockState)this.defaultBlockState().setValue(FACING, this.wall && var5.getAxis().isHorizontal() ? var5 : var1.getHorizontalDirection().getOpposite());
   }

   public BlockState rotate(BlockState var1, Rotation var2) {
      return (BlockState)var1.setValue(FACING, var2.rotate((Direction)var1.getValue(FACING)));
   }

   public BlockState mirror(BlockState var1, Mirror var2) {
      return (BlockState)var1.setValue(FACING, var2.mirror((Direction)var1.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return this.shapes[((Direction)var1.getValue(FACING)).get2DDataValue()];
   }

   public boolean isPathfindable(BlockState var1, BlockGetter var2, BlockPos var3, PathComputationType var4) {
      return false;
   }
}
