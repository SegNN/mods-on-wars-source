package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.ugon.FLPVUgonkaTurnIn;
import com.flpv.weed.WeedOrders;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVHourCaps {
   private static final long HOUR_MS = 3600000L;
   private static int ticks;
   private static boolean loaded;

   private FLPVHourCaps() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("hour_caps.json");
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      save();
      loaded = false;
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      load();
      loaded = true;
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && loaded && ++ticks % 1200 == 0) {
         save();
      }
   }

   public static void save() {
      try {
         FLPVHourCaps.Saved var0 = new FLPVHourCaps.Saved();
         long var1 = System.currentTimeMillis();
         synchronized (FLPVFactoryPlant.class) {
            FLPVFactoryPlant.EARNED.forEach((var3, var4) -> {
               if (var4 != null && var1 - var4[0] < 3600000L) {
                  var0.machines.put(var3.toString(), (long[])var4.clone());
               }
            });
         }

         copy(FLPVMineManager.SOLD, var0.mine, var1);
         copy(FLPVWarehouse.TAKEN, var0.warehouse, var1);
         copy(FLPVUnitPerks.HITS, var0.unitHits, var1);
         copy(FLPVShadedWar.VP_HOUR, var0.vpDrones, var1);
         copy(WeedOrders.PAID, var0.weed, var1);
         var0.ugonka = FLPVUgonkaTurnIn.exportHour();
         FLPVJson.write(file(), var0, false);
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("[FLPV] hour caps not saved: {}", var6.toString());
      }
   }

   public static void load() {
      try {
         FLPVHourCaps.Saved var0 = FLPVJson.read(file(), FLPVHourCaps.Saved.class);
         if (var0 == null) {
            return;
         }

         long var1 = System.currentTimeMillis();
         synchronized (FLPVFactoryPlant.class) {
            put(var0.machines, FLPVFactoryPlant.EARNED, var1);
         }

         put(var0.mine, FLPVMineManager.SOLD, var1);
         put(var0.warehouse, FLPVWarehouse.TAKEN, var1);
         put(var0.unitHits, FLPVUnitPerks.HITS, var1);
         put(var0.vpDrones, FLPVShadedWar.VP_HOUR, var1);
         put(var0.weed, WeedOrders.PAID, var1);
         FLPVUgonkaTurnIn.importHour(var0.ugonka);
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("[FLPV] hour caps not read: {}", var6.toString());
      }
   }

   private static void copy(Map<UUID, long[]> var0, Map<String, long[]> var1, long var2) {
      var0.forEach((var3, var4) -> {
         if (var4 != null) {
            synchronized (var4) {
               if (var2 - var4[0] < 3600000L) {
                  var1.put(var3.toString(), (long[])var4.clone());
               }
            }
         }
      });
   }

   private static void put(Map<String, long[]> var0, Map<UUID, long[]> var1, long var2) {
      if (var0 != null) {
         var0.forEach(
            (var3, var4) -> {
               if (var4 != null && var4.length >= 2 && var2 - var4[0] < 3600000L && var4[0] <= var2) {
                  try {
                     var1.merge(
                        UUID.fromString(var3),
                        (long[])var4.clone(),
                        (var0xx, var1x) -> var0xx[1] >= var1x[1] ? var0xx : var1x
                     );
                  } catch (IllegalArgumentException var6) {
                  }
               }
            }
         );
      }
   }

   public static final class Saved {
      public Map<String, long[]> machines = new HashMap<>();
      public Map<String, long[]> mine = new HashMap<>();
      public Map<String, long[]> warehouse = new HashMap<>();
      public Map<String, long[]> unitHits = new HashMap<>();
      public Map<String, long[]> vpDrones = new HashMap<>();
      public Map<String, long[]> weed = new HashMap<>();
      public Map<String, long[][]> ugonka = new HashMap<>();
   }
}
