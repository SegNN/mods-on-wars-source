package com.flpv.diag;

import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

final class DiagThreads {
   private DiagThreads() {
   }

   static DiagThreads.Shot shot() {
      ThreadMXBean var0 = ManagementFactory.getThreadMXBean();
      HashMap var1 = new HashMap();
      if (var0.isThreadCpuTimeSupported()) {
         for (long var5 : var0.getAllThreadIds()) {
            long var7 = var0.getThreadCpuTime(var5);
            if (var7 >= 0L) {
               var1.put(var5, var7);
            }
         }
      }

      return new DiagThreads.Shot(System.nanoTime(), processNs(), var1);
   }

   static DiagThreads.Shot sinceStart() {
      return new DiagThreads.Shot(System.nanoTime() - ManagementFactory.getRuntimeMXBean().getUptime() * 1000000L, 0L, Map.of());
   }

   static long processNs() {
      return ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean var0 ? var0.getProcessCpuTime() : -1L;
   }

   private static Thread[] all() {
      ThreadGroup var0 = Thread.currentThread().getThreadGroup();

      while (var0.getParent() != null) {
         var0 = var0.getParent();
      }

      Thread[] var1 = new Thread[var0.activeCount() * 2 + 32];
      int var2 = var0.enumerate(var1, true);
      return Arrays.copyOf(var1, var2);
   }

   static String group(String var0) {
      return var0.replaceAll("\\d+", "#");
   }

   static void write(StringBuilder var0, DiagThreads.Shot var1, Thread var2, int var3) throws InterruptedException {
      DiagThreads.Shot var4 = shot();
      double var5 = Math.max(1L, var4.at - var1.at);
      HashMap<Long, Thread> var7 = new HashMap<>();

      for (Thread var11 : all()) {
         var7.put(var11.getId(), var11);
      }

      HashMap<String, DiagThreads.Row> var21 = new HashMap<>();
      long var22 = 0L;
      long var23 = 0L;

      for (Entry<Long, Long> var14 : var4.cpu.entrySet()) {
         Thread var15 = var7.get(var14.getKey());
         DiagThreads.Row var16 = var21.computeIfAbsent(var15 == null ? "?" : group(var15.getName()), var0x -> new DiagThreads.Row());
         long var17 = var14.getValue() - var1.cpu.getOrDefault(var14.getKey(), 0L);
         var16.n++;
         var16.all = var16.all + (Long)var14.getValue();
         var16.window += var17;
         var22 += var14.getValue();
         var23 += var17;
         if (var15 != null && (var16.busiest == null || var17 > var16.most)) {
            var16.busiest = var15;
            var16.most = var17;
         }
      }

      var0.append(String.format(Locale.ROOT, "Потоков %d. Окно измерения %.1f с. 100%% = одно ядро целиком.\n", var4.cpu.size(), var5 / 1.0E9));
      if (var1.process >= 0L && var4.process >= 0L) {
         var0.append(
            String.format(
               Locale.ROOT,
               "Весь процесс в окне %.0f%%, из них GC и компилятор Java (не видны как потоки) %.0f%%; за всё время процессор %.0f с.\n",
               100.0 * (var4.process - var1.process) / var5,
               Math.max(0.0, 100.0 * (var4.process - var1.process - var23) / var5),
               var4.process / 1.0E9
            )
         );
      }

      var0.append("  в окне | за всё время, с | потоков | имя (цифры заменены на #)\n");
      ArrayList<Entry<String, DiagThreads.Row>> var24 = new ArrayList<>(var21.entrySet());
      var24.sort(
         (var0x, var1x) -> Long.compare(
            var1x.getValue().window != var0x.getValue().window
               ? var1x.getValue().window
               : var1x.getValue().all,
            var0x.getValue().window != var1x.getValue().window
               ? var0x.getValue().window
               : var1x.getValue().all
         )
      );

      for (int var25 = 0; var25 < Math.min(45, var24.size()); var25++) {
         DiagThreads.Row var27 = var24.get(var25).getValue();
         var0.append(
            String.format(
               Locale.ROOT, "%7.1f%% | %15.1f | %7d | %s\n", 100.0 * var27.window / var5, var27.all / 1.0E9, var27.n, var24.get(var25).getKey()
            )
         );
      }

      if (var3 > 0) {
         ArrayList<Thread> var26 = new ArrayList<>();

         for (Entry<String, DiagThreads.Row> var30 : var24) {
            Thread var33 = var30.getValue().busiest;
            if (var26.size() < 8
               && var33 != null
               && var33 != var2
               && var33 != Thread.currentThread()
               && !(var30.getValue().window * 200L < var5)) {
               var26.add(var33);
            }
         }

         HashMap<Thread, DiagProfile> var29 = new HashMap<>();

         for (int var31 = 0; var31 < var3; var31++) {
            for (Thread var18 : var26) {
               StackTraceElement[] var19 = var18.getStackTrace();
               DiagProfile var20 = var29.computeIfAbsent(var18, var0x -> new DiagProfile("", 3000));
               if (var19.length != 0 && !DiagProfile.parked(var19[0])) {
                  var20.add(var19, null);
               } else {
                  var20.idleSample();
               }
            }

            Thread.sleep(31L);
         }

         if (!var26.isEmpty()) {
            var0.append("\n-- Чем заняты самые нагруженные из них (").append(var3).append(" снимков; ожидание сети выглядит как работа)\n");
         }

         for (Thread var35 : var26) {
            DiagProfile var36 = (DiagProfile)var29.get(var35);
            if (var36 != null && var36.busy() != 0) {
               var0.append(var35.getName())
                  .append(": в работе ")
                  .append(DiagProfile.pct(var36.busy(), var36.taken()))
                  .append(" снимков | моды: ")
                  .append(String.join(", ", var36.topOwners(4)))
                  .append(" | ")
                  .append(var36.tops(6))
                  .append('\n');
            }
         }
      }
   }

   private static final class Row {
      int n;
      long all;
      long window;
      Thread busiest;
      long most;
   }

   record Shot(long at, long process, Map<Long, Long> cpu) {
   }
}
