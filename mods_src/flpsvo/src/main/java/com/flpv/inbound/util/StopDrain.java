package com.flpv.inbound.util;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.strike.StrikeWorld;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.server.ServerStoppingEvent;

public final class StopDrain {
   public static final long LIMIT_NANOS = 30000000000L;
   private static final long REPORT_NANOS = 5000000000L;

   private StopDrain() {
   }

   public static void onServerStopping(ServerStoppingEvent var0) {
      MinecraftServer var1 = var0.getServer();
      if (var1.isSameThread() && !drain(var1.getAllLevels(), System.nanoTime() + 30000000000L)) {
         StringBuilder var2 = new StringBuilder();

         for (ServerLevel var4 : var1.getAllLevels()) {
            int var5 = inFlight(var4);
            if (var5 > 0) {
               var2.append(' ').append(var4.dimension().location()).append(" — ").append(var5);
            }
         }

         Inbound.LOG
            .warn("Shutdown: Inbound chunk generation not finished within {} s, holders busy:{} — exit will probably hang at \"Saving worlds\"", 30L, var2);
      }
   }

   public static boolean drain(Iterable<ServerLevel> var0, long var1) {
      long var3 = System.nanoTime() + 5000000000L;

      while (true) {
         boolean var5 = false;

         for (ServerLevel var7 : var0) {
            ServerChunkCache var8 = var7.getChunkSource();
            if (inFlight(var7) != 0) {
               var8.runDistanceManagerUpdates();

               while (inFlight(var7) > 0 && var8.pollTask()) {
                  if (System.nanoTime() > var1) {
                     return false;
                  }
               }

               if (inFlight(var7) > 0) {
                  var5 = true;
               }
            }
         }

         if (!var5) {
            return true;
         }

         long var11 = System.nanoTime();
         if (var11 > var1) {
            return false;
         }

         if (var11 >= var3) {
            var3 = var11 + 5000000000L;
            int var12 = 0;

            for (ServerLevel var10 : var0) {
               var12 += inFlight(var10);
            }

            Inbound.LOG.info("Shutdown: waiting for Inbound chunk generation started before exit (holders busy {})", var12);
         }

         LockSupport.parkNanos(1000000L);
      }
   }

   public static int inFlight(ServerLevel var0) {
      return ModAttachments.has(var0, ModAttachments.STRIKE_WORLD) ? StrikeWorld.get(var0).areas().inFlight(var0) : 0;
   }
}
