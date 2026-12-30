package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.network.FLPVNetwork;
import com.flpv.vehicledmg.net.VehicleHitDebugS2CPacket;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class VehicleDiagnostics {
   private static final Set<UUID> DEBUG = ConcurrentHashMap.newKeySet();
   private static final Deque<HitReport> RECENT = new ArrayDeque<>();
   private static final int KEEP = 64;
   private static volatile boolean logToFile;

   private VehicleDiagnostics() {
   }

   public static boolean isOn(UUID var0) {
      return DEBUG.contains(var0);
   }

   public static boolean toggle(UUID var0) {
      if (!DEBUG.remove(var0)) {
         DEBUG.add(var0);
         return true;
      } else {
         return false;
      }
   }

   public static void set(UUID var0, boolean var1) {
      if (var1) {
         DEBUG.add(var0);
      } else {
         DEBUG.remove(var0);
      }
   }

   public static boolean anyone() {
      return !DEBUG.isEmpty();
   }

   public static void setLogToFile(boolean var0) {
      logToFile = var0;
   }

   public static boolean logToFile() {
      return logToFile;
   }

   public static synchronized void emit(HitReport var0, ServerLevel var1) {
      if (var0 != null) {
         RECENT.addFirst(var0);

         while (RECENT.size() > 64) {
            RECENT.removeLast();
         }

         if (logToFile) {
            FLPV.LOGGER.info("[VehicleDamage] {}", var0.full());
         }

         if (!DEBUG.isEmpty() && var1 != null) {
            double var2 = VehicleDamageSettings.get().effects.debugRange;
            VehicleHitDebugS2CPacket var4 = new VehicleHitDebugS2CPacket(
               var0.x, var0.y, var0.z, (byte)var0.result.ordinal(), (float)var0.hullDamage, var0.headline(), List.copyOf(var0.lines)
            );

            for (ServerPlayer var6 : var1.players()) {
               if (DEBUG.contains(var6.getUUID()) && var6.distanceToSqr(var0.x, var0.y, var0.z) <= var2 * var2) {
                  try {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var6), var4);
                  } catch (Throwable var8) {
                  }
               }
            }
         }
      }
   }

   public static synchronized HitReport last() {
      return RECENT.peekFirst();
   }

   public static synchronized List<HitReport> recent() {
      return List.copyOf(RECENT);
   }

   public static synchronized void clear() {
      RECENT.clear();
   }
}
