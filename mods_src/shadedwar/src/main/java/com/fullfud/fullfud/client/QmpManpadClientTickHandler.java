package com.fullfud.fullfud.client;

import com.fullfud.fullfud.core.network.packet.QmpManpadStatePacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fullfud",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class QmpManpadClientTickHandler {
   private QmpManpadClientTickHandler() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ClientLevel level && ModList.get().isLoaded("mts")) {
         QmpManpadClientCompat.expire(level);
      }
   }

   public static void accept(QmpManpadStatePacket packet) {
      if (ModList.get().isLoaded("mts")) {
         QmpManpadClientCompat.accept(packet);
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut event) {
      if (ModList.get().isLoaded("mts")) {
         QmpManpadClientCompat.clear();
      }
   }
}
