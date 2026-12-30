package com.flpv.server.perf;

import com.flpv.FLPV;
import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HeapRoom {
   private static final String FREE = "75";
   private static final String KEEP = "100";
   private static final long BESIDE = 3221225472L;

   private HeapRoom() {
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      if (var0.getServer() instanceof DedicatedServer && "true".equals(System.getProperty("flpv.heapRoom"))) {
         try {
            HotSpotDiagnosticMXBean var1 = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
            if (var1 == null || !"true".equals(var1.getVMOption("UseG1GC").getValue())) {
               return;
            }

            int var2 = Integer.parseInt(var1.getVMOption("MinHeapFreeRatio").getValue());
            int var3 = Integer.parseInt(var1.getVMOption("MaxHeapFreeRatio").getValue());
            if (var2 >= 40 && var3 >= 70) {
               return;
            }

            long var4 = Runtime.getRuntime().maxMemory();
            long var6 = ((OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean()).getTotalMemorySize();
            if (var4 < 4294967296L || var6 < var4 + 3221225472L) {
               FLPV.LOGGER
                  .info("[FLPV] memory: the heap stays cut to {}-{} % free, {} MB of {} MB are its limit", new Object[]{var2, var3, var4 >> 20, var6 >> 20});
               return;
            }

            var1.setVMOption("MaxHeapFreeRatio", "100");
            var1.setVMOption("MinHeapFreeRatio", "75");
            FLPV.LOGGER.info("[FLPV] memory: the heap may use its {} MB (was cut to {}-{} % free)", new Object[]{var4 >> 20, var2, var3});
         } catch (Throwable var8) {
            FLPV.LOGGER.warn("[FLPV] memory: the free share could not be changed: {}", var8.toString());
         }
      }
   }
}
