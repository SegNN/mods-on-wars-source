package com.flpv.server.combat;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPvpMode {
   public static final long DURATION_MS = 60000L;
   public static final String APP = "pvpm";
   public static final int OP_STATE = 0;
   private static final long RESEND_MS = 1000L;
   private static final Map<UUID, Long> UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> SENT_UNTIL = new ConcurrentHashMap<>();
   private static volatile long clientUntil;
   private static volatile long testOffsetMs;

   private FLPVPvpMode() {
   }

   static long now() {
      return System.currentTimeMillis() + testOffsetMs;
   }

   public static void shiftClockForTests(long var0) {
      testOffsetMs += var0;
   }

   public static void resetForTests() {
      testOffsetMs = 0L;
      UNTIL.clear();
      SENT_UNTIL.clear();
      clientUntil = 0L;
   }

   public static void onPvpHit(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0 != var1 && !var0.getUUID().equals(var1.getUUID())) {
         mark(var0);
         mark(var1);
      }
   }

   public static void mark(ServerPlayer var0) {
      if (var0 != null && !var0.isCreative() && !var0.isSpectator()) {
         long var1 = now() + 60000L;
         UNTIL.put(var0.getUUID(), var1);
         Long var3 = SENT_UNTIL.get(var0.getUUID());
         if (var3 == null || var3 < now() || var1 - var3 >= 1000L) {
            sync(var0);
         }
      }
   }

   public static void clear(ServerPlayer var0) {
      if (var0 != null) {
         boolean var1 = UNTIL.remove(var0.getUUID()) != null;
         if (var1 || SENT_UNTIL.containsKey(var0.getUUID())) {
            sync(var0);
         }
      }
   }

   public static long remainingMs(Player var0) {
      if (var0 == null) {
         return 0L;
      } else {
         return var0.level().isClientSide ? Math.max(0L, clientUntil - System.currentTimeMillis()) : remainingMs(var0.getUUID());
      }
   }

   public static long remainingMs(UUID var0) {
      if (var0 == null) {
         return 0L;
      } else {
         Long var1 = UNTIL.get(var0);
         if (var1 == null) {
            return 0L;
         } else {
            long var2 = var1 - now();
            if (var2 <= 0L) {
               UNTIL.remove(var0, var1);
               return 0L;
            } else {
               return var2;
            }
         }
      }
   }

   public static boolean active(Player var0) {
      return remainingMs(var0) > 0L;
   }

   public static void sync(ServerPlayer var0) {
      long var1 = remainingMs(var0.getUUID());
      if (var1 > 0L) {
         SENT_UNTIL.put(var0.getUUID(), now() + var1);
      } else {
         SENT_UNTIL.remove(var0.getUUID());
      }

      try {
         FLPVApps.send(var0, "pvpm", 0, var2 -> var2.writeVarInt((int)Math.min(2147483647L, var1)));
      } catch (RuntimeException var4) {
         FLPV.LOGGER.debug("PvP mode sync: {}", var4.toString());
      }
   }

   public static void acceptOnClient(long var0) {
      clientUntil = var0 <= 0L ? 0L : System.currentTimeMillis() + var0;
   }

   public static long clientRemainingMs() {
      return Math.max(0L, clientUntil - System.currentTimeMillis());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (!var0.isCanceled() && var0.getEntity() instanceof ServerPlayer var1) {
         clear(var1);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         SENT_UNTIL.remove(var1.getUUID());
         if (remainingMs(var1.getUUID()) > 0L) {
            sync(var1);
         }
      }
   }
}
