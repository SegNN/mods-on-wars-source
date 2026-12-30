package com.flpv.decor;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class SwagBlock extends DecorBlock {
   public static final EnumProperty<SwagBlock.Part> PART = EnumProperty.create("part", SwagBlock.Part.class);
   public static final IntegerProperty HANG = IntegerProperty.create("hang", 0, 2);

   public SwagBlock(Properties var1, double... var2) {
      super(var1, true, 1, var2);
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      super.createBlockStateDefinition(var1);
      var1.add(new Property[]{PART, HANG});
   }

   private BlockState joined(BlockState var1, BlockGetter var2, BlockPos var3) {
      Direction var4 = ((Direction)var1.getValue(FACING)).getClockWise();
      boolean var5 = this.goesOn(var1, var2.getBlockState(var3.relative(var4)));
      boolean var6 = this.goesOn(var1, var2.getBlockState(var3.relative(var4.getOpposite())));
      return (BlockState)var1.setValue(PART, var5 ? (var6 ? SwagBlock.Part.MID : SwagBlock.Part.MINUS) : (var6 ? SwagBlock.Part.PLUS : SwagBlock.Part.ONE));
   }

   private boolean goesOn(BlockState var1, BlockState var2) {
      return var2.is(this) && var2.getValue(FACING) == var1.getValue(FACING);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      BlockState var2 = super.getStateForPlacement(var1);
      BlockPos var3 = var1.getClickedPos();
      return var2 == null ? null : this.joined((BlockState)var2.setValue(HANG, Mth.positiveModulo(var3.getX() + var3.getZ(), 3)), var1.getLevel(), var3);
   }

   public BlockState updateShape(BlockState var1, Direction var2, BlockState var3, LevelAccessor var4, BlockPos var5, BlockPos var6) {
      return var2.getAxis().isHorizontal() ? this.joined(var1, var4, var5) : var1;
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      if (var5 == InteractionHand.MAIN_HAND && var4.getItemInHand(var5).isEmpty() && var4.getAbilities().mayBuild && var1.getValue(PART) == SwagBlock.Part.MID) {
         if (!var2.isClientSide) {
            var2.setBlock(var3, (BlockState)var1.cycle(HANG), 3);
            var2.playSound(null, var3, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.5F, 1.5F);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   @Override
   public BlockState mirror(BlockState var1, Mirror var2) {
      BlockState var3 = super.mirror(var1, var2);
      BlockState var10000;
      if (var2 == Mirror.NONE) {
         var10000 = var3;
      } else {
         var10000 = (BlockState)var3.setValue(PART, switch ((SwagBlock.Part)var1.getValue(PART)) {
            case MINUS -> SwagBlock.Part.PLUS;
            case PLUS -> SwagBlock.Part.MINUS;
            default -> (SwagBlock.Part)var1.getValue(PART);
         });
      }

      return var10000;
   }

   public void appendHoverText(ItemStack var1, BlockGetter var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("flpv.decor.swag.tip1").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("flpv.decor.swag.tip2").withStyle(ChatFormatting.GRAY));
   }

   public static enum Part implements StringRepresentable {
      ONE,
      MINUS,
      PLUS,
      MID;

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
