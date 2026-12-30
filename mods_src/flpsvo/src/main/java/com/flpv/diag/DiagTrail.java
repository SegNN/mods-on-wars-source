package com.flpv.diag;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;

final class DiagTrail {
   static final int STEPS = 10;
   static final int MAX_ACTIONS = 700;
   static final int MAX_SESSIONS = 1200;
   static final long LOST_MS = 30000L;
   static final long BACK_MS = 600000L;
   private final Map<UUID, DiagTrail.Session> online = new HashMap<>();
   private final ArrayDeque<DiagTrail.Session> past = new ArrayDeque<>();
   private final Map<String, DiagTrail.Count> actions = new HashMap<>();
   private final Map<String, Integer> reasons = new HashMap<>();
   private final Map<String, String> said = new LinkedHashMap<>();
   private long onlineMs;
   private int left;

   synchronized DiagTrail view() {
      DiagTrail var1 = new DiagTrail();

      for (DiagTrail.Session var3 : this.online.values()) {
         DiagTrail.Session var4 = new DiagTrail.Session(var3.id, var3.name, var3.in);
         var4.version = var3.version;

         for (DiagTrail.Step var6 : var3.steps) {
            DiagTrail.Step var7 = new DiagTrail.Step(var6.what, var6.at);
            var7.n = var6.n;
            var4.steps.addLast(var7);
         }

         var1.online.put(var3.id, var4);
      }

      var1.past.addAll(this.past);
      this.actions.forEach((var1x, var2) -> {
         DiagTrail.Count var3x = new DiagTrail.Count();
         var3x.done = var2.done;
         var3x.lost = var2.lost;
         var3x.back = var2.back;
         var3x.timeout = var2.timeout;
         var3x.crash = var2.crash;
         var1.actions.put(var1x, var3x);
      });
      var1.reasons.putAll(this.reasons);
      var1.onlineMs = this.onlineMs;
      var1.left = this.left;
      return var1;
   }

   synchronized void joined(UUID var1, String var2, long var3) {
      DiagTrail.Session var5 = new DiagTrail.Session(var1, var2, var3);
      DiagTrail.Session var6 = this.online.put(var1, var5);
      if (var6 != null) {
         this.close(var6, var3, "не закрыт");
      }

      Iterator var7 = this.past.descendingIterator();

      while (var7.hasNext()) {
         DiagTrail.Session var8 = (DiagTrail.Session)var7.next();
         if (var3 - var8.out > 600000L) {
            break;
         }

         if (var8.id.equals(var1)) {
            if (!var8.back) {
               var8.back = true;

               for (String var10 : var8.last) {
                  this.count(var10).back++;
               }
            }
            break;
         }
      }
   }

   synchronized void reason(String var1, String var2) {
      if (this.said.size() > 200) {
         this.said.clear();
      }

      this.said.put(var1, var2);
   }

   synchronized void leaves(UUID var1, String var2, long var3) {
      String var5 = this.said.remove(var2);
      DiagTrail.Session var6 = this.online.remove(var1);
      if (var6 != null) {
         this.close(var6, var3, var5 == null ? "без причины в логе" : var5);
      }
   }

   private void close(DiagTrail.Session var1, long var2, String var4) {
      var1.out = var2;
      var1.reason = var4.length() > 120 ? var4.substring(0, 120) : var4;
      this.onlineMs = this.onlineMs + (var2 - var1.in);
      this.left++;
      this.reasons.merge(var1.reason, 1, Integer::sum);
      HashSet<String> var5 = new HashSet<>();

      for (DiagTrail.Step var7 : var1.steps) {
         if (var2 - var7.at <= 30000L) {
            var5.add(var7.what);
         }
      }

      if (var5.isEmpty()) {
         var5.add("ничего за 30 с");
      }

      var1.last = var5;
      boolean var10 = var4.toLowerCase(Locale.ROOT).contains("timed out");

      for (String var8 : var5) {
         DiagTrail.Count var9 = this.count(var8);
         var9.lost++;
         if (var10) {
            var9.timeout++;
         }
      }

      this.past.addLast(var1);

      while (this.past.size() > 1200) {
         this.past.pollFirst();
      }
   }

