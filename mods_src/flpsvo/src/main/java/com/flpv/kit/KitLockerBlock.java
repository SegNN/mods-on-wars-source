package com.flpv.kit;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class KitLockerBlock extends HorizontalDirectionalBlock implements EntityBlock {
   public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   private static final VoxelShape[] SHAPES = new VoxelShape[4];
   public final KitFaction faction;

   private static VoxelShape turned(Direction var0, double var1, double var3, double var5, double var7) {
      return switch (var0) {
         case SOUTH -> Block.box(16.0 - var5, 0.0, 16.0 - var7, 16.0 - var1, 16.0, 16.0 - var3);
         case EAST -> Block.box(16.0 - var7, 0.0, var1, 16.0 - var3, 16.0, var5);
         case WEST -> Block.box(var3, 0.0, 16.0 - var5, var7, 16.0, 16.0 - var1);
         default -> Block.box(var1, 0.0, var3, var5, 16.0, var7);
      };
   }

   public KitLockerBlock(Properties var1) {
      this(var1, KitFaction.ANY);
   }

   public KitLockerBlock(Properties var1, KitFaction var2) {
      super(var1);
      this.faction = var2;
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH))
               .setValue(HALF, DoubleBlockHalf.LOWER))
            .setValue(OPEN, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING, HALF, OPEN});
   }

   public static BlockPos base(BlockState var0, BlockPos var1) {
      return var0.getValue(HALF) == DoubleBlockHalf.UPPER ? var1.below() : var1;
   }

   public static void place(Level var0, BlockPos var1, Direction var2) {
      BlockState var3 = (BlockState)((Block)FLPVKit.LOCKER.get()).defaultBlockState().setValue(FACING, var2);
      var0.setBlock(var1, var3, 3);
      var0.setBlock(var1.above(), (BlockState)var3.setValue(HALF, DoubleBlockHalf.UPPER), 3);
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      BlockPos var2 = var1.getClickedPos();
      Level var3 = var1.getLevel();
      return var2.getY() < var3.getMaxBuildHeight() - 1 && var3.getBlockState(var2.above()).canBeReplaced(var1)
         ? (BlockState)this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite())
         : null;
   }

   public void setPlacedBy(Level var1, BlockPos var2, BlockState var3, @Nullable LivingEntity var4, ItemStack var5) {
      var1.setBlock(var2.above(), (BlockState)var3.setValue(HALF, DoubleBlockHalf.UPPER), 3);
   }

   public BlockState updateShape(BlockState var1, Direction var2, BlockState var3, LevelAccessor var4, BlockPos var5, BlockPos var6) {
      DoubleBlockHalf var7 = (DoubleBlockHalf)var1.getValue(HALF);
      if (var2.getAxis() == Axis.Y && var7 == DoubleBlockHalf.LOWER == (var2 == Direction.UP)) {
         return var3.is(this) && var3.getValue(HALF) != var7 ? var1 : Blocks.AIR.defaultBlockState();
      } else {
         return super.updateShape(var1, var2, var3, var4, var5, var6);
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

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      VoxelShape var5 = SHAPES[((Direction)var1.getValue(FACING)).get2DDataValue()];
      return var5 == null ? Shapes.block() : var5;
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      if (!var2.isClientSide && var4 instanceof ServerPlayer var7) {
         KitServer.open(var7, base(var1, var3), this.faction);
      }

      return InteractionResult.sidedSuccess(var2.isClientSide);
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return var2.getValue(HALF) == DoubleBlockHalf.LOWER ? new KitLockerBlockEntity(var1, var2) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
      return var1.isClientSide && var3 == FLPVKit.LOCKER_ENTITY.get() ? (var0, var1x, var2x, var3x) -> ((KitLockerBlockEntity)var3x).clientTick() : null;
   }

   static {
      for (Direction var1 : Plane.HORIZONTAL) {
         SHAPES[var1.get2DDataValue()] = turned(var1, 1.25, 7.25, 14.75, 15.75);
      }
   }
}
