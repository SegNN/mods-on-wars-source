package com.flpv.server.combat;

import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.ServerMessageSyncBaseTimestamp;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVShotClock {
   private static final Map<UUID, Integer> DUE = new ConcurrentHashMap<>();

   private FLPVShotClock() {
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      due(var0);
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent var0) {
      due(var0);
   }

   @SubscribeEvent
   public static void world(PlayerChangedDimensionEvent var0) {
      due(var0);
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      DUE.remove(var0.getEntity().getUUID());
   }

   private static void due(PlayerEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         DUE.put(var1.getUUID(), var1.server.getTickCount() + 60);
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !DUE.isEmpty()) {
         int var1 = var0.getServer().getTickCount();
         DUE.entrySet().removeIf(var2 -> {
            if (var1 < var2.getValue()) {
               return false;
            } else {
               ServerPlayer var3 = var0.getServer().getPlayerList().getPlayer(var2.getKey());
               if (var3 != null) {
                  NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), new ServerMessageSyncBaseTimestamp());
               }

               return true;
            }
         });
      }
   }
}
