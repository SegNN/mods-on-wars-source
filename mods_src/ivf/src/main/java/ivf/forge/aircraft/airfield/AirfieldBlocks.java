package ivf.forge.aircraft.airfield;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

abstract class AirfieldBlocks extends Block {
   AirfieldBlocks(Properties properties) {
      super(properties);
   }

   abstract AirfieldSites.Site site(BlockPos var1, BlockState var2);

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
      super.onPlace(state, level, pos, old, moved);
      if (level instanceof ServerLevel server) {
         AirfieldSites.get(server).put(this.site(pos, state));
      }
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
      if (level instanceof ServerLevel server && !next.is(this)) {
         AirfieldSites.get(server).remove(pos);
      }

      super.onRemove(state, level, pos, next, moved);
   }

   static float course(Direction d) {
      return (float)Math.atan2(d.getStepX(), d.getStepZ());
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shape(state);
   }

   abstract VoxelShape shape(BlockState var1);
}
