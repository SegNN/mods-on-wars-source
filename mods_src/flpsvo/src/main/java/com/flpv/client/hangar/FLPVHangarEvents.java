package com.flpv.client.hangar;

import com.flpv.client.graffiti.GraffitiSync;
import com.flpv.client.graffiti.PaintRegistry;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVHangarEvents {
   private FLPVHangarEvents() {
   }

   @SubscribeEvent
   public static void renderTick(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         PaintRegistry.tick();
         if (FLPVHangarClient.active()) {
            FLPVHangarClient.updateCamera();
         }
      }
   }

   @SubscribeEvent
   public static void hidePlayer(Pre var0) {
      if (FLPVHangarClient.active() && var0.getEntity() == Minecraft.getInstance().player) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hideHand(RenderHandEvent var0) {
      if (FLPVHangarClient.active()) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void hideGui(net.minecraftforge.client.event.RenderGuiEvent.Pre var0) {
      if (FLPVHangarClient.active()) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void clientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         PaintRegistry.tick();
         GraffitiSync.tick();
         if (FLPVHangarClient.active()) {
            FLPVHangarClient.keepCamera();
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      FLPVHangarClient.onDisconnect();
      PaintRegistry.detachAll();
   }
}
