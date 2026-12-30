package com.flpv.block;

import com.flpv.block.entity.LatheBlockEntity;
import com.flpv.economy.FLPVFactoryPlant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class LatheBlock extends LongMachineBlock {
   private static final VoxelShape[] COLLISION = new VoxelShape[4];
   private static final VoxelShape[][] OUTLINE = new VoxelShape[3][4];

   public LatheBlock(Properties var1) {
      super(var1);
   }

   public void playerWillDestroy(Level var1, BlockPos var2, BlockState var3, Player var4) {
      if (var4 instanceof ServerPlayer var5) {
         FLPVFactoryPlant.latheBroken(var5, middle(var3, var2));
      }

      super.playerWillDestroy(var1, var2, var3, var4);
   }

   @Override
   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return OUTLINE[var1.getValue(PART)][((Direction)var1.getValue(FACING)).get2DDataValue()];
   }

   public VoxelShape getCollisionShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return COLLISION[((Direction)var1.getValue(FACING)).get2DDataValue()];
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return var2.getValue(PART) == 1 ? new LatheBlockEntity(var1, var2) : null;
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
      return var1.isClientSide && var2.getValue(WORK) != 0 ? (var0, var1x, var2x, var3x) -> {
         if (var3x instanceof LatheBlockEntity var4) {
            var4.clientTick();
         }
      } : null;
   }

   static {
      for (Direction var1 : Plane.HORIZONTAL) {
         int var2 = var1.get2DDataValue();
         COLLISION[var2] = turned(var1, 0.0, 0.0, 0.5, 16.0, 24.0, 15.5);
         OUTLINE[0][var2] = Shapes.or(
            turned(var1, 1.0, 0.0, 1.5, 16.0, 14.0, 15.0),
            new VoxelShape[]{turned(var1, 4.0, 14.0, 4.0, 14.0, 21.0, 13.0), turned(var1, 1.5, 14.0, 13.6, 16.0, 23.0, 15.5)}
         );
         OUTLINE[1][var2] = Shapes.or(
            turned(var1, 0.0, 0.0, 1.5, 16.0, 14.0, 15.0),
            new VoxelShape[]{turned(var1, 1.0, 14.0, 2.5, 9.0, 19.0, 12.0), turned(var1, 0.0, 14.0, 13.6, 16.0, 23.0, 15.5)}
         );
         OUTLINE[2][var2] = turned(var1, 0.0, 0.0, 1.5, 16.0, 22.0, 15.0);
      }
   }
}
