package com.flpv.compat;

import com.flpv.FLPV;
import com.tacz.guns.config.common.GunConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv"
)
public final class FLPVTaczSoundRange {
   public static final int FIRE_RANGE = 400;

   private FLPVTaczSoundRange() {
   }

   public static int apply() {
      try {
         IntValue var0 = GunConfig.DEFAULT_GUN_FIRE_SOUND_DISTANCE;
         if (var0 == null) {
            return -1;
         } else {
            if ((Integer)var0.get() < 400) {
               var0.set(400);
               FLPV.LOGGER.info("[FLPV] TaCZ shots are heard up to {} blocks", 400);
            }

            return (Integer)var0.get();
         }
      } catch (Throwable var1) {
         return -1;
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      apply();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Client {
      private Client() {
      }

      @SubscribeEvent
      public static void onJoin(LoggingIn var0) {
         FLPVTaczSoundRange.apply();
      }
   }
}
