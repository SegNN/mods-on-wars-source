package com.flpv.client.hud;

import com.flpv.network.FLPVCrateLoadC2SPacket;
import com.flpv.network.FLPVNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVCrateClient {
   private static int sent = 0;

   private FLPVCrateClient() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onUse(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && FLPVNpcPlateHud.carriedCrate(var1) != null) {
            var0.setCanceled(true);
            var0.setSwingHand(false);
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         int var2 = 0;
         if (var1.player != null
            && var1.level != null
            && var1.screen == null
            && var1.options.keyUse.isDown()
            && FLPVNpcPlateHud.carriedCrate(var1) != null) {
            var2 = var1.player.isShiftKeyDown() ? 2 : 1;
         }

         if (var2 != sent) {
            sent = var2;
            FLPVNetwork.sendToServerSafe(new FLPVCrateLoadC2SPacket(var2));
         }
      }
   }
}
