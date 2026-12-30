package com.flpv.diag;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

final class DiagWatch extends Thread {
   static final long FREEZE_NS = 150000000L;
   private static final long STALL_NS = 80000000L;
   static final int KEEP = 40;
   static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd.MM HH:mm:ss", Locale.ROOT).withZone(ZoneId.of("Europe/Moscow"));
   private static final long HOUR_NS = 3600000000000L;
   final DiagProfile all = new DiagProfile("всё время", 45000);
   final DiagProfile slow = new DiagProfile("долгие тики", 30000);
   private volatile DiagProfile hour = hourly();
   private volatile DiagProfile peak;
   private long hourStart = System.nanoTime();
   private volatile DiagProfile dense;
   private volatile DiagProfile lastDense;
   private volatile long denseUntil;
   private volatile Runnable denseDone;
   private final DiagLoad load;
   private final DiagWatch.Ask ask;
   private volatile Thread target;
   private volatile boolean stop;
   private final List<DiagWatch.Freeze> worst = new ArrayList<>();
   private final Map<String, DiagWatch.Group> groups = new HashMap<>();
   private final List<DiagWatch.Pause> pauses = new ArrayList<>();
   private int freezes;
   private int stalls;
   private long stallMs;
   private final AtomicInteger minuteStall = new AtomicInteger();
   private DiagWatch.Freeze current;
   private final List<DiagWatch.Freeze> over = new ArrayList<>();
   private long longSeen;
   private long stallEnd;
   private long stallLen;
   volatile Runnable emergency;
   private long emergencyFor;
   volatile Consumer<String> note;
   private DiagHost host;
   private long hostAt;
   private long noted;
   private final List<StackTraceElement[]> pending = new ArrayList<>();
   private String pendingDim;
   private long pendingStart;
   private final Map<String, int[]> minuteOwners = new HashMap<>();
   private int minuteTaken;
   private long minuteSeen;
   private volatile String minuteTop = "";
   private long takes;
   private long takeNs;
   private long takeMax;
   private boolean pendingLong;
   private long lastBooked;

   DiagWatch(DiagLoad var1, DiagWatch.Ask var2) {
      super("flpv-diag");
      this.setDaemon(true);
      this.load = var1;
      this.ask = var2;
   }

   void target(Thread var1) {
      this.target = var1;
   }

   void finish() {
      this.stop = true;
      this.interrupt();
   }

   synchronized boolean dense(int var1, Runnable var2) {
      if (this.dense != null) {
         return false;
      } else {
         this.denseDone = var2;
         this.denseUntil = System.nanoTime() + var1 * 1000000000L;
         this.dense = new DiagProfile("частый профиль " + var1 + " с", 60000);
         return true;
      }
   }

   boolean denseRuns() {
      return this.dense != null;
   }

   DiagProfile lastDense() {
      return this.lastDense;
   }

   private static DiagProfile hourly() {
      return new DiagProfile("час с " + STAMP.format(Instant.now()), 30000);
   }

   DiagProfile peak() {
      DiagProfile var1 = this.hour;
      DiagProfile var2 = this.peak;
      return var2 != null && (var1.taken() <= 4000 || !(var1.share() > var2.share())) ? var2 : var1;
   }

   DiagProfile hour() {
      return this.hour;
   }

   String minuteTop() {
      return this.minuteTop;
   }

   int takeMinuteStall() {
      return this.minuteStall.getAndSet(0);
   }

