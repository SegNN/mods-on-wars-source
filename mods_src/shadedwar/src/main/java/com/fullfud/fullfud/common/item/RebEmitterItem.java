package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RebEmitterItem extends Item {
   public RebEmitterItem(Properties properties) {
      super(properties);
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      if (level instanceof ServerLevel serverLevel) {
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
               RebEmitterEntity emitter = (RebEmitterEntity)((EntityType)FullfudRegistries.REB_EMITTER_ENTITY.get()).create(serverLevel);
               if (emitter == null) {
                  return InteractionResult.FAIL;
               } else {
                  emitter.moveTo(placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5, context.getRotation(), 0.0F);
                  if (!serverLevel.noCollision(emitter)) {
                     emitter.discard();
                     return InteractionResult.FAIL;
                  } else {
                     serverLevel.addFreshEntity(emitter);
                     if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                        context.getItemInHand().shrink(1);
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
