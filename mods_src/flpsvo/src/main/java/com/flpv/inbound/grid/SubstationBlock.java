package com.flpv.inbound.grid;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.net.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SubstationBlock extends HorizontalDirectionalBlock {
   public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
   private static final VoxelShape SHAPE_NS = Shapes.or(
      Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0),
      new VoxelShape[]{Block.box(0.5, 2.0, 2.0, 15.5, 12.0, 14.0), Block.box(3.5, 12.0, 7.0, 12.5, 16.0, 9.0)}
   );
   private static final VoxelShape SHAPE_EW = Shapes.or(
      Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0),
      new VoxelShape[]{Block.box(2.0, 2.0, 0.5, 14.0, 12.0, 15.5), Block.box(7.0, 12.0, 3.5, 9.0, 16.0, 12.5)}
   );

   public SubstationBlock(Properties var1) {
      super(var1);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(POWERED, true));
   }

   public void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING, POWERED});
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      return (BlockState)this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite());
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return ((Direction)var1.getValue(FACING)).getAxis() == Axis.X ? SHAPE_EW : SHAPE_NS;
   }

   public void onPlace(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      super.onPlace(var1, var2, var3, var4, var5);
      if (var2 instanceof ServerLevel var6 && !var4.is(this)) {
         PowerGrid var7 = PowerGrid.get(var6);
         if (var7.nodeAt(var3) == null) {
            var7.addNode(var3, ((Integer)InboundConfig.SERVER.gridNodeRadius.get()).intValue(), true);
         }
      }
   }

   public void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      if (var2 instanceof ServerLevel var6 && !var4.is(this)) {
         PowerGrid var7 = PowerGrid.get(var6);
         Node var8 = var7.nodeAt(var3);
         if (var8 != null && var8.block()) {
            var7.removeNode(var8.id());
         }
      }

      super.onRemove(var1, var2, var3, var4, var5);
   }

   public static boolean out(BlockState var0) {
      return var0.getBlock() instanceof SubstationBlock && !(Boolean)var0.getValue(POWERED);
   }

   public void animateTick(BlockState var1, Level var2, BlockPos var3, RandomSource var4) {
      double var5 = var3.getX() + 0.5;
      double var7 = var3.getY() + 0.9;
      double var9 = var3.getZ() + 0.5;
      boolean var11 = !(Boolean)var1.getValue(POWERED) && var4.nextInt(4) == 0;
      ClientHooks.get().substation(var3, (Boolean)var1.getValue(POWERED), var11, 0.9F + var4.nextFloat() * 0.2F);
      if (var11) {
         for (int var12 = 0; var12 < 6; var12++) {
            var2.addParticle(
               ParticleTypes.ELECTRIC_SPARK,
               var5 + var4.nextGaussian() * 0.25,
               var7 + 0.15,
               var9 + var4.nextGaussian() * 0.25,
               var4.nextGaussian() * 0.2,
               0.1 + var4.nextDouble() * 0.2,
               var4.nextGaussian() * 0.2
            );
         }
      }
   }
}
