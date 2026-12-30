package com.flpv.decor;

import com.flpv.housing.FLPVHousing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DecorFreeBlock extends Block implements EntityBlock {
   public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);
   static final VoxelShape NOTHING = Block.box(7.0, 0.0, 7.0, 9.0, 2.0, 9.0);

   public DecorFreeBlock(Properties var1) {
      super(var1);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(LIGHT, 0));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{LIGHT});
   }

   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new DecorFreeBlockEntity(var1, var2);
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return var2.getBlockEntity(var3) instanceof DecorFreeBlockEntity var5 ? var5.outline() : NOTHING;
   }

   public VoxelShape getCollisionShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return var2.getBlockEntity(var3) instanceof DecorFreeBlockEntity var5 ? var5.solid() : Shapes.empty();
   }

   public VoxelShape getOcclusionShape(BlockState var1, BlockGetter var2, BlockPos var3) {
      return Shapes.empty();
   }

   public boolean propagatesSkylightDown(BlockState var1, BlockGetter var2, BlockPos var3) {
      return true;
   }

   public float getShadeBrightness(BlockState var1, BlockGetter var2, BlockPos var3) {
      return 1.0F;
   }

   public boolean isPathfindable(BlockState var1, BlockGetter var2, BlockPos var3, PathComputationType var4) {
      return false;
   }

   public SoundType getSoundType(BlockState var1, LevelReader var2, BlockPos var3, Entity var4) {
      return var2.getBlockEntity(var3) instanceof DecorFreeBlockEntity var5 && !var5.pieces().isEmpty()
         ? var5.pieces().get(0).look().getSoundType()
         : super.getSoundType(var1, var2, var3, var4);
   }

   public boolean onDestroyedByPlayer(BlockState var1, Level var2, BlockPos var3, Player var4, boolean var5, FluidState var6) {
      if (var2.isClientSide) {
         return false;
      } else if (var2.getBlockEntity(var3) instanceof DecorFreeBlockEntity var7 && !var7.pieces().isEmpty()) {
         DecorPiece var9 = DecorHands.aimed(var4, var7);
         if (var9 != null) {
            var2.levelEvent(
               2001,
               var9.kind.wall() ? BlockPos.containing(var9.middle(var3)) : var3.offset(var9.x >> 4, var9.y >> 4, var9.z >> 4),
               Block.getId(var9.look())
            );
         }

         if (var9 != null && var7.pieces().size() == 1) {
            return super.onDestroyedByPlayer(var1, var2, var3, var4, var5, var6);
         } else {
            if (var9 != null) {
               var7.remove(var9.id);
               if (var5) {
                  popResource(var2, var3, new ItemStack(var9.kind));
               }
            }

            FLPVHousing.keepPlaced(var2, var3);
            return false;
         }
      } else {
         return super.onDestroyedByPlayer(var1, var2, var3, var4, var5, var6);
      }
   }

   protected void spawnDestroyParticles(Level var1, Player var2, BlockPos var3, BlockState var4) {
   }

   public List<ItemStack> getDrops(BlockState var1, net.minecraft.world.level.storage.loot.LootParams.Builder var2) {
      ArrayList var3 = new ArrayList();
      if (var2.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof DecorFreeBlockEntity var4) {
         for (DecorPiece var6 : var4.pieces()) {
            var3.add(new ItemStack(var6.kind));
         }
      }

      return var3;
   }

   public ItemStack getCloneItemStack(BlockState var1, HitResult var2, BlockGetter var3, BlockPos var4, Player var5) {
      if (var3.getBlockEntity(var4) instanceof DecorFreeBlockEntity var6 && !var6.pieces().isEmpty()) {
         DecorPiece var8 = DecorHands.looked(var5, var6);
         return new ItemStack((var8 != null ? var8 : var6.pieces().get(0)).kind);
      } else {
         return ItemStack.EMPTY;
      }
   }
}
