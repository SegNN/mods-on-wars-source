package com.flpv.siren;

import com.flpv.block.entity.FLPVBlockEntities;
import com.flpv.data.FLPVTeam;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SirenBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
   public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
   public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
   private static final VoxelShape SHAPE = Shapes.or(
      Block.box(4.0, 0.0, 4.0, 12.0, 4.5, 12.0),
      new VoxelShape[]{Block.box(0.5, 4.5, 0.5, 15.5, 12.5, 15.5), Block.box(7.0, 12.5, 7.0, 9.0, 13.0, 9.0)}
   );

   public SirenBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(ACTIVE, false))
            .setValue(POWERED, false)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING, ACTIVE, POWERED});
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      boolean var2 = var1.getLevel().hasNeighborSignal(var1.getClickedPos());
      return (BlockState)((BlockState)((BlockState)this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite())).setValue(POWERED, var2))
         .setValue(ACTIVE, var2);
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      ItemStack var7 = var4.getItemInHand(var5);
      if (var7.getItem() instanceof DyeItem var12) {
         if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof SirenBlockEntity var15) {
            int var16 = var12.getDyeColor().getId();
            if (var15.getGroup() == var16) {
               var15.setGroup(-1);
               var4.displayClientMessage(Component.translatable("flpv.siren.msg.group_cleared"), true);
            } else {
               var15.setGroup(var16);
               var4.displayClientMessage(Component.translatable("flpv.siren.msg.group_set", new Object[]{SirenGroups.name(var16)}), true);
            }

            var2.playSound(null, var3, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      } else if (var4.isSecondaryUseActive()) {
         if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof SirenBlockEntity var11) {
            var4.displayClientMessage(
               var11.getGroup() < 0
                  ? Component.translatable("flpv.siren.msg.no_group")
                  : Component.translatable("flpv.siren.msg.group_info", new Object[]{SirenGroups.name(var11.getGroup())}),
               true
            );
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      } else {
         if (!var2.isClientSide) {
            BlockState var8 = (BlockState)var1.cycle(ACTIVE);
            boolean var13 = (Boolean)var8.getValue(ACTIVE);
            switched(var2, var3, var1, var8);
            var2.setBlock(var3, var8, 3);
            var2.playSound(null, var3, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, var13 ? 0.6F : 0.5F);
            var2.gameEvent(var4, var13 ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, var3);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      }
   }

   public void neighborChanged(BlockState var1, Level var2, BlockPos var3, Block var4, BlockPos var5, boolean var6) {
      if (!var2.isClientSide) {
         boolean var7 = var2.hasNeighborSignal(var3);
         if (var7 != (Boolean)var1.getValue(POWERED)) {
            BlockState var8 = (BlockState)((BlockState)var1.setValue(POWERED, var7)).setValue(ACTIVE, var7);
            switched(var2, var3, var1, var8);
            var2.setBlock(var3, var8, 2);
            var2.gameEvent(null, var7 ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, var3);
         }
      }
   }

   private static void switched(Level var0, BlockPos var1, BlockState var2, BlockState var3) {
      boolean var4 = (Boolean)var3.getValue(ACTIVE);
      if (var4 != (Boolean)var2.getValue(ACTIVE) && var0.getBlockEntity(var1) instanceof SirenBlockEntity var5) {
         var5.onSwitched(var4, var0.getGameTime());
      }
   }

   public void setPlacedBy(Level var1, BlockPos var2, BlockState var3, @Nullable LivingEntity var4, ItemStack var5) {
      super.setPlacedBy(var1, var2, var3, var4, var5);
      if (!var1.isClientSide && var4 instanceof ServerPlayer var6) {
         if (var1.getBlockEntity(var2) instanceof SirenBlockEntity var7) {
            FLPVTeam var9 = SirenAlarm.sideOf(var6.getUUID());
            var7.setSide(var9);
            var7.setPmc(SirenAlarm.pmcOf(var6.getUUID()));
            var6.displayClientMessage(
               Component.translatable(
                  "flpv.siren.msg.placed",
                  new Object[]{
                     var9 == FLPVTeam.NONE ? Component.translatable("flpv.siren.side.any") : Component.literal(var9.label()), SirenAlarm.config().radius
                  }
               ),
               true
            );
         }
      }
   }

   public void onPlace(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      if (!var2.isClientSide && !var4.is(var1.getBlock())) {
         boolean var6 = var2.hasNeighborSignal(var3);
         if (var6 != (Boolean)var1.getValue(POWERED)) {
            var2.setBlock(var3, (BlockState)((BlockState)var1.setValue(POWERED, var6)).setValue(ACTIVE, var6), 2);
         }
      }
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return SHAPE;
   }

   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.MODEL;
   }

   public BlockState rotate(BlockState var1, Rotation var2) {
      return (BlockState)var1.setValue(FACING, var2.rotate((Direction)var1.getValue(FACING)));
   }

   public BlockState mirror(BlockState var1, Mirror var2) {
      return var1.rotate(var2.getRotation((Direction)var1.getValue(FACING)));
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new SirenBlockEntity(var1, var2);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
      return var1.isClientSide
         ? createTickerHelper(var3, (BlockEntityType)FLPVBlockEntities.SIREN.get(), SirenBlockEntity::clientTick)
         : createTickerHelper(var3, (BlockEntityType)FLPVBlockEntities.SIREN.get(), SirenBlockEntity::serverTick);
   }
}
