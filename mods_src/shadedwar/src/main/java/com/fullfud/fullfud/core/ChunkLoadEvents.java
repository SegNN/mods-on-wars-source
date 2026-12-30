package com.fullfud.fullfud.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   bus = Bus.FORGE
)
public final class ChunkLoadEvents {
   private ChunkLoadEvents() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         ChunkLoadManager.cleanupStaleTickets();
      }
   }

   @SubscribeEvent
   public static void onLevelUnload(Unload event) {
      if (event.getLevel() instanceof ServerLevel serverLevel) {
         ChunkLoadManager.clearLevel(serverLevel);
      }
   }
}
