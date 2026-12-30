package ivf.forge;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ForgeVanillaClearance implements CollisionGetter {
   private final Level level;

   private ForgeVanillaClearance(Level level) {
      this.level = level;
   }

   public static boolean test(Level level, Entity entity, AABB bounds) {
      return new ForgeVanillaClearance(level).noCollision(entity, bounds);
   }

   public WorldBorder getWorldBorder() {
      return this.level.getWorldBorder();
   }

   public BlockGetter getChunkForCollisions(int x, int z) {
      return this.level.getChunkForCollisions(x, z);
   }

   public List<VoxelShape> getEntityCollisions(Entity entity, AABB bounds) {
      return this.level.getEntityCollisions(entity, bounds);
   }

   public Iterable<VoxelShape> getBlockCollisions(Entity entity, AABB bounds) {
      return this.level.getBlockCollisions(entity, bounds);
   }

   public BlockEntity getBlockEntity(BlockPos pos) {
      return this.level.getBlockEntity(pos);
   }

   public BlockState getBlockState(BlockPos pos) {
      return this.level.getBlockState(pos);
   }

   public FluidState getFluidState(BlockPos pos) {
      return this.level.getFluidState(pos);
   }

   public int getHeight() {
      return this.level.getHeight();
   }

   public int getMinBuildHeight() {
      return this.level.getMinBuildHeight();
   }
}
