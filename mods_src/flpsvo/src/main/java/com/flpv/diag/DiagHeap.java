package com.flpv.diag;

import java.lang.management.ManagementFactory;
import java.util.HashMap;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.management.ObjectName;

final class DiagHeap {
   private static final Pattern ROW = Pattern.compile("\\s*\\d+:\\s+(\\d+)\\s+(\\d+)\\s+(\\S+).*");
   private static final int ROWS = 110;
   private static final int GROUPS = 40;

   private DiagHeap() {
   }

   static void write(StringBuilder var0) throws Exception {
      long var1 = System.nanoTime();
      String var3 = (String)ManagementFactory.getPlatformMBeanServer()
         .invoke(
            new ObjectName("com.sun.management:type=DiagnosticCommand"),
            "gcClassHistogram",
            new Object[]{new String[0]},
            new String[]{String[].class.getName()}
         );
      var0.append(String.format(Locale.ROOT, "Живые объекты после уборки; подсчёт остановил сервер на %.1f с.\n", (System.nanoTime() - var1) / 1.0E9));
      HashMap<String, long[]> var4 = new HashMap<>();
      StringBuilder var5 = new StringBuilder();
      long var6 = 0L;
      int var8 = 0;

      for (String var12 : var3.split("\n")) {
         Matcher var13 = ROW.matcher(var12);
         if (var13.matches()) {
            long var14 = Long.parseLong(var13.group(1));
            long var16 = Long.parseLong(var13.group(2));
            String var18 = var13.group(3);
            var6 += var16;
            long[] var19 = var4.computeIfAbsent(group(var18), var0x -> new long[2]);
            var19[0] += var14;
            var19[1] += var16;
            if (var8++ < 110) {
               var5.append(String.format(Locale.ROOT, "%9.1f МБ %10d  %s\n", var16 / 1048576.0, var14, var18));
            }
         }
      }

      var0.append(String.format(Locale.ROOT, "Всего %.0f МБ. По пакетам (массивы и строки отдельно):\n", var6 / 1048576.0));
      var4.entrySet()
         .stream()
         .sorted((var0x, var1x) -> Long.compare(((long[])var1x.getValue())[1], ((long[])var0x.getValue())[1]))
         .limit(40L)
         .forEach(
            var1x -> var0.append(
               String.format(Locale.ROOT, "%9.1f МБ %10d  %s\n", ((long[])var1x.getValue())[1] / 1048576.0, ((long[])var1x.getValue())[0], var1x.getKey())
            )
         );
      var0.append("\n-- По классам\n").append((CharSequence)var5);
   }

   static String group(String var0) {
      if (var0.startsWith("[")) {
         return var0.startsWith("[L") ? "массивы ссылок" : "массив " + var0;
      } else {
         int var1 = -1;

         for (int var2 = 0; var2 < 3; var2++) {
            int var3 = var0.indexOf(46, var1 + 1);
            if (var3 < 0) {
               break;
            }

            var1 = var3;
         }

         return var1 < 0 ? var0 : var0.substring(0, var1);
      }
   }
}
