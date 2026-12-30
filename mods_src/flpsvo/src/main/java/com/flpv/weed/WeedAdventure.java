package com.flpv.weed;

import com.flpv.FLPV;
import com.flpv.block.FLPVBlocks;
import com.flpv.server.FLPVAdventureUse;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WeedAdventure {
   private WeedAdventure() {
   }

   public static boolean isJobItem(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         Item var1 = var0.getItem();
         return var1 instanceof WeedPotItem
            || var1 instanceof WeedGeoBlockItem
            || var1 instanceof WeedSeedItem
            || var1 instanceof WeedBucketItem
            || var1 instanceof WeedWateringCanItem
            || var1 instanceof WeedPrunerItem;
      } else {
         return false;
      }
   }

   public static boolean isJobBlock(BlockState var0) {
      return var0.is((Block)FLPVBlocks.WEED_POT.get()) || var0.is((Block)FLPVBlocks.WEED_TABLE.get());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onUse(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         if (!var1.isSpectator() && !var1.getAbilities().mayBuild) {
            InteractionHand var7 = var0.getHand();
            ItemStack var3 = var1.getItemInHand(var7);
            if (isJobItem(var3)) {
               if (!WeedGuard.allowed(var1)) {
                  var0.setCanceled(true);
                  var0.setCancellationResult(InteractionResult.FAIL);
               } else {
                  InteractionResult var4;
                  try {
                     var4 = FLPVAdventureUse.use(var1, var7, var0.getHitVec());
                  } catch (Throwable var6) {
                     FLPV.LOGGER.warn("A weed job item could not be used by {}: {}", var1.getGameProfile().getName(), var6.toString());
                     return;
                  }

                  if (!var4.consumesAction()) {
                     if (var3.getItem() instanceof BlockItem) {
                        var1.displayClientMessage(Component.literal("§cЗдесь нельзя ставить: база, зона спавна или место занято."), true);
                     }
                  } else {
                     var0.setCanceled(true);
                     var0.setCancellationResult(var4);
                  }
               }
            }
         }
      }
   }
}
