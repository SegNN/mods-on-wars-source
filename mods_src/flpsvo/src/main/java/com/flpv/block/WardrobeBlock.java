package com.flpv.block;

import com.flpv.kit.KitServer;
import com.flpv.look.FLPVLook;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WardrobeBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
   public static final double UPPER_PX = 20.8;
   private static final double DEPTH_FROM = 3.0;
   private static final Map<Direction, VoxelShape> LOWER = new EnumMap<>(Direction.class);
   private static final Map<Direction, VoxelShape> UPPER = new EnumMap<>(Direction.class);

   private static VoxelShape box(Direction var0, double var1) {
      return switch (var0) {
         case SOUTH -> Block.box(0.0, 0.0, 0.0, 16.0, var1, 13.0);
         case EAST -> Block.box(0.0, 0.0, 0.0, 13.0, var1, 16.0);
         case WEST -> Block.box(3.0, 0.0, 0.0, 16.0, var1, 16.0);
         default -> Block.box(0.0, 0.0, 3.0, 16.0, var1, 16.0);
      };
   }

   public WardrobeBlock(Properties var1) {
      super(var1);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(HALF, DoubleBlockHalf.LOWER));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING, HALF});
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return (var1.getValue(HALF) == DoubleBlockHalf.UPPER ? UPPER : LOWER).get(var1.getValue(FACING));
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      BlockPos var2 = var1.getClickedPos();
      Level var3 = var1.getLevel();
      return var2.getY() < var3.getMaxBuildHeight() - 2 && var3.getBlockState(var2.above()).canBeReplaced(var1)
         ? (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite())).setValue(HALF, DoubleBlockHalf.LOWER)
         : null;
   }

   public void setPlacedBy(Level var1, BlockPos var2, BlockState var3, LivingEntity var4, ItemStack var5) {
      var1.setBlock(var2.above(), (BlockState)var3.setValue(HALF, DoubleBlockHalf.UPPER), 3);
   }

   public BlockState updateShape(BlockState var1, Direction var2, BlockState var3, LevelAccessor var4, BlockPos var5, BlockPos var6) {
      DoubleBlockHalf var7 = (DoubleBlockHalf)var1.getValue(HALF);
      if (var2.getAxis() == Axis.Y && var7 == DoubleBlockHalf.LOWER == (var2 == Direction.UP)) {
         return var3.is(this) && var3.getValue(HALF) != var7
            ? (BlockState)var1.setValue(FACING, (Direction)var3.getValue(FACING))
            : Blocks.AIR.defaultBlockState();
      } else {
         return super.updateShape(var1, var2, var3, var4, var5, var6);
      }
   }

   public boolean canSurvive(BlockState var1, LevelReader var2, BlockPos var3) {
      if (var1.getValue(HALF) == DoubleBlockHalf.LOWER) {
         return true;
      } else {
         BlockState var4 = var2.getBlockState(var3.below());
         return var4.is(this) && var4.getValue(HALF) == DoubleBlockHalf.LOWER;
      }
   }

   public void playerWillDestroy(Level var1, BlockPos var2, BlockState var3, Player var4) {
      if (!var1.isClientSide && var4.isCreative() && var3.getValue(HALF) == DoubleBlockHalf.UPPER) {
         BlockPos var5 = var2.below();
         BlockState var6 = var1.getBlockState(var5);
         if (var6.is(this) && var6.getValue(HALF) == DoubleBlockHalf.LOWER) {
            var1.setBlock(var5, Blocks.AIR.defaultBlockState(), 35);
            var1.levelEvent(var4, 2001, var5, Block.getId(var6));
         }
      }

      super.playerWillDestroy(var1, var2, var3, var4);
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      if (var2.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         if (var5 == InteractionHand.MAIN_HAND && var4 instanceof ServerPlayer var7) {
            BlockPos var8 = var1.getValue(HALF) == DoubleBlockHalf.UPPER ? var3.below() : var3;
            if (FLPVLook.open(var7, var8)) {
               KitServer.prepare(var7, var8, false);
            }
         }

         return InteractionResult.CONSUME;
      }
   }

   public BlockState rotate(BlockState var1, Rotation var2) {
      return (BlockState)var1.setValue(FACING, var2.rotate((Direction)var1.getValue(FACING)));
   }

   public BlockState mirror(BlockState var1, Mirror var2) {
      return var1.rotate(var2.getRotation((Direction)var1.getValue(FACING)));
   }

   static {
      for (Direction var1 : Plane.HORIZONTAL) {
         LOWER.put(var1, box(var1, 16.0));
         UPPER.put(var1, box(var1, 20.8));
      }
   }
}
