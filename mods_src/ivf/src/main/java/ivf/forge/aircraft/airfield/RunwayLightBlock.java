package ivf.forge.aircraft.airfield;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RunwayLightBlock extends AirfieldBlocks {
   private static final VoxelShape LAMP = box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

   RunwayLightBlock(Properties properties) {
      super(properties);
   }

   @Override
   VoxelShape shape(BlockState state) {
      return LAMP;
   }

   @Override
   AirfieldSites.Site site(BlockPos pos, BlockState state) {
      return new AirfieldSites.Site(pos, AirfieldSites.Kind.EDGE_LIGHT, 0.0F, 0);
   }

   public static final class Threshold extends RunwayLightBlock {
      public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

      Threshold(Properties properties) {
         super(properties);
         this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
      }

      protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
         builder.add(new Property[]{FACING});
      }

      @Override
      AirfieldSites.Site site(BlockPos pos, BlockState state) {
         return new AirfieldSites.Site(pos, AirfieldSites.Kind.THRESHOLD_LIGHT, course((Direction)state.getValue(FACING)), 0);
      }

      public BlockState getStateForPlacement(BlockPlaceContext c) {
         return (BlockState)this.defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
      }
   }
}
