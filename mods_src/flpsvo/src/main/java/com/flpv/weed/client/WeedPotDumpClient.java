package com.flpv.weed.client;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.weed.WeedPotItem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class WeedPotDumpClient {
   private WeedPotDumpClient() {
   }

   @SubscribeEvent
   public static void onClick(InteractionKeyMappingTriggered var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.isAttack() && var1.player != null && var1.screen == null && WeedPotItem.hasSoil(var1.player.getMainHandItem())) {
         var0.setCanceled(true);
         var0.setSwingHand(false);
         AppsClient.send("weed", 12, var0x -> {});
         WeedDumpGame.begin(var1);
      }
   }
}
