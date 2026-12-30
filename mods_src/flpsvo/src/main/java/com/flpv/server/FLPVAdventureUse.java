package com.flpv.server;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ForgeHooks;

public final class FLPVAdventureUse {
   private FLPVAdventureUse() {
   }

   public static InteractionResult use(ServerPlayer var0, InteractionHand var1, BlockHitResult var2) {
      ItemStack var3 = var0.getItemInHand(var1);
      UseOnContext var4 = new UseOnContext(var0, var1, var2);
      if (var3.getItem() instanceof BlockItem) {
         Abilities var11 = var0.getAbilities();
         boolean var6 = var11.mayBuild;
         var11.mayBuild = true;

         InteractionResult var7;
         try {
            var7 = ForgeHooks.onPlaceItemIntoWorld(var4);
         } finally {
            var11.mayBuild = var6;
         }

         return var7;
      } else {
         BlockPos var5 = var4.getClickedPos().relative(var4.getClickedFace());
         if (FLPVSpawnZone.protectsBlock(var0.level(), var5, var0)) {
            var0.displayClientMessage(Component.literal("§c[Спавн] здесь нельзя ставить"), true);
            return InteractionResult.FAIL;
         } else {
            return var3.getItem().useOn(var4);
         }
      }
   }
}
