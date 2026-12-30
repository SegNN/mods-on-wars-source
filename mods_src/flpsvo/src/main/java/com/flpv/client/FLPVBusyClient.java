package com.flpv.client;

import com.flpv.client.couple.CarryClient;
import com.flpv.client.gui.economy.FLPVHackScreen;
import com.flpv.client.gui.economy.FLPVMachineScreen;
import com.flpv.client.gui.economy.FLPVMiningScreen;
import com.flpv.client.gui.economy.FLPVRepairScreen;
import com.flpv.client.hud.FLPVNpcPlateHud;
import com.flpv.compat.FLPVBusyGuard;
import com.flpv.compat.FLPVTaczMovementCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVBusyClient {
   private static boolean registered;
   private static boolean wasBusy;

   private FLPVBusyClient() {
   }

   public static boolean busy(Minecraft var0) {
      if (var0 == null || var0.player == null) {
         return false;
      } else if (var0.player.isPassenger() || CarryClient.busy()) {
         return true;
      } else if (FLPVNpcPlateHud.carriedCrate(var0) != null) {
         return true;
      } else {
         Screen var1 = var0.screen;
         return var1 instanceof FLPVMachineScreen || var1 instanceof FLPVMiningScreen || var1 instanceof FLPVHackScreen || var1 instanceof FLPVRepairScreen;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (!registered && var1.player != null) {
            registered = true;
            FLPVBusyGuard.register(
               "io.github.kosmx.emotes.api.events.client.ClientEmoteEvents",
               "io.github.kosmx.emotes.api.events.client.ClientEmoteEvents$EmoteVerifier",
               var0x -> {
                  Minecraft var1x = Minecraft.getInstance();
                  return var1x.player != null && var0x.equals(var1x.player.getUUID()) && busy(var1x);
               }
            );
         }

         boolean var2 = busy(var1);
         if (var2) {
            FLPVTaczMovementCompat.blockLean();
            if (!wasBusy) {
               stopEmote();
            }
         }

         wasBusy = var2;
      }
   }

   private static void stopEmote() {
      try {
         Class var0 = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteAPI");
         Class var1 = Class.forName("dev.kosmx.playerAnim.core.data.KeyframeAnimation");
         var0.getMethod("playEmote", var1).invoke(null, null);
      } catch (Throwable var2) {
      }
   }
}
