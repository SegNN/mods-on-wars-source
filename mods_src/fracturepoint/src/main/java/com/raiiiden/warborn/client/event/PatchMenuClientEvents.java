package com.raiiiden.warborn.client.event;

import com.raiiiden.warborn.client.gui.PatchMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class PatchMenuClientEvents {
   private PatchMenuClientEvents() {
   }

   private static boolean isPatchMenuOpen() {
      return Minecraft.getInstance().screen instanceof PatchMenuScreen;
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      if (isPatchMenuOpen()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRenderLocalPlayer(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (isPatchMenuOpen() && event.getEntity() == mc.player) {
         event.setCanceled(true);
      }
   }
}
