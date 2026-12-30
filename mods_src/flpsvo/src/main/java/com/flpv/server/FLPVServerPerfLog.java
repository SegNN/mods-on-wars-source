package com.flpv.server;

import com.flpv.FLPV;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVServerPerfLog {
   private static final long SPIKE_NS = 150000000L;
   private static final long WINDOW_NS = 300000000000L;
   private static long tickStart;
   private static long windowStart;
   private static long sum;
   private static long worst;
   private static long lastSpikeLog;
   private static int ticks;
   private static int spikes;

   private FLPVServerPerfLog() {
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      long var1 = System.nanoTime();
      if (var0.phase == Phase.START) {
         tickStart = var1;
         if (windowStart == 0L) {
            windowStart = var1;
         }
      } else if (tickStart != 0L) {
         long var3 = var1 - tickStart;
         ticks++;
         sum += var3;
         if (var3 > worst) {
            worst = var3;
         }

         MinecraftServer var5 = var0.getServer();
         if (var3 > 150000000L) {
            spikes++;
            if (var1 - lastSpikeLog > 2000000000L) {
               lastSpikeLog = var1;
               FLPV.LOGGER.warn("[FP-PERF] server tick {} ms | players {}", var3 / 1000000L, var5.getPlayerCount());
            }
         }

         if (var1 - windowStart >= 300000000000L) {
            FLPV.LOGGER
               .info(
                  "[FP-PERF] server 5min: mspt avg {} | worst {} ms | ticks >150ms {} | {}",
                  new Object[]{String.format(Locale.ROOT, "%.1f", sum / 1000000.0 / Math.max(1, ticks)), worst / 1000000L, spikes, context(var5)}
               );
            windowStart = var1;
            sum = 0L;
            worst = 0L;
            ticks = 0;
            spikes = 0;
         }
      }
   }

   private static String context(MinecraftServer var0) {
      StringBuilder var1 = new StringBuilder(160);

      try {
         Runtime var2 = Runtime.getRuntime();
         var1.append("players ").append(var0.getPlayerCount());
         var1.append(" | mem ").append(var2.totalMemory() - var2.freeMemory() >> 20).append('/').append(var2.maxMemory() >> 20).append(" MB");

         for (ServerLevel var4 : var0.getAllLevels()) {
            int var5 = 0;

            for (Entity var7 : var4.getAllEntities()) {
               var5++;
            }

            var1.append(" | ")
               .append(var4.dimension().location().getPath())
               .append(": entities ")
               .append(var5)
               .append(", chunks ")
               .append(var4.getChunkSource().getLoadedChunksCount());
         }
      } catch (Throwable var8) {
         var1.append(" | ?").append(var8.getClass().getSimpleName());
      }

      return var1.toString();
   }
}
