package com.flpv.kpk;

import com.flpv.couple.FLPVCarry;
import com.flpv.haul.FLPVHaul;
import com.flpv.network.FLPVKpkStateS2CPacket;
import com.flpv.network.FLPVNetwork;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVKpkState {
   private static final Set<UUID> OPEN = ConcurrentHashMap.newKeySet();

   private FLPVKpkState() {
   }

   public static boolean handsFree(ServerPlayer var0) {
      return FLPVHaul.carriedBy(var0) == null && var0.getMainHandItem().isEmpty() && var0.getOffhandItem().isEmpty() && !var0.isUsingItem();
   }

   public static boolean isOpen(UUID var0) {
      return OPEN.contains(var0);
   }

   public static void set(ServerPlayer var0, boolean var1) {
      if (!var1) {
         if (!OPEN.remove(var0.getUUID())) {
            return;
         }
      } else {
         boolean var2 = var0.isSpectator() && var0.hasPermissions(2);
         if (!var0.isAlive() || var0.isSpectator() && !var2 || !var2 && (!handsFree(var0) || FLPVCarry.busy(var0.getUUID()))) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVKpkStateS2CPacket(var0.getId(), false));
            OPEN.remove(var0.getUUID());
            return;
         }

         OPEN.add(var0.getUUID());
      }

      broadcast(var0, var1);
   }

   private static void broadcast(ServerPlayer var0, boolean var1) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0), new FLPVKpkStateS2CPacket(var0.getId(), var1));
   }

   private static void clear(ServerPlayer var0) {
      if (OPEN.remove(var0.getUUID())) {
         broadcast(var0, false);
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking var0) {
      if (var0.getTarget() instanceof ServerPlayer var1 && var0.getEntity() instanceof ServerPlayer var2) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2), new FLPVKpkStateS2CPacket(var1.getId(), OPEN.contains(var1.getUUID())));
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         OPEN.remove(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         clear(var1);
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         clear(var1);
      }
   }
}
