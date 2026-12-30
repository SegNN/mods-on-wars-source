package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.common.entity.Fp5LauncherEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class Fp5LauncherItem extends Item {
   public Fp5LauncherItem(Properties properties) {
      super(properties);
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      Player player = context.getPlayer();
      if (level instanceof ServerLevel serverLevel && player != null) {
         Direction face = context.getClickedFace();
         BlockPos clickedPos = context.getClickedPos();
         BlockPos placePos = face == Direction.UP ? clickedPos.above() : clickedPos.relative(face);
         if (!serverLevel.isEmptyBlock(placePos)) {
            return InteractionResult.FAIL;
         } else {
            BlockState support = serverLevel.getBlockState(placePos.below());
            if (!support.isFaceSturdy(serverLevel, placePos.below(), Direction.UP)) {
               return InteractionResult.FAIL;
            } else {
               Fp5LauncherEntity launcher = (Fp5LauncherEntity)((EntityType)FullfudRegistries.FP5_LAUNCHER_ENTITY.get()).create(serverLevel);
               if (launcher == null) {
                  return InteractionResult.FAIL;
               } else {
                  ItemStack stack = context.getItemInHand();
                  launcher.moveTo(placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5, player.getYRot(), 0.0F);
                  launcher.refreshLauncherBounds();
                  if (!serverLevel.noCollision(launcher)) {
                     launcher.discard();
                     return InteractionResult.FAIL;
                  } else {
                     serverLevel.addFreshEntity(launcher);
                     if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                     }

                     return InteractionResult.sidedSuccess(level.isClientSide);
                  }
               }
            }
         }
      } else {
         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }
}
