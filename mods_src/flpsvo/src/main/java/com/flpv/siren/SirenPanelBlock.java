package com.flpv.siren;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class SirenPanelBlock extends Block {
   public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
   public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
   public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
   public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

   public SirenPanelBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(ACTIVE, false))
               .setValue(POWERED, false))
            .setValue(COLOR, DyeColor.RED)
      );
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING, ACTIVE, POWERED, COLOR});
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite()))
         .setValue(POWERED, var1.getLevel().hasNeighborSignal(var1.getClickedPos()));
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      if (var2.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         ServerLevel var7 = (ServerLevel)var2;
         ItemStack var8 = var4.getItemInHand(var5);
         if (var8.getItem() instanceof DyeItem var12) {
            DyeColor var13 = var12.getDyeColor();
            boolean var11 = SirenGroups.get(var7).isActive(var13.getId());
            var2.setBlock(var3, (BlockState)((BlockState)var1.setValue(COLOR, var13)).setValue(ACTIVE, var11), 3);
            var2.playSound(null, var3, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            var4.displayClientMessage(
               Component.translatable(
                  "flpv.siren.msg.panel_set", new Object[]{SirenGroups.name(var13.getId()), SirenGroups.countLoaded(var7, var13.getId())}
               ),
               true
            );
            return InteractionResult.CONSUME;
         } else {
            int var9 = ((DyeColor)var1.getValue(COLOR)).getId();
            trigger(var7, var3, var1, !SirenGroups.get(var7).isActive(var9), var4);
            return InteractionResult.CONSUME;
         }
      }
   }

   public void neighborChanged(BlockState var1, Level var2, BlockPos var3, Block var4, BlockPos var5, boolean var6) {
      if (!var2.isClientSide) {
         boolean var7 = var2.hasNeighborSignal(var3);
         if (var7 != (Boolean)var1.getValue(POWERED)) {
            BlockState var8 = (BlockState)var1.setValue(POWERED, var7);
            var2.setBlock(var3, var8, 2);
            trigger((ServerLevel)var2, var3, var8, var7, null);
         }
      }
   }

   private static void trigger(ServerLevel var0, BlockPos var1, BlockState var2, boolean var3, @Nullable Player var4) {
      int var5 = ((DyeColor)var2.getValue(COLOR)).getId();
      int var6 = SirenGroups.switchGroup(var0, var5, var3);
      var0.setBlock(var1, (BlockState)var2.setValue(ACTIVE, var3), 3);
      var0.playSound(null, var1, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4F, var3 ? 0.7F : 0.55F);
      if (var4 != null) {
         var4.displayClientMessage(Component.translatable(var3 ? "flpv.siren.msg.panel_on" : "flpv.siren.msg.panel_off", new Object[]{SirenGroups.name(var5), var6}), true);
      }
   }

   public BlockState rotate(BlockState var1, Rotation var2) {
      return (BlockState)var1.setValue(FACING, var2.rotate((Direction)var1.getValue(FACING)));
   }

   public BlockState mirror(BlockState var1, Mirror var2) {
      return var1.rotate(var2.getRotation((Direction)var1.getValue(FACING)));
   }
}
