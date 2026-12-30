package com.flpv.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class LongMachineBlock extends HorizontalDirectionalBlock implements EntityBlock {
   public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
   public static final IntegerProperty WORK = IntegerProperty.create("work", 0, 2);
   public static final BooleanProperty BLUE = BooleanProperty.create("blue");
   public static final int MIDDLE = 1;
   public static final int IDLE = 0;
   public static final int RUN = 1;
   public static final int STOP = 2;
   public static final int STOP_TICKS = 40;

   protected LongMachineBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(PART, 1))
               .setValue(WORK, 0))
            .setValue(BLUE, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING, PART, WORK, BLUE});
   }

   protected static VoxelShape turned(Direction var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      return switch (var0) {
         case SOUTH -> Block.box(16.0 - var7, var3, 16.0 - var11, 16.0 - var1, var9, 16.0 - var5);
         case EAST -> Block.box(16.0 - var11, var3, var1, 16.0 - var5, var9, var7);
         case WEST -> Block.box(var5, var3, 16.0 - var7, var11, var9, 16.0 - var1);
         default -> Block.box(var1, var3, var5, var7, var9, var11);
      };
   }

   public static BlockPos partPos(BlockPos var0, Direction var1, int var2) {
      return var0.relative(var1.getClockWise(), var2 - 1);
   }

   public static BlockPos middle(BlockState var0, BlockPos var1) {
      return var1.relative(((Direction)var0.getValue(FACING)).getClockWise(), 1 - (Integer)var0.getValue(PART));
   }

   public static void work(ServerLevel var0, BlockPos var1, int var2) {
      BlockState var3 = var0.getBlockState(var1);
      if (var3.getBlock() instanceof LongMachineBlock) {
         for (int var4 = 0; var4 < 3; var4++) {
            BlockPos var5 = partPos(var1, (Direction)var3.getValue(FACING), var4);
            BlockState var6 = loaded(var0, var5);
            if (var6 != null && var6.is(var3.getBlock())) {
               var0.setBlock(var5, (BlockState)var6.setValue(WORK, var2), 18);
            }
         }

         if (var2 == 2) {
            var0.scheduleTick(var1, var3.getBlock(), 40);
         }
      }
   }

   public void tick(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4) {
      if ((Integer)var1.getValue(PART) == 1 && (Integer)var1.getValue(WORK) == 2) {
         work(var2, var3, 0);
      }
   }

   public BlockState updateShape(BlockState var1, Direction var2, BlockState var3, LevelAccessor var4, BlockPos var5, BlockPos var6) {
      Direction var7 = ((Direction)var1.getValue(FACING)).getClockWise();
      int var8 = (Integer)var1.getValue(PART) + (var2 == var7 ? 1 : (var2 == var7.getOpposite() ? -1 : 9));
      if (var8 >= 0 && var8 <= 2) {
         return var3.is(this) && var3.getValue(PART) == var8 && var3.getValue(FACING) == var1.getValue(FACING) ? var1 : Blocks.AIR.defaultBlockState();
      } else {
         return var1;
      }
   }

   public boolean isPathfindable(BlockState var1, BlockGetter var2, BlockPos var3, PathComputationType var4) {
      return false;
   }

   public abstract VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4);

   private static BlockState loaded(ServerLevel var0, BlockPos var1) {
      LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.getX() >> 4, var1.getZ() >> 4);
      return var2 == null ? null : var2.getBlockState(var1);
   }

   public BlockState at(ServerLevel var1, BlockPos var2) {
      BlockState var3 = var1 == null ? null : loaded(var1, var2);
      return var3 != null && var3.is(this) && var3.getValue(PART) == 1 ? var3 : null;
   }

   public boolean fits(ServerLevel var1, BlockPos var2, Direction var3, boolean var4) {
      BlockState var5 = var4 ? this.at(var1, var2) : null;
      int var6 = 0;

      while (var6 < 3) {
         BlockPos var7 = partPos(var2, var3, var6);
         BlockState var8 = loaded(var1, var7);
         BlockState var9 = loaded(var1, var7.above());
         if (var8 != null && var9 != null && !var1.isOutsideBuildHeight(var7.above())) {
            boolean var10 = var5 != null && var8.is(this) && middle(var8, var7).equals(var2);
            if (var10 || var8.canBeReplaced() && var8.getFluidState().isEmpty()) {
               if (!var9.getCollisionShape(var1, var7.above()).isEmpty()) {
                  return false;
               }

               var6++;
               continue;
            }

            return false;
         }

         return false;
      }

      return true;
   }

   private static int worth(ServerLevel var0, BlockPos var1, Direction var2) {
      int var3 = 0;

      for (int var4 = 0; var4 < 3; var4++) {
         BlockPos var5 = partPos(var1, var2, var4);
         BlockPos var6 = var5.relative(var2);
         BlockPos var7 = var5.relative(var2.getOpposite());
         if (var0.getBlockState(var5.below()).isFaceSturdy(var0, var5.below(), Direction.UP)) {
            var3 += 6;
         }

         if (var0.getBlockState(var6).getCollisionShape(var0, var6).isEmpty() && var0.getBlockState(var6.above()).getCollisionShape(var0, var6.above()).isEmpty()) {
            var3 += var4 == 1 ? 9 : 4;
         }

         if (!var0.getBlockState(var7).getCollisionShape(var0, var7).isEmpty()) {
            var3++;
         }
      }

      return var3;
   }

   public Direction side(ServerLevel var1, BlockPos var2, Direction var3) {
      if (var3 != null && this.fits(var1, var2, var3, false)) {
         return var3;
      } else {
         Direction var4 = null;
         int var5 = -1;

         for (Direction var7 : Plane.HORIZONTAL) {
            if (this.fits(var1, var2, var7, false)) {
               int var8 = worth(var1, var2, var7);
               if (var8 > var5) {
                  var5 = var8;
                  var4 = var7;
               }
            }
         }

         return var4;
      }
   }

   public void put(ServerLevel var1, BlockPos var2, Direction var3, boolean var4) {
      BlockState var5 = (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, var3)).setValue(BLUE, var4);

      for (int var6 = 0; var6 < 3; var6++) {
         var1.setBlock(partPos(var2, var3, var6), (BlockState)var5.setValue(PART, var6), 18);
      }
   }

   public boolean clear(ServerLevel var1, BlockPos var2) {
      BlockState var3 = var1 == null ? null : var1.getBlockState(var2);
      if (var3 != null && var3.is(this) && (Integer)var3.getValue(PART) == 1) {
         for (int var4 = 0; var4 < 3; var4++) {
            BlockPos var5 = partPos(var2, (Direction)var3.getValue(FACING), var4);
            BlockState var6 = var1.getBlockState(var5);
            if (var6.is(this) && middle(var6, var5).equals(var2)) {
               var1.setBlock(var5, Blocks.AIR.defaultBlockState(), 19);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public Direction turn(ServerLevel var1, BlockPos var2) {
      BlockState var3 = this.at(var1, var2);
      if (var3 == null) {
         return null;
      } else {
         Direction var4 = (Direction)var3.getValue(FACING);

         for (int var5 = 0; var5 < 3; var5++) {
            var4 = var4.getClockWise();
            if (this.fits(var1, var2, var4, true)) {
               this.clear(var1, var2);
               this.put(var1, var2, var4, (Boolean)var3.getValue(BLUE));
               return var4;
            }
         }

         return null;
      }
   }

   public static String name(Direction var0) {
      return switch (var0) {
         case SOUTH -> "юг";
         case EAST -> "восток";
         default -> "запад";
         case NORTH -> "север";
      };
   }
}
