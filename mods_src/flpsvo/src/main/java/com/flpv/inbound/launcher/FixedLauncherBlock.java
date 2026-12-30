package com.flpv.inbound.launcher;

import com.flpv.inbound.item.DesignatorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class FixedLauncherBlock extends BaseEntityBlock {
   public static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;
   private static final int DELAY = 4;
   private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);

   public FixedLauncherBlock(Properties var1) {
      super(var1);
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(TRIGGERED, false));
   }

   public void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{TRIGGERED});
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return SHAPE;
   }

   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.MODEL;
   }

   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new FixedLauncherBlockEntity(var1, var2);
   }

   public void setPlacedBy(Level var1, BlockPos var2, BlockState var3, @Nullable LivingEntity var4, ItemStack var5) {
      super.setPlacedBy(var1, var2, var3, var4, var5);
      if (!var1.isClientSide && var1.getBlockEntity(var2) instanceof FixedLauncherBlockEntity var7) {
         if (var4 instanceof Player var8) {
            var7.setOwner(var8.getUUID());
         }

         if (var4 != null) {
            var7.setYaw(var4.getYRot());
         }
      }
   }

   public void neighborChanged(BlockState var1, Level var2, BlockPos var3, Block var4, BlockPos var5, boolean var6) {
      boolean var7 = var2.hasNeighborSignal(var3) || var2.hasNeighborSignal(var3.above());
      boolean var8 = (Boolean)var1.getValue(TRIGGERED);
      if (var7 && !var8) {
         var2.scheduleTick(var3, this, 4);
         var2.setBlock(var3, (BlockState)var1.setValue(TRIGGERED, true), 2);
      } else if (!var7 && var8) {
         var2.setBlock(var3, (BlockState)var1.setValue(TRIGGERED, false), 2);
      }
   }

   public void tick(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4) {
      if (var2.getBlockEntity(var3) instanceof FixedLauncherBlockEntity var6) {
         var6.fire(var2);
      }
   }

   public void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      if (!var1.is(var4.getBlock()) && var2.getBlockEntity(var3) instanceof FixedLauncherBlockEntity var7) {
         var7.dropContents(var2, var3);
         var2.updateNeighbourForOutputSignal(var3, this);
      }

      super.onRemove(var1, var2, var3, var4, var5);
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      ItemStack var7 = var4.getItemInHand(var5);
      if (var7.getItem() instanceof DesignatorItem) {
         if (var4 instanceof ServerPlayer var13 && var2.getBlockEntity(var3) instanceof FixedLauncherBlockEntity var16) {
            var13.displayClientMessage(LauncherLinks.toggle(var13, var7, var16), true);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      } else if (!FixedLauncherBlockEntity.munition(var7)) {
         if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof FixedLauncherBlockEntity var14) {
            var4.displayClientMessage(var14.status(), true);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      } else {
         if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof FixedLauncherBlockEntity var9) {
            ItemStack var10 = var9.load(var7.copy());
            int var11 = var7.getCount() - var10.getCount();
            if (var11 > 0) {
               if (!var4.getAbilities().instabuild) {
                  var7.shrink(var11);
               }

               var2.playSound((Player)null, var3, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.2F);
            } else {
               var4.displayClientMessage(Component.translatable("inbound.fixed_launcher.full"), true);
            }
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      }
   }

   public boolean hasAnalogOutputSignal(BlockState var1) {
      return true;
   }

   public int getAnalogOutputSignal(BlockState var1, Level var2, BlockPos var3) {
      int var5;
      if (var2.getBlockEntity(var3) instanceof FixedLauncherBlockEntity var6) {
         var5 = var6.comparator();
      } else {
         var5 = 0;
      }

      return var5;
   }
}
