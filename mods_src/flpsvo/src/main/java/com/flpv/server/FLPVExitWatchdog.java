package com.flpv.server;

import com.flpv.FLPV;
import java.util.Map.Entry;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;

public final class FLPVExitWatchdog {
   public static final long GRACE_MS = 15000L;

   private FLPVExitWatchdog() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void stopped(ServerStoppedEvent var0) {
      if (FMLEnvironment.dist.isDedicatedServer()) {
         Thread var1 = new Thread(FLPVExitWatchdog::watch, "FLPV-exit-watchdog");
         var1.setDaemon(true);
         var1.start();
      }
   }

   private static void watch() {
      try {
         Thread.sleep(15000L);
      } catch (InterruptedException var6) {
         return;
      }

      StringBuilder var0 = new StringBuilder();

      for (Entry var2 : Thread.getAllStackTraces().entrySet()) {
         Thread var3 = (Thread)var2.getKey();
         if (!var3.isDaemon() && var3.isAlive() && var3 != Thread.currentThread() && !"DestroyJavaVM".equals(var3.getName())) {
            var0.append("\n  ").append(var3.getName()).append(" (").append(var3.getState()).append(')');
            StackTraceElement[] var4 = (StackTraceElement[])var2.getValue();

            for (int var5 = 0; var5 < Math.min(6, var4.length); var5++) {
               var0.append("\n      at ").append(var4[var5]);
            }
         }
      }

      FLPV.LOGGER
         .error(
            "[FLPV] The server stopped {} s ago but the process is still alive; these non-daemon threads hold it:{}\n[FLPV] Ending the process so that the panel can start the server again.",
            15L,
            var0.length() == 0 ? " (none: a shutdown hook hangs)" : var0
         );
      LogManager.shutdown();
      Runtime.getRuntime().halt(1);
   }
}
