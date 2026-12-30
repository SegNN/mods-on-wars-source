package com.flpv.inbound.work;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;

public final class StallWatch {
   static final long STALL_MS = 2000L;
   private static final long SAMPLE_MS = 500L;
   private static final int MAX_SAMPLES = 120;
   private static volatile long progress;
   private static volatile long lastGap;
   private static volatile boolean inTick;
   private static volatile Thread watcher;
   private static volatile int reported;

   private StallWatch() {
   }

   public static void onTickPre(ServerTickEvent.Pre var0) {
      mark();
      inTick = true;
      if (watcher == null) {
         start(var0.getServer());
      }
   }

   public static void onTickPost(ServerTickEvent.Post var0) {
      mark();
      inTick = false;
   }

   private static void mark() {
      long var0 = System.nanoTime();
      long var2 = var0 - progress;
      if (var2 > 2000000000L) {
         lastGap = var2;
      }

      progress = var0;
   }

   public static int reported() {
      return reported;
   }

   private static synchronized void start(MinecraftServer var0) {
      if (watcher == null) {
         Thread var1 = var0.getRunningThread();
         Thread var2 = new Thread(() -> {
            try {
               watch(var0, var1);
            } finally {
               watcher = null;
            }
         }, "inbound-stall-watch");
         var2.setDaemon(true);
         watcher = var2;
         var2.start();
      }
   }

   private static void watch(MinecraftServer var0, Thread var1) {
      ArrayList var2 = new ArrayList();
      long var3 = 0L;
      long var5 = 0L;
      boolean var7 = false;

      while (var0.isRunning()) {
         try {
            Thread.sleep(500L);
         } catch (InterruptedException var12) {
            return;
         }

         long var8 = progress;
         if (var3 != 0L && var8 != var3) {
            long var10 = lastGap;
            lastGap = 0L;
            report(var10 > 0L ? var10 : var8 - var3, var7, var2);
            var2.clear();
            var3 = 0L;
         }

         if (var8 != var5 && System.nanoTime() - var8 >= 2000000000L) {
            if (var3 == 0L) {
               var3 = var8;
               var7 = inTick;
            }

            if (var2.size() < 120) {
               var2.add(var1.getStackTrace());
            }
         }
      }
   }

   private static void report(long var0, boolean var2, List<StackTraceElement[]> var3) {
      LinkedHashMap<String, Integer> var4 = new LinkedHashMap<>();
      LinkedHashMap<String, StackTraceElement[]> var5 = new LinkedHashMap<>();

      for (StackTraceElement[] var7 : var3) {
         StringBuilder var8 = new StringBuilder();

         for (int var9 = 0; var9 < Math.min(12, var7.length); var9++) {
            var8.append(var7[var9]).append('|');
         }

         var4.merge(var8.toString(), 1, Integer::sum);
         var5.putIfAbsent(var8.toString(), var7);
      }

      StringBuilder var10 = new StringBuilder();
      var4.entrySet().stream().sorted((var0x, var1) -> var1.getValue() - var0x.getValue()).limit(3L).forEach(var2x -> {
         var10.append("\n  samples ").append(var2x.getValue()).append(':');
         StackTraceElement[] var3x = var5.get(var2x.getKey());

         for (int var4x = 0; var4x < Math.min(40, var3x.length); var4x++) {
            var10.append("\n    at ").append(var3x[var4x]);
         }
      });
      reported++;
      Inbound.LOG
         .warn(
            "Server thread stalled for {} s {}, stack samples {}:{}",
            new Object[]{String.format(Locale.ROOT, "%.1f", var0 / 1.0E9), var2 ? "in a tick" : "between ticks", var3.size(), var10}
         );
   }
}
