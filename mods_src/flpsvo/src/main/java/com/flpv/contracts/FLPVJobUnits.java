package com.flpv.contracts;

import com.flpv.FLPV;
import com.flpv.server.FLPVPromotion;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVJobUnits {
   private static final Map<String, Long> PAIRS = new ConcurrentHashMap<>();

   private FLPVJobUnits() {
   }

   public static void task(ServerPlayer var0, FLPVJobUnits.Job var1, int var2) {
      if (var0 != null && var2 > 0) {
         try {
            FLPVDailyContracts.progress(var0, var1, var2);
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Tasks of the day: progress of {} failed: {}", var1, var4.toString());
         }
      }
   }

   public static void taskWith(ServerPlayer var0, ServerPlayer var1, FLPVJobUnits.Job var2, int var3) {
      if (var0 != null && var1 != null && var0 != var1) {
         long var4 = System.currentTimeMillis();
         if (PAIRS.size() > 400) {
            PAIRS.values().removeIf(var2x -> var2x < var4);
         }

         String var6 = var2 + ">" + var0.getUUID() + ">" + var1.getUUID();
         if (PAIRS.getOrDefault(var6, 0L) <= var4) {
            PAIRS.put(var6, var4 + var3 * 60000L);
            task(var0, var2, 1);
         }
      }
   }

   public static void done(ServerPlayer var0, FLPVJobUnits.Job var1, int var2) {
      if (var0 != null && var1 != null && var2 > 0) {
         try {
            FLPVPromotion.onJob(var0, var1, var2);
         } catch (Throwable var6) {
            FLPV.LOGGER.warn("Report book: norm of {} failed: {}", var1, var6.toString());
         }

         try {
            FLPVDailyContracts.progress(var0, var1, var2);
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("Contracts: progress of {} failed: {}", var1, var5.toString());
         }

         try {
            FLPVCaseDrops.roll(var0, var1, var2);
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Case drops: roll of {} failed: {}", var1, var4.toString());
         }
      }
   }

   public static enum Job {
      SHIFT,
      VEIN,
      ORE,
      CRATE,
      TRUCK,
      WEED,
      NEUTRAL,
      KILL,
      ONLINE,
      UGON,
      HOLD,
      VEHICLE,
      REVIVE,
      BOT,
      LUMBER,
      LOADER,
      FIGHT,
      BASE,
      SNOW,
      FAR,
      TROPHY,
      CAPTIVE;

      public static FLPVJobUnits.Job byName(String var0) {
         if (var0 == null) {
            return null;
         } else {
            for (FLPVJobUnits.Job var4 : values()) {
               if (var4.name().equalsIgnoreCase(var0)) {
                  return var4;
               }
            }

            return null;
         }
      }
   }
}
