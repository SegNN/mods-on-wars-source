package com.fullfud.fullfud.core.network;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.item.FpvConfiguratorItem;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "fullfud"
)
public final class FpvConfiguratorSessions {
   private static final Map<ServerPlayer, FpvConfiguratorSessions.Session> SESSIONS = new WeakHashMap<>();
   private static final long LIFETIME_NANOS = 1800000000000L;

   private FpvConfiguratorSessions() {
   }

   public static void open(ServerPlayer player, FpvDroneEntity drone) {
      if (canConfigure(player, drone)) {
         SESSIONS.put(player, new FpvConfiguratorSessions.Session(drone.getUUID(), System.nanoTime()));
      }
   }

   public static boolean consume(ServerPlayer player, FpvDroneEntity drone) {
      if (player != null && drone != null) {
         FpvConfiguratorSessions.Session session = SESSIONS.remove(player);
         return session != null
            && session.droneId.equals(drone.getUUID())
            && System.nanoTime() - session.openedAt <= 1800000000000L
            && canConfigure(player, drone);
      } else {
         return false;
      }
   }

   private static boolean canConfigure(ServerPlayer player, FpvDroneEntity drone) {
      return player != null
         && drone != null
         && player.isAlive()
         && !player.isSpectator()
         && player.level() == drone.level()
         && drone.isAlive()
         && drone.canAccessPlayer(player)
         && player.distanceToSqr(drone) <= 64.0
         && (player.getMainHandItem().getItem() instanceof FpvConfiguratorItem || player.getOffhandItem().getItem() instanceof FpvConfiguratorItem);
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      SESSIONS.remove(event.getEntity());
   }

   @SubscribeEvent
   public static void onStop(ServerStoppedEvent event) {
      SESSIONS.clear();
   }

   private record Session(UUID droneId, long openedAt) {
   }
}
