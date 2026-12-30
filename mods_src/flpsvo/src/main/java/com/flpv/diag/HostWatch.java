package com.flpv.diag;

import com.flpv.FLPV;
import com.flpv.server.AutosaveSpread;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HostWatch {
   private static final long LOW_MB = Long.getLong("flpv.hostLowMb", 3072L);
   private static final long EVERY_MS = 5000L;
   private static final long SAVE_MS = 300000L;
   private static volatile Thread watch;

   private HostWatch() {
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      MinecraftServer var1 = var0.getServer();
      if (LOW_MB > 0L && var1.isDedicatedServer() && DiagHost.read() != null) {
         Thread var2 = new Thread(() -> look(var1), "flpv-host-watch");
         var2.setDaemon(true);
         watch = var2;
         var2.start();
      }
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      Thread var1 = watch;
      watch = null;
      if (var1 != null) {
         var1.interrupt();
      }
   }

   private static void look(MinecraftServer var0) {
      long var1 = 0L;
      long var3 = -1L;

      while (watch == Thread.currentThread()) {
         try {
            Thread.sleep(5000L);
         } catch (InterruptedException var8) {
            return;
         }

         DiagHost var5 = DiagHost.read();
         if (var5 != null) {
            long var6 = System.nanoTime() / 1000000L;
            if (var3 >= 0L && var5.kills() > var3) {
               FLPV.LOGGER
                  .warn(
                     "[FLPV] the machine of the hosting is out of memory: its system has killed {} more of the programs on it ({} since it was started)",
                     var5.kills() - var3,
                     var5.kills()
                  );
            }

            var3 = var5.kills();
            if (var5.freeMb() <= LOW_MB && var5.swapFreeMb() * 50L <= var5.swapMb() && (var1 == 0L || var6 - var1 >= 300000L)) {
               var1 = var6;
               FLPV.LOGGER
                  .warn(
                     "[FLPV] the machine of the hosting has {} of {} MB free, {} of {} MB of its swap, we hold {} MB: it may kill the server, everything is saved now",
                     new Object[]{var5.freeMb(), var5.totalMb(), var5.swapFreeMb(), var5.swapMb(), var5.ownMb()}
                  );
               var0.execute(() -> AutosaveSpread.now(var0));
            }
         }
      }
   }
}
