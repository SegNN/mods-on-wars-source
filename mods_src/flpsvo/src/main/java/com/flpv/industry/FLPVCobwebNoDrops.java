package com.flpv.industry;

import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCobwebNoDrops {
   private FLPVCobwebNoDrops() {
   }

   @SubscribeEvent
   public static void onLootTableLoad(LootTableLoadEvent var0) {
      if (Blocks.COBWEB.getLootTable().equals(var0.getName())) {
         var0.setCanceled(true);
      }
   }
}
