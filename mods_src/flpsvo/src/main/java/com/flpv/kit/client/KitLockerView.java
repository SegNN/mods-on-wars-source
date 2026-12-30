package com.flpv.kit.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderHighlightEvent.Block;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class KitLockerView {
   private KitLockerView() {
   }

   private static boolean lockerOpen() {
      return Minecraft.getInstance().screen instanceof KitLockerScreen;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hand(RenderHandEvent var0) {
      if (lockerOpen()) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void outline(Block var0) {
      if (lockerOpen()) {
         var0.setCanceled(true);
      }
   }
}