   @Override
   public void run() {
      long var1 = System.nanoTime();

      while (!this.stop) {
         try {
            int var3 = ThreadLocalRandom.current().nextInt(5);
            long var4 = (this.dense != null ? 3 + var3 : (this.current != null ? 7 + var3 : 15 + 2 * var3)) * 1000000L;
            long var6 = System.nanoTime();

            try {
               Thread.sleep(var4 / 1000000L);
            } catch (InterruptedException var25) {
               if (this.stop) {
                  return;
               }
            }

            long var8 = System.nanoTime();
            long var10 = var8 - var6 - var4;
            if (var10 > 80000000L) {
               this.stalled(var8, var10 / 1000000L);
            }

            if (this.current == null && this.over.isEmpty() && (this.hostAt == 0L || var8 - this.hostAt > 10000000000L)) {
               this.hostAt = var8;
               this.host = DiagHost.read();
            }

            Thread var12 = this.target;
            if (var12 != null) {
               long var13 = this.load.partStart;
               boolean var15 = this.load.inTick;
               if (var13 != 0L) {
                  if (this.current != null && this.current.start != var13) {
                     this.done(this.current);
                  }

                  if (this.load.longParts != this.longSeen) {
                     this.missed();
                  }

                  this.book(var8, false);
                  long var16 = var8 - var13;
                  boolean var18 = var16 > (var15 ? 150000000L : 200000000L);
                  boolean var19 = var8 - var1 >= 0L;
                  boolean var20 = this.dense != null;
                  if (var19 || var20 || var18) {
                     if (var18
                        && !var19
                        && !var20
                        && this.current != null
                        && var16 > 5000000000L
                        && ThreadLocalRandom.current().nextInt(var16 > 60000000000L ? 50 : 5) != 0) {
                        continue;
                     }

                     String var21 = this.load.dim;
                     StackTraceElement[] var22 = this.take(var12);
                     boolean var23 = DiagProfile.idle(var22);
                     if (var19) {
                        var1 = var8 + 70000000L + ThreadLocalRandom.current().nextInt(60000000);
                        this.light(var22, var23, var21, var13, var15);
                     }

                     if (var20) {
                        DiagProfile var24 = this.dense;
                        if (var23) {
                           var24.idleSample();
                        } else {
                           var24.add(var22, var21);
                        }
                     }

                     if (var18) {
                        if (this.current == null) {
                           this.current = new DiagWatch.Freeze(var13, var15);
                           this.current.players = this.ask == null ? 0 : this.ask.players();
                           if (this.stallEnd - var13 > 0L) {
                              this.current.stallMs = this.stallLen;
                           }
                        }

                        if (var21 != null) {
                           this.current.dim = var21;
                        }

                        this.current.profile.add(var22, null);
                        if (var16 > 45000000000L && this.emergencyFor != var13 && this.emergency != null) {
                           this.emergencyFor = var13;
                           this.emergency.run();
                        }
                     }
                  }

                  if (var20 && var8 - this.denseUntil >= 0L) {
                     this.lastDense = this.dense;
                     this.dense = null;
                     Runnable var27 = this.denseDone;
                     this.denseDone = null;
                     if (var27 != null) {
                        var27.run();
                     }
                  }
               }
            }
         } catch (Throwable var26) {
            DiagFaults.note("watch", var26);
         }
      }
   }

   private StackTraceElement[] take(Thread var1) {
      long var2 = System.nanoTime();
      StackTraceElement[] var4 = var1.getStackTrace();
      long var5 = System.nanoTime() - var2;
      this.takes++;
      this.takeNs += var5;
      if (var5 > this.takeMax) {
         this.takeMax = var5;
      }

      return var4;
   }

