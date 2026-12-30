package com.flpv.flashlight;

import com.tacz.guns.api.item.IGun;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVFlashlightServer {
   private static final Map<UUID, Boolean> ON = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> LAST_CHANGE = new ConcurrentHashMap<>();

   private FLPVFlashlightServer() {
   }

   static void set(ServerPlayer var0, boolean var1) {
      int var2 = var0.server.getTickCount();
      Integer var3 = LAST_CHANGE.get(var0.getUUID());
      if (var3 == null || var2 - var3 >= 5) {
         boolean var4 = ON.containsKey(var0.getUUID());
         if (var1 && IGun.getIGunOrNull(var0.getMainHandItem()) == null) {
            var1 = false;
         }

         if (var1 != var4) {
            LAST_CHANGE.put(var0.getUUID(), var2);
            if (var1) {
               ON.put(var0.getUUID(), Boolean.TRUE);
            } else {
               ON.remove(var0.getUUID());
            }

            FLPVFlashlightNet.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVFlashlightNet.StatePacket(var0.getUUID(), var1));
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         for (UUID var3 : ON.keySet()) {
            FLPVFlashlightNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVFlashlightNet.StatePacket(var3, true));
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      LAST_CHANGE.remove(var1);
      if (ON.remove(var1) != null) {
         FLPVFlashlightNet.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVFlashlightNet.StatePacket(var1, false));
      }
   }
}