   synchronized void act(UUID var1, String var2, long var3) {
      DiagTrail.Session var5 = this.online.get(var1);
      if (var5 != null && var2 != null) {
         Iterator var6 = var5.steps.iterator();

         while (var6.hasNext()) {
            DiagTrail.Step var7 = (DiagTrail.Step)var6.next();
            if (var7.what.equals(var2)) {
               if (var3 - var7.at > 3000L) {
                  this.count(var2).done++;
               }

               var7.at = var3;
               var7.n++;
               if (var7 != var5.steps.peekLast()) {
                  var6.remove();
                  var5.steps.addLast(var7);
               }

               return;
            }
         }

         var5.steps.addLast(new DiagTrail.Step(var2, var3));

         while (var5.steps.size() > 10) {
            var5.steps.pollFirst();
         }

         this.count(var2).done++;
      }
   }

   synchronized void version(UUID var1, String var2) {
      DiagTrail.Session var3 = this.online.get(var1);
      if (var3 != null) {
         var3.version = var2;
      }
   }

   private DiagTrail.Count count(String var1) {
      DiagTrail.Count var2 = this.actions.get(var1);
      if (var2 == null) {
         if (this.actions.size() >= 700) {
            var1 = "прочие действия";
         }

         var2 = this.actions.computeIfAbsent(var1, var0 -> new DiagTrail.Count());
      }

      return var2;
   }

   synchronized String crashed(UUID var1, long var2) {
      Iterator var4 = this.past.descendingIterator();

      while (var4.hasNext()) {
         DiagTrail.Session var5 = (DiagTrail.Session)var4.next();
         if (var5.id.equals(var1) && var2 >= var5.in - 5000L && var2 <= var5.out + 60000L && var5.out - var2 <= 180000L) {
            if (!var5.crash) {
               var5.crash = true;

               for (String var7 : var5.last) {
                  this.count(var7).crash++;
               }
            }

            return steps(var5);
         }
      }

      return "";
   }

   private static String steps(DiagTrail.Session var0) {
      StringBuilder var1 = new StringBuilder();
      long var2 = var0.out == 0L ? System.currentTimeMillis() : var0.out;

      for (DiagTrail.Step var5 : var0.steps) {
         if (var1.length() > 0) {
            var1.append(" -> ");
         }

         var1.append(var5.what);
         if (var5.n > 1) {
            var1.append(" x").append(var5.n);
         }

         var1.append(" (-").append(Math.max(0L, (var2 - var5.at) / 1000L)).append(" с)");
      }

      return var1.toString();
   }

   synchronized int lost() {
      return this.left;
   }

   synchronized int[] totals() {
      int var1 = 0;
      int var2 = 0;
      int var3 = 0;

      for (DiagTrail.Session var5 : this.past) {
         if (var5.back) {
            var1++;
         }

         if (var5.crash) {
            var2++;
         }

         if (var5.reason.toLowerCase(Locale.ROOT).contains("timed out")) {
            var3++;
         }
      }

      return new int[]{this.left, var1, var3, var2};
   }

   synchronized List<String> suspects(int var1) {
      double var2 = this.chance();
      ArrayList<Entry<String, DiagTrail.Count>> var4 = new ArrayList<>(this.actions.entrySet());
      var4.removeIf(var2x -> {
         DiagTrail.Count var3 = var2x.getValue();
         return var3.done < 5 || var3.back + var3.timeout + var3.crash < 3 || (double)var3.lost / var3.done < Math.max(0.03, var2 * 4.0);
      });
      var4.sort((var0, var1x) -> Double.compare(rate(var1x.getValue()), rate(var0.getValue())));
      ArrayList<String> var5 = new ArrayList<>();

      for (int var6 = 0; var6 < Math.min(var1, var4.size()); var6++) {
         DiagTrail.Count var7 = var4.get(var6).getValue();
         var5.add(
            String.format(
               Locale.ROOT,
               "«%s»: %d раз, потеряно за 30 с %d (%.0f%%, случайно было бы %.1f%%), вернулись %d, таймаут %d, вылет подтверждён %d",
               var4.get(var6).getKey(),
               var7.done,
               var7.lost,
               100.0 * var7.lost / var7.done,
               var2 * 100.0,
               var7.back,
               var7.timeout,
               var7.crash
            )
         );
      }

      return var5;
   }

   private static double rate(DiagTrail.Count var0) {
      return (double)(var0.back + var0.timeout + var0.crash) / Math.max(1, var0.done);
   }

   private double chance() {
      long var1 = this.onlineMs;
      long var3 = System.currentTimeMillis();

      for (DiagTrail.Session var6 : this.online.values()) {
         var1 += var3 - var6.in;
      }

      return var1 <= 0L ? 0.0 : Math.min(1.0, this.left * 30000.0 / var1);
   }