   private void light(StackTraceElement[] var1, boolean var2, String var3, long var4, boolean var6) {
      if (this.load.minuteNo != this.minuteSeen) {
         this.minuteSeen = this.load.minuteNo;
         this.minuteOwners.clear();
         this.minuteTaken = 0;
      }

      this.minuteTaken++;
      if (System.nanoTime() - this.hourStart > 3600000000000L) {
         this.hourStart = System.nanoTime();
         if (this.peak == null || this.hour.share() > this.peak.share()) {
            this.peak = this.hour;
         }

         this.hour = hourly();
      }

      if (var2) {
         this.all.idleSample();
         this.hour.idleSample();
      } else {
         String var7 = this.all.add(var1, var3);
         this.hour.add(var1, var3);
         this.minuteOwners.computeIfAbsent(var7, var0 -> new int[1])[0]++;
      }

      if (this.minuteTaken % 50 == 0) {
         StringBuilder var9 = new StringBuilder(64);
         int var8 = this.minuteTaken;
         this.minuteOwners
            .entrySet()
            .stream()
            .sorted((var0, var1x) -> Integer.compare(var1x.getValue()[0], var0.getValue()[0]))
            .limit(5L)
            .forEach(
               var2x -> var9.append(var9.length() == 0 ? "" : ", ").append(var2x.getKey()).append(' ').append(100 * var2x.getValue()[0] / var8).append('%')
            );
         this.minuteTop = var9.toString();
      }

      if (this.pendingStart != var4) {
         if (!this.pending.isEmpty() && (this.pendingLong || var4 - this.pendingStart > 55000000L)) {
            for (StackTraceElement[] var11 : this.pending) {
               this.slow.add(var11, this.pendingDim);
            }
         }

         this.pending.clear();
         this.pendingLong = false;
         this.pendingStart = var4;
      }

      if (var6 && !var2 && this.pending.size() < 400) {
         this.pending.add(var1);
         this.pendingDim = var3;
         if (System.nanoTime() - var4 > 55000000L) {
            this.pendingLong = true;
         }
      }
   }

   private synchronized void stalled(long var1, long var3) {
      this.stallEnd = var1;
      this.stallLen = var3;
      this.stalls++;
      this.stallMs += var3;
      this.minuteStall.addAndGet((int)Math.min(var3, 600000L));
      if (this.current != null) {
         this.current.stallMs += var3;
      }
   }

   private void done(DiagWatch.Freeze var1) {
      this.current = null;
      long var2 = this.load.lengthOf(var1.start);
      var1.length = (var2 > 0L ? var2 : System.nanoTime() - var1.start) / 1000000L;
      var1.end = System.nanoTime();
      this.over.add(var1);
   }

   private void missed() {
      this.longSeen = this.load.longParts;
      long[] var1 = this.load.newestLong();
      if (this.current == null || this.current.start != var1[0]) {
         for (DiagWatch.Freeze var3 : this.over) {
            if (var3.start == var1[0]) {
               return;
            }
         }

         if (var1[0] != this.lastBooked) {
            DiagWatch.Freeze var4 = new DiagWatch.Freeze(var1[0], true);
            var4.players = this.ask == null ? 0 : this.ask.players();
            var4.length = var1[1] / 1000000L;
            var4.end = System.nanoTime();
            if (this.stallEnd - var1[0] > 0L) {
               var4.stallMs = Math.min(this.stallLen, var4.length);
            }

            this.over.add(var4);
         }
      }
   }

   private void book(long var1, boolean var3) {
      while (!this.over.isEmpty() && (var3 || var1 - this.over.get(0).end > 300000000L)) {
         this.book(this.over.remove(0));
      }
   }

