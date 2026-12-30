package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVCapture;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPmcPoints {
   private static final boolean OFF_167D = true;
   private static final long KILL_REPEAT_MS = 180000L;
   private static FLPVPmcPoints.Config config;
   private static final Map<String, Long> KILLS = new HashMap<>();
   private static final Map<String, double[]> EXTRA = new HashMap<>();
   private static int tick;

   private FLPVPmcPoints() {
   }

   public static synchronized FLPVPmcPoints.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("pmc_points.json");
         config = FLPVJson.read(var0, FLPVPmcPoints.Config.class);
         if (config == null) {
            config = new FLPVPmcPoints.Config();
         }

         if (config.hourlyPoints < 0.0) {
            config.hourlyPoints = 0.0;
         }

         FLPVJson.write(var0, config, true);
      }

      return config;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tick % 20 == 0) {
         try {
            drip(var0.getServer(), 1.0);
         } catch (RuntimeException var2) {
            FLPV.LOGGER.warn("PmcPoints: the hour failed: {}", var2.toString());
         }
      }
   }

   public static void drip(MinecraftServer var0, double var1) {
   }

   private static boolean anyOnline(MinecraftServer var0, FLPVOrgs.Org var1) {
      if (var0 == null) {
         return true;
      } else {
         for (String var3 : var1.members.keySet()) {
            try {
               if (var0.getPlayerList().getPlayer(UUID.fromString(var3)) != null) {
                  return true;
               }
            } catch (IllegalArgumentException var5) {
            }
         }

         return false;
      }
   }

   public static double onContractDone(FLPVOrgs.Org var0) {
      return var0 != null && var0.isPmc() ? grant(var0, config().contractPoints) : 0.0;
   }

   public static double onKill(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      if (var0 != null && var1 != null && var0 != var1 && !var2) {
         FLPVOrgs.Org var3 = FLPVOrgs.of(var0.getUUID());
         if (var3 != null && var3.isPmc()) {
            FLPVOrgs.Org var4 = FLPVOrgs.of(var1.getUUID());
            if (var4 != null && var4.id.equals(var3.id)) {
               return 0.0;
            } else if (var1.level().dimension() == Level.OVERWORLD && FLPVCapture.inAnyPoint(var1.getX(), var1.getZ())) {
               long var5 = System.currentTimeMillis();
               synchronized (FLPVPmcPoints.class) {
                  KILLS.values().removeIf(var2x -> var5 - var2x > 180000L);
                  if (KILLS.putIfAbsent(var0.getUUID() + ">" + var1.getUUID(), var5) != null) {
                     return 0.0;
                  }
               }

               return grant(var3, config().killPoints);
            } else {
               return 0.0;
            }
         } else {
            return 0.0;
         }
      } else {
         return 0.0;
      }
   }

   public static double onVehicleKill(ServerPlayer var0) {
      if (var0 == null) {
         return 0.0;
      } else {
         FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
         return var1 != null && var1.isPmc() ? grant(var1, config().vehiclePoints) : 0.0;
      }
   }

   private static synchronized double grant(FLPVOrgs.Org var0, double var1) {
      return 0.0;
   }

   public static synchronized void resetForTests() {
      config = null;
      KILLS.clear();
      EXTRA.clear();
      tick = 0;
   }

   public static final class Config {
      public int version = 1;
      public double hourlyPoints = 2.5;
      public boolean onlineOnly = true;
      public double contractPoints = 1.0;
      public double killPoints = 0.1;
      public double vehiclePoints = 0.2;
      public double extraHourCap = 3.0;
   }
}
