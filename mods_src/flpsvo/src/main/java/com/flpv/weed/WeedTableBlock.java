package com.flpv.weed;

import com.flpv.item.FLPVItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WeedTableBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.5, 16.0);

   public WeedTableBlock(Properties var1) {
      super(var1);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      if (var5 != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else if (!var4.isShiftKeyDown()) {
         if (var2.isClientSide) {
            return InteractionResult.SUCCESS;
         } else {
            if (var4 instanceof ServerPlayer var9) {
               WeedTable.open(var9, var3);
            }

            return InteractionResult.CONSUME;
         }
      } else if (!var4.getMainHandItem().isEmpty()) {
         return InteractionResult.PASS;
      } else if (var2.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (!(var4 instanceof ServerPlayer var7 && (!WeedGuard.allowed(var7) || !WeedGuard.mayTake(var7, var2, var3)))) {
         var2.removeBlock(var3, false);
         ItemStack var8 = new ItemStack((ItemLike)FLPVItems.WEED_TABLE.get());
         if (!var4.getInventory().add(var8)) {
            var4.drop(var8, false);
         }

         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.CONSUME;
      }
   }

   public List<ItemStack> getDrops(BlockState var1, Builder var2) {
      return List.of(new ItemStack((ItemLike)FLPVItems.WEED_TABLE.get()));
   }

   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new WeedGeoBlockEntity(var1, var2);
   }

   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return SHAPE;
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      return (BlockState)this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite());
   }

   protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING});
   }
}
