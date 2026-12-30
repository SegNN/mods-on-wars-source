package com.flpv.decor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GarlandBlock extends DirectionalBlock implements EntityBlock {
   public static final int LIGHTS = 0;
   public static final int STARS = 1;
   public static final int TINSEL = 2;
   private static final double TIE = 0.39375;
   public final int kind;

   public GarlandBlock(Properties var1, int var2) {
      super(var1);
      this.kind = var2;
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.DOWN));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(new Property[]{FACING});
   }

   public static Vec3 tie(BlockState var0) {
      Direction var1 = (Direction)var0.getValue(FACING);
      return new Vec3(0.5 - var1.getStepX() * 0.39375, 0.5 - var1.getStepY() * 0.39375, 0.5 - var1.getStepZ() * 0.39375);
   }

   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      return (BlockState)this.defaultBlockState().setValue(FACING, var1.getClickedFace());
   }

   public BlockState rotate(BlockState var1, Rotation var2) {
      return (BlockState)var1.setValue(FACING, var2.rotate((Direction)var1.getValue(FACING)));
   }

   public BlockState mirror(BlockState var1, Mirror var2) {
      return (BlockState)var1.setValue(FACING, var2.mirror((Direction)var1.getValue(FACING)));
   }

   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return switch ((Direction)var1.getValue(FACING)) {
         case NORTH -> Block.box(5.0, 5.0, 12.0, 11.0, 11.0, 16.0);
         case SOUTH -> Block.box(5.0, 5.0, 0.0, 11.0, 11.0, 4.0);
         case WEST -> Block.box(12.0, 5.0, 5.0, 16.0, 11.0, 11.0);
         case EAST -> Block.box(0.0, 5.0, 5.0, 4.0, 11.0, 11.0);
         case DOWN -> Block.box(5.0, 12.0, 5.0, 11.0, 16.0, 11.0);
         case UP -> Block.box(5.0, 0.0, 5.0, 11.0, 4.0, 11.0);
         default -> throw new IncompatibleClassChangeError();
      };
   }

   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new GarlandBlockEntity(var1, var2);
   }

   public InteractionResult use(BlockState var1, Level var2, BlockPos var3, Player var4, InteractionHand var5, BlockHitResult var6) {
      ItemStack var7 = var4.getItemInHand(var5);
      boolean var8 = var7.is(this.asItem());
      if (var5 == InteractionHand.MAIN_HAND && var4.getAbilities().mayBuild && (var8 || var7.isEmpty())) {
         if (var8 && var4.isSecondaryUseActive()) {
            return InteractionResult.PASS;
         } else {
            if (var4 instanceof ServerPlayer var9) {
               if (var8) {
                  FLPVGarlands.touch(var9, var3);
               } else if (var2.getBlockEntity(var3) instanceof GarlandBlockEntity var10) {
                  var10.nextSag();
               }
            }

            return InteractionResult.sidedSuccess(var2.isClientSide);
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public void appendHoverText(ItemStack var1, BlockGetter var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("flpv.decor.garland.tip1", new Object[]{24}).withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable("flpv.decor.garland.tip2").withStyle(ChatFormatting.GRAY));
   }
}
