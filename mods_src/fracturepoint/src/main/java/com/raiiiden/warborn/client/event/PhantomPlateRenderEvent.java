package com.raiiiden.warborn.client.event;

import com.raiiiden.warborn.client.renderer.PhantomPlateRenderManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class PhantomPlateRenderEvent {
   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         PhantomPlateRenderManager.getInstance().tick();
      }
   }
}