   private void book(DiagWatch.Freeze var1) {
      this.lastBooked = var1.start;
      long var2 = var1.at - (var1.profile.taken() == 0 ? 0L : 150L) + var1.length;
      long var4 = var2 - var1.length;
      if (var1.profile.taken() == 0) {
         var2 = var1.at + 20L;
         var4 = var2 - var1.length - 60L;
      }

      synchronized (this) {
         for (DiagWatch.Pause var8 : this.pauses) {
            long var9 = Math.max(var4, var8.at);
            long var11 = Math.min(var2, var8.at + var8.ms);
            if (var11 > var9) {
               var1.gcMs += var11 - var9;
            }
         }

         var1.gcMs = Math.min(var1.gcMs, var1.length);
         String var15 = var1.gcMs * 2L > var1.length
            ? "СБОРКА МУСОРА"
            : (
               var1.stallMs * 2L > var1.length
                  ? "ПРОЦЕСС СТОЯЛ (нет процессора, подкачка, хост)"
                  : (var1.profile.taken() == 0 ? "чуть дольше предела, снимка нет" : var1.profile.cause(0.5))
            );
         var1.cause = var15;
         this.freezes++;
         DiagWatch.Group var16 = this.groups.get(var15);
         if (var16 == null && this.groups.size() < 300) {
            this.groups.put(var15, var16 = new DiagWatch.Group());
         }

         if (var16 != null) {
            var16.n++;
            var16.ms = var16.ms + var1.length;
            var16.max = Math.max(var16.max, var1.length);
            var16.last = var1.at;
         }

         if (this.worst.size() < 40 || var1.length > this.worst.get(this.worst.size() - 1).length) {
            StringBuilder var17 = new StringBuilder();
            var1.profile.writeTree(var17, 0.06, 46);
            var1.tree = var17.toString();
            this.worst.add(var1);
            this.worst.sort((var0, var1x) -> Long.compare(var1x.length, var0.length));

            while (this.worst.size() > 40) {
               this.worst.remove(this.worst.size() - 1);
            }
         }
      }

      if (var1.length >= 3000L) {
         this.machine(var1);
      }
   }

   private void machine(DiagWatch.Freeze var1) {
      long var2 = System.nanoTime();
      if (this.note != null && (this.noted == 0L || var2 - this.noted >= 10000000000L)) {
         this.noted = var2;
         DiagHost var4 = DiagHost.read();
         this.note
            .accept(
               String.format(
                  Locale.ROOT,
                  "сервер стоял %.1f с (из них процесс целиком %.1f с, уборка памяти %.1f с), причина: %s%s",
                  var1.length / 1000.0,
                  Math.min(var1.stallMs, var1.length) / 1000.0,
                  var1.gcMs / 1000.0,
                  var1.cause,
                  var4 == null ? "" : ". Машина хостинга: " + var4.text() + var4.since(this.host)
               )
            );
         this.host = var4;
         this.hostAt = var2;
      }
   }

   synchronized void pause(long var1, long var3, String var5) {
      this.pauses.add(new DiagWatch.Pause(var1, var3, var5));

      while (this.pauses.size() > 600) {
         this.pauses.remove(0);
      }
   }

   synchronized int freezes() {
      return this.freezes;
   }

   synchronized long[] stallTotals() {
      return new long[]{this.stalls, this.stallMs};
   }

   synchronized List<String> causes(int var1) {
      ArrayList var2 = new ArrayList();
      this.groups
         .entrySet()
         .stream()
         .sorted((var0, var1x) -> Long.compare(var1x.getValue().ms, var0.getValue().ms))
         .limit(var1)
         .forEach(
            var1x -> var2.add(
               String.format(
                  Locale.ROOT,
                  "%s: %d раз, всего %.1f с, худший %d мс, последний %s",
                  var1x.getKey(),
                  var1x.getValue().n,
                  var1x.getValue().ms / 1000.0,
                  var1x.getValue().max,
                  STAMP.format(Instant.ofEpochMilli(var1x.getValue().last))
               )
            )
         );
      return var2;
   }

