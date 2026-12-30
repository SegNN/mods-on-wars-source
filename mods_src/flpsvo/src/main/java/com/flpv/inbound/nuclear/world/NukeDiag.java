package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.thread.ProcessorMailbox;
import net.minecraft.world.level.chunk.storage.ChunkScanAccess;
import net.minecraft.world.level.chunk.storage.IOWorker;

public final class NukeDiag {
   public static final boolean ON = Boolean.getBoolean("inbound.nukeDiag");
   private static final long[] WAITS = new long[NukeDiag.Wait.values().length];
   private static final AtomicLong READS = new AtomicLong();
   private static final AtomicLong READ_NANOS = new AtomicLong();
   private static final AtomicLong READ_MAX = new AtomicLong();
   private static final AtomicLong READS_IN_FLIGHT = new AtomicLong();
   private static final long LONG_TICK_MS = 250L;
   private static volatile long tickStart;
   private static final List<StackTraceElement[]> samples = new ArrayList<>();
   private static volatile Thread sampler;

   private NukeDiag() {
   }

   static void waited(NukeDiag.Wait var0) {
      if (ON) {
         WAITS[var0.ordinal()]++;
      }
   }

   static long readStart() {
      if (!ON) {
         return 0L;
      } else {
         READS_IN_FLIGHT.incrementAndGet();
         return System.nanoTime();
      }
   }

   static void readDone(long var0) {
      if (ON) {
         long var2 = System.nanoTime() - var0;
         READS_IN_FLIGHT.decrementAndGet();
         READS.incrementAndGet();
         READ_NANOS.addAndGet(var2);
         READ_MAX.accumulateAndGet(var2, Math::max);
      }
   }

   static String takeWaits() {
      StringBuilder var0 = new StringBuilder();

      for (NukeDiag.Wait var4 : NukeDiag.Wait.values()) {
         if (WAITS[var4.ordinal()] != 0L) {
            if (!var0.isEmpty()) {
               var0.append(", ");
            }

            var0.append(var4.text).append(' ').append(WAITS[var4.ordinal()]);
         }
      }

      Arrays.fill(WAITS, 0L);
      long var7 = READS.getAndSet(0L);
      long var8 = READ_NANOS.getAndSet(0L);
      long var5 = READ_MAX.getAndSet(0L);
      return (var0.isEmpty() ? "none" : var0)
         + "; disk reads (windows and far rings) "
         + var7
         + " (avg "
         + (var7 == 0L ? 0L : var8 / var7 / 1000000L)
         + " ms, longest "
         + var5 / 1000000L
         + " ms, in flight "
         + READS_IN_FLIGHT.get()
         + ", background pool tasks "
         + RuinWorkers.inFlight()
         + " of "
         + RuinWorkers.capacity()
         + ")";
   }

   public static String io(ServerLevel var0) {
      String var1;
      try {
         ChunkScanAccess var2 = var0.getChunkSource().chunkMap.chunkScanner();
         Class<IOWorker> var3 = IOWorker.class;
         Field var4 = var3.getDeclaredField("pendingWrites");
         Field var5 = var3.getDeclaredField("mailbox");
         var4.setAccessible(true);
         var5.setAccessible(true);
         var1 = "writes pending " + ((Map)var4.get(var2)).size() + ", mailbox tasks " + ((ProcessorMailbox)var5.get(var2)).size();
      } catch (ReflectiveOperationException | RuntimeException var6) {
         var1 = "queue unreadable (" + var6 + ")";
      }

      Runtime var7 = Runtime.getRuntime();
      return var1
         + "; mod reads in flight "
         + READS_IN_FLIGHT.get()
         + "; heap "
         + (var7.totalMemory() - var7.freeMemory() >> 20)
         + " of "
         + (var7.maxMemory() >> 20)
         + " MB";
   }

   public static void onTickPre(ServerTickEvent.Pre var0) {
      if (ON) {
         if (sampler == null) {
            startSampler(var0.getServer());
         }

         tickStart = System.nanoTime();
      }
   }

   public static void onTickPost(ServerTickEvent.Post var0) {
      if (ON) {
         long var1 = tickStart;
         tickStart = 0L;
         long var3 = (System.nanoTime() - var1) / 1000000L;
         ArrayList<StackTraceElement[]> var5;
         synchronized (samples) {
            var5 = new ArrayList<>(samples);
            samples.clear();
         }

         if (var1 != 0L && var3 >= 250L) {
            HashMap<String, Integer> var13 = new HashMap<>();
            HashMap<String, StackTraceElement[]> var7 = new HashMap<>();

            for (StackTraceElement[] var9 : var5) {
               StringBuilder var10 = new StringBuilder();

               for (int var11 = 0; var11 < Math.min(12, var9.length); var11++) {
                  var10.append(var9[var11]).append('|');
               }

               var13.merge(var10.toString(), 1, Integer::sum);
               var7.putIfAbsent(var10.toString(), var9);
            }

            StringBuilder var14 = new StringBuilder();
            var13.entrySet().stream().sorted((var0x, var1x) -> (Integer)var1x.getValue() - (Integer)var0x.getValue()).limit(3L).forEach(var2 -> {
               var14.append("\n  samples ").append(var2.getValue()).append(':');
               StackTraceElement[] var3x = (StackTraceElement[])var7.get(var2.getKey());

               for (int var4 = 0; var4 < Math.min(45, var3x.length); var4++) {
                  var14.append("\n    at ").append(var3x[var4]);
               }
            });
            Inbound.LOG.info("DIAG long tick {} ms, stack samples {}:{}", new Object[]{var3, var5.size(), var14});
         }
      }
   }

   private static synchronized void startSampler(MinecraftServer var0) {
      if (sampler == null) {
         Thread var1 = var0.getRunningThread();
         sampler = new Thread(() -> {
            try {
               loop(var0, var1);
            } finally {
               sampler = null;
            }
         }, "inbound-nuke-diag");
         sampler.setDaemon(true);
         sampler.start();
      }
   }

   private static void loop(MinecraftServer var0, Thread var1) {
      while (var0.isRunning()) {
         try {
            Thread.sleep(20L);
         } catch (InterruptedException var8) {
            return;
         }

         long var2 = tickStart;
         if (var2 != 0L && System.nanoTime() - var2 >= 100000000L) {
            StackTraceElement[] var4 = var1.getStackTrace();
            synchronized (samples) {
               if (samples.size() < 500) {
                  samples.add(var4);
               }
            }
         }
      }
   }

   static enum Wait {
      BELOW_FULL("chunk itself below full load"),
      SERVER_PLAN("server-thread plan waits for the REACH window"),
      PLAN_R1("finished plan waits for neighbours r1"),
      PLAN_R2("finished plan waits for neighbours r2"),
      WINDOW("window being read from disk"),
      ADMIT("background pool full"),
      BACKGROUND("plan building in the background"),
      SUBMIT("snapshots not submitted"),
      AGAIN("another unit (fracture/stale)");

      final String text;

      private Wait(String var3) {
         this.text = var3;
      }
   }
}
