package com.flpv.convoy.bot.client;

import com.flpv.convoy.bot.ConvoyBotEntity;
import com.tacz.guns.api.event.common.GunShootEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ConvoyBotShots {
   private ConvoyBotShots() {
   }

   @SubscribeEvent
   public static void onShoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isClient()) {
         if (var0.getShooter() instanceof ConvoyBotEntity var1 && var1.level().isClientSide()) {
            var1.animShotAt = var1.tickCount;
         }
      }
   }
}
