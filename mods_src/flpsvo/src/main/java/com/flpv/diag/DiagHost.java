package com.flpv.diag;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

record DiagHost(long totalMb, long freeMb, long swapMb, long swapFreeMb, long ownMb, long ownSwapMb, long faults, long heldMs, long stallMs, long kills) {
   static String root = "";

   static DiagHost read() {
      try {
         long[] var0 = lines("/proc/meminfo", "MemTotal:", "MemAvailable:", "SwapTotal:", "SwapFree:");
         if (var0 != null && var0[0] > 0L) {
            long[] var1 = lines("/proc/self/status", "VmRSS:", "VmSwap:");
            long[] var2 = lines("/sys/fs/cgroup/cpu.stat", "throttled_usec");
            long[] var3 = lines("/proc/vmstat", "oom_kill ");
            return new DiagHost(
               var0[0] >> 10,
               var0[1] >> 10,
               var0[2] >> 10,
               var0[3] >> 10,
               var1 == null ? 0L : var1[0] >> 10,
               var1 == null ? 0L : var1[1] >> 10,
               returned(),
               var2 == null ? 0L : var2[0] / 1000L,
               waited(),
               var3 == null ? 0L : var3[0]
            );
         } else {
            return null;
         }
      } catch (Throwable var4) {
         return null;
      }
   }

   private static long[] lines(String var0, String... var1) throws Exception {
      List<String> var2 = file(var0);
      if (var2 == null) {
         return null;
      } else {
         long[] var3 = new long[var1.length];

         for (String var5 : var2) {
            for (int var6 = 0; var6 < var1.length; var6++) {
               if (var5.startsWith(var1[var6])) {
                  var3[var6] = number(var5, var1[var6].length());
               }
            }
         }

         return var3;
      }
   }

   private static List<String> file(String var0) throws Exception {
      Path var1 = Path.of(root + var0);
      return Files.isReadable(var1) ? Files.readAllLines(var1, StandardCharsets.ISO_8859_1) : null;
   }

   private static long number(String var0, int var1) {
      int var2 = var1;

      while (var2 < var0.length() && !Character.isDigit(var0.charAt(var2))) {
         var2++;
      }

      int var3 = var2;

      while (var3 < var0.length() && Character.isDigit(var0.charAt(var3))) {
         var3++;
      }

      return var2 == var3 ? 0L : Long.parseLong(var0.substring(var2, var3));
   }

   private static long returned() throws Exception {
      List<String> var0 = file("/proc/self/stat");
      if (var0 != null && !var0.isEmpty()) {
         String[] var1 = ((String)var0.get(0)).substring(((String)var0.get(0)).lastIndexOf(41) + 2).split(" ");
         return var1.length > 9 ? Long.parseLong(var1[9]) : 0L;
      } else {
         return 0L;
      }
   }

   private static long waited() throws Exception {
      List<String> var0 = file("/proc/pressure/memory");
      if (var0 != null) {
         for (String var2 : var0) {
            if (var2.startsWith("full") && var2.contains("total=")) {
               return number(var2, var2.indexOf("total=")) / 1000L;
            }
         }
      }

      return 0L;
   }

   boolean out() {
      return this.swapMb > 0L && this.swapFreeMb * 20L < this.swapMb || this.freeMb * 50L < this.totalMb;
   }

   String text() {
      return String.format(
         Locale.ROOT,
         "свободно памяти %.1f из %.1f ГБ, swap занят %.1f из %.1f ГБ, у нас %.1f ГБ и ещё %.1f ГБ в swap, за память система уже убила процессов: %d",
         this.freeMb / 1024.0,
         this.totalMb / 1024.0,
         (this.swapMb - this.swapFreeMb) / 1024.0,
         this.swapMb / 1024.0,
         this.ownMb / 1024.0,
         this.ownSwapMb / 1024.0,
         this.kills
      );
   }

   String since(DiagHost var1) {
      return var1 == null
         ? ""
         : String.format(
            Locale.ROOT,
            "; за это время: с диска возвращено страниц %d, вся машина ждала память %.1f с, процессор придержан на %.1f с",
            this.faults - var1.faults,
            (this.stallMs - var1.stallMs) / 1000.0,
            (this.heldMs - var1.heldMs) / 1000.0
         );
   }
}