   synchronized void write(StringBuilder var1, int var2) {
      int[] var3 = this.totals();
      var1.append(
         String.format(
            Locale.ROOT,
            "Выходов с запуска %d (в памяти %d последних): вернулись за 10 минут %d, таймаут %d, вылет подтверждён отчётом клиента %d. Случайный выход за любые 30 с: %.2f%%.\n",
            this.left,
            this.past.size(),
            var3[1],
            var3[2],
            var3[3],
            this.chance() * 100.0
         )
      );
      var1.append("\n-- Причины выхода (слова игры; «Disconnected» = и выход через меню, и вылет)\n");
      this.reasons
         .entrySet()
         .stream()
         .sorted((var0, var1x) -> var1x.getValue() - var0.getValue())
         .limit(40L)
         .forEach(var1x -> var1.append(String.format(Locale.ROOT, "%6d  %s\n", var1x.getValue(), var1x.getKey())));
      var1.append("\n-- Последнее действие -> сколько клиентов потеряно за 30 с\n   раз | потеряно  доля | вернулись таймаут вылет | действие\n");
      this.actions
         .entrySet()
         .stream()
         .sorted(
            (var0, var1x) -> {
               int var2x = Double.compare(
                  rate(var1x.getValue()) * Math.min(1.0, var1x.getValue().done / 5.0), rate(var0.getValue()) * Math.min(1.0, var0.getValue().done / 5.0)
               );
               return var2x != 0 ? var2x : var1x.getValue().lost - var0.getValue().lost;
            }
         )
         .limit(200L)
         .forEach(
            var1x -> {
               DiagTrail.Count var2x = var1x.getValue();
               var1.append(
                  String.format(
                     Locale.ROOT,
                     "%6d | %5d %6.1f%% | %5d %5d %5d | %s\n",
                     var2x.done,
                     var2x.lost,
                     var2x.done == 0 ? 0.0 : 100.0 * var2x.lost / var2x.done,
                     var2x.back,
                     var2x.timeout,
                     var2x.crash,
                     var1x.getKey()
                  )
               );
            }
         );
      var1.append("\n-- Последние ").append(var2).append(" выходов: когда, кто, сколько был, причина, последние действия\n");
      ArrayList var4 = new ArrayList<>(this.past);
      int var5 = var4.size() - 1;

      for (int var6 = 0; var5 >= 0 && var6 < var2; var6++) {
         DiagTrail.Session var7 = (DiagTrail.Session)var4.get(var5);
         var1.append(DiagWatch.STAMP.format(Instant.ofEpochMilli(var7.out)))
            .append(" | ")
            .append(var7.name)
            .append(" | ")
            .append(length(var7.out - var7.in))
            .append(" | ")
            .append(var7.reason);
         if (var7.back) {
            var1.append(" | ВЕРНУЛСЯ");
         }

         if (var7.crash) {
            var1.append(" | ВЫЛЕТ");
         }

         if (!var7.version.isEmpty()) {
            var1.append(" | ").append(var7.version);
         }

         var1.append(" | ").append(steps(var7)).append('\n');
         var5--;
      }

      var1.append("\n-- Сейчас на сервере\n");

      for (DiagTrail.Session var9 : this.online.values()) {
         var1.append(var9.name)
            .append(" | ")
            .append(length(System.currentTimeMillis() - var9.in))
            .append(var9.version.isEmpty() ? "" : " | " + var9.version)
            .append(" | ")
            .append(steps(var9))
            .append('\n');
      }
   }

   static String length(long var0) {
      long var2 = var0 / 60000L;
      return var2 >= 60L ? var2 / 60L + " ч " + var2 % 60L + " мин" : (var2 > 0L ? var2 + " мин" : var0 / 1000L + " с");
   }

   static final class Count {
      int done;
      int lost;
      int back;
      int timeout;
      int crash;
   }

   private static final class Session {
      final UUID id;
      final String name;
      final long in;
      long out;
      String reason = "";
      String version = "";
      Set<String> last = Set.of();
      boolean back;
      boolean crash;
      final ArrayDeque<DiagTrail.Step> steps = new ArrayDeque<>();

      Session(UUID var1, String var2, long var3) {
         this.id = var1;
         this.name = var2;
         this.in = var3;
      }
   }

   private static final class Step {
      final String what;
      long at;
      int n = 1;

      Step(String var1, long var2) {
         this.what = var1;
         this.at = var2;
      }
   }
}
