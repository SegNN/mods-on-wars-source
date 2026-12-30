package com.flpv.client;

import com.flpv.compat.FLPVEmoteGuard;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class FLPVEmoteGuardClient {
   private FLPVEmoteGuardClient() {
   }

   private static Player player(UUID var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.level != null && var0 != null ? var1.level.getPlayerByUUID(var0) : null;
   }

   private static boolean remoteCamera(Minecraft var0) {
      return var0.getCameraEntity() != null && var0.getCameraEntity() != var0.player;
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      private Setup() {
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent var0) {
         FLPVEmoteGuard.remoteView = var0x -> var0x == Minecraft.getInstance().player && FLPVEmoteGuardClient.remoteCamera(Minecraft.getInstance());
         var0.enqueueWork(() -> FLPVEmoteGuard.register("io.github.kosmx.emotes.api.events.client.ClientEmoteEvents", FLPVEmoteGuardClient::player));
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Ticks {
      private Ticks() {
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent var0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var0.phase == Phase.END && var1.player != null && var1.player.tickCount % 5 == 0) {
            String var2 = FLPVEmoteGuard.refusal(var1.player);
            if (var2 != null && FLPVEmoteGuard.stopEmote(var1.player)) {
               var1.player.displayClientMessage(Component.literal("§c" + var2), true);
            }
         }
      }
   }
}