   synchronized void writeFreezes(StringBuilder var1) {
      var1.append("Подвисаний (тик или работа между тиками дольше ")
         .append(150L)
         .append(" мс): ")
         .append(this.freezes)
         .append(". Процесс целиком стоял ")
         .append(this.stalls)
         .append(" раз, всего ")
         .append(this.stallMs)
         .append(" мс (наблюдатель сам проснулся позже: GC, подкачка, хост не дал процессор).\n");
      if (this.current != null) {
         var1.append("Сейчас идёт подвисание, начато ")
            .append(STAMP.format(Instant.ofEpochMilli(this.current.at)))
            .append(", снимков ")
            .append(this.current.profile.busy())
            .append(".\n");
      }

      var1.append("\n-- Причины (по сумме времени)\n");

      for (String var3 : this.causes(60)) {
         var1.append(var3).append('\n');
      }

      var1.append("\n-- Паузы сборщика мусора дольше 50 мс (последние 60)\n");
      ArrayList var5 = new ArrayList();

      for (DiagWatch.Pause var4 : this.pauses) {
         if (var4.ms >= 50L) {
            var5.add(var4);
         }
      }

      for (int var7 = Math.max(0, var5.size() - 60); var7 < var5.size(); var7++) {
         var1.append(STAMP.format(Instant.ofEpochMilli(((DiagWatch.Pause)var5.get(var7)).at)))
            .append(" | ")
            .append(((DiagWatch.Pause)var5.get(var7)).ms)
            .append(" мс | ")
            .append(((DiagWatch.Pause)var5.get(var7)).what)
            .append('\n');
      }

      var1.append("\n-- ").append(this.worst.size()).append(" худших (снимки начались после ").append(150L).append(" мс; дерево: доля снимков)\n");

      for (DiagWatch.Freeze var9 : this.worst) {
         var1.append("\n# ").append(var9.head()).append(" | снимков ").append(var9.profile.busy()).append('\n');
         var1.append(var9.tree);
      }

      if (this.current != null) {
         var1.append("\n# ИДЁТ СЕЙЧАС\n");
         this.current.profile.writeTree(var1, 0.06, 60);
      }
   }

   void writeCost(StringBuilder var1) {
      long var2 = -1L;

      try {
         ThreadMXBean var4 = ManagementFactory.getThreadMXBean();
         var2 = var4.getThreadCpuTime(this.getId());
      } catch (Throwable var5) {
      }

      var1.append(
         String.format(
            Locale.ROOT,
            "Цена профайлера: снимков %d, один в среднем %.0f мкс, худший %.1f мс (это и есть остановка сервера на снимок, не больше); процессор потока flpv-diag %.1f с за всё время.\n",
            this.takes,
            this.takeNs / 1000.0 / Math.max(1L, this.takes),
            this.takeMax / 1000000.0,
            var2 / 1.0E9
         )
      );
   }

   double takeMicros() {
      return this.takeNs / 1000.0 / Math.max(1L, this.takes);
   }

   static long[] gcTotals() {
      long var0 = 0L;
      long var2 = 0L;

      for (GarbageCollectorMXBean var5 : ManagementFactory.getGarbageCollectorMXBeans()) {
         if (!concurrent(var5.getName())) {
            var0 += Math.max(0L, var5.getCollectionTime());
            var2 += Math.max(0L, var5.getCollectionCount());
         }
      }

      return new long[]{var0, var2};
   }

   static boolean concurrent(String var0) {
      return var0.contains("Cycles") || var0.contains("Concurrent");
   }

   interface Ask {
      int players();
   }

   static final class Freeze {
      final long start;
      final long at = System.currentTimeMillis();
      final boolean inTick;
      final DiagProfile profile = new DiagProfile("", 4000);
      int players;
      long gcMs;
      long stallMs;
      long length;
      long end;
      String cause = "";
      String dim = "";
      String tree = "";

      Freeze(long var1, boolean var3) {
         this.start = var1;
         this.inTick = var3;
      }

      String head() {
         return String.format(
            Locale.ROOT,
            "%s | %d мс | %s | игроков %d%s%s | %s",
            DiagWatch.STAMP.format(Instant.ofEpochMilli(this.at)),
            this.length,
            this.inTick ? "тик" + (this.dim.isEmpty() ? "" : " " + this.dim) : "между тиками",
            this.players,
            this.gcMs > 0L ? " | GC " + this.gcMs + " мс" : "",
            this.stallMs > 0L ? " | процесс стоял " + this.stallMs + " мс" : "",
            this.cause
         );
      }
   }

   static final class Group {
      int n;
      long ms;
      long max;
      long last;
   }

   record Pause(long at, long ms, String what) {
   }
}
