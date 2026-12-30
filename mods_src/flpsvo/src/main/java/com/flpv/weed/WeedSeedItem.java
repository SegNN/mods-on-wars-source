package com.flpv.weed;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

public class WeedSeedItem extends Item {
   public WeedSeedItem(Properties var1) {
      super(var1);
   }

   public InteractionResult useOn(UseOnContext var1) {
      BlockState var2 = var1.getLevel().getBlockState(var1.getClickedPos());
      if (!(var2.getBlock() instanceof WeedPotBlock)) {
         return InteractionResult.PASS;
      } else if (var1.getLevel().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         if (var1.getPlayer() instanceof ServerPlayer var3) {
            WeedFarm.beginPlant(var3, var1.getClickedPos(), this);
         }

         return InteractionResult.CONSUME;
      }
   }
}
