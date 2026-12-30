package com.flpv.network;

import com.flpv.FLPV;
import com.flpv.server.admin.FLPVSuspicion;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPacketLimiter {
   private static final FLPVPacketLimiter.Rate DEFAULT = new FLPVPacketLimiter.Rate(40.0, 80.0);
   private static final FLPVPacketLimiter.Rate OVERALL = new FLPVPacketLimiter.Rate(300.0, 600.0);
   private static final Map<String, FLPVPacketLimiter.Rate> RATES = Map.of(
      "SquadActionRequestPacket",
      new FLPVPacketLimiter.Rate(3.0, 6.0),
      "KitCountsRequestPacket",
      new FLPVPacketLimiter.Rate(2.0, 4.0),
      "FLPVMapSyncStatusPacket",
      new FLPVPacketLimiter.Rate(0.4, 2.0),
      "FLPVAuthRequestPacket",
      new FLPVPacketLimiter.Rate(1.0, 5.0),
      "FLPVRegisterRPC2SPacket",
      new FLPVPacketLimiter.Rate(0.5, 3.0),
      "AdminRequestScreenshotPacket",
      new FLPVPacketLimiter.Rate(2.0, 4.0)
   );
   private static final Map<UUID, Map<String, double[]>> BUCKETS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_WARNING = new ConcurrentHashMap<>();

   private FLPVPacketLimiter() {
   }

   public static boolean allow(ServerPlayer var0, String var1) {
      if (var0 == null) {
         return true;
      } else {
         FLPVPacketLimiter.Rate var2 = RATES.getOrDefault(var1, DEFAULT);
         return take(var0.getUUID(), var1, var2, var0) && take(var0.getUUID(), "*", OVERALL, var0);
      }
   }

   public static boolean allow(ServerPlayer var0, String var1, double var2, double var4) {
      return var0 == null ? true : take(var0.getUUID(), var1, new FLPVPacketLimiter.Rate(var2, var4), var0);
   }

   private static boolean take(UUID var0, String var1, FLPVPacketLimiter.Rate var2, ServerPlayer var3) {
      long var4 = System.nanoTime();
      double[] var6 = BUCKETS.computeIfAbsent(var0, var0x -> new ConcurrentHashMap<>()).computeIfAbsent(var1, var3x -> new double[]{var2.burst, var4});
      synchronized (var6) {
         double var8 = (var4 - var6[1]) / 1.0E9;
         var6[1] = var4;
         var6[0] = Math.min(var2.burst, var6[0] + var8 * var2.perSecond);
         if (var6[0] >= 1.0) {
            var6[0]--;
            return true;
         }
      }

      long var7 = var4 / 1000000L;
      Long var9 = LAST_WARNING.get(var0);
      if (var9 == null || var7 - var9 > 60000L) {
         LAST_WARNING.put(var0, var7);
         FLPV.LOGGER.warn("Packet flood: {} of {} is dropped (over the limit)", var1, var0);
         FLPVSuspicion.report(var3, "пакеты", "флуд пакетами", var1);
      }

      return false;
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      BUCKETS.remove(var1);
      LAST_WARNING.remove(var1);
   }

   public static void resetForTests() {
      BUCKETS.clear();
      LAST_WARNING.clear();
   }

   private record Rate(double perSecond, double burst) {
   }
}
