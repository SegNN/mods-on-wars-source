package com.fullfud.fullfud.core.network;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "fullfud"
)
public final class ServerPacketGuard {
   private static final Map<ServerPlayer, EnumMap<ServerPacketGuard.Action, ServerPacketGuard.Bucket>> LIMITS = new WeakHashMap<>();

   private ServerPacketGuard() {
   }

   public static synchronized boolean accept(ServerPlayer player, ServerPacketGuard.Action action) {
      if (player != null && action != null) {
         long now = System.nanoTime();
         return LIMITS.computeIfAbsent(player, ignored -> new EnumMap<>(ServerPacketGuard.Action.class))
            .computeIfAbsent(action, ignored -> new ServerPacketGuard.Bucket(action.rate, action.burst, now))
            .accept(now);
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static synchronized void onLogout(PlayerLoggedOutEvent event) {
      LIMITS.remove(event.getEntity());
   }

   @SubscribeEvent
   public static synchronized void onStop(ServerStoppedEvent event) {
      LIMITS.clear();
   }

   public static enum Action {
      FPV_CONTROL(120.0, 40),
      SHAHED_CONTROL(60.0, 20),
      FPV_RELEASE(4.0, 8),
      FLAMINGO_LAUNCH(2.0, 4),
      FLAMINGO_TARGET(10.0, 20),
      FPV_CONFIG(2.0, 4),
      CAMERA_DRONE_CONTROL(60.0, 20),
      SHAHED_STRIKE(1.0, 3);

      final double rate;
      final int burst;

      private Action(double rate, int burst) {
         this.rate = rate;
         this.burst = burst;
      }
   }

   public static final class Bucket {
      private final double rate;
      private final int capacity;
      private double tokens;
      private long last;

      public Bucket(double rate, int capacity, long now) {
         this.rate = rate;
         this.capacity = capacity;
         this.tokens = capacity;
         this.last = now;
      }

      public boolean accept(long now) {
         this.tokens = Math.min((double)this.capacity, this.tokens + Math.max(0L, now - this.last) * this.rate / 1.0E9);
         this.last = Math.max(this.last, now);
         if (this.tokens < 1.0) {
            return false;
         } else {
            this.tokens--;
            return true;
         }
      }
   }
}
