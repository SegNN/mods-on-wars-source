package com.flpv.diag;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;

final class DiagLoad {
   static final int MINUTES = 1440;
   static final int[] EDGES = new int[]{5, 10, 20, 30, 40, 50, 75, 100, 150, 250, 500, 1000, 2000, 5000};
   static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("dd.MM HH:mm", Locale.ROOT).withZone(ZoneId.of("Europe/Moscow"));
   private final DiagLoad.Minute[] ring = new DiagLoad.Minute[1440];
   private int next;
   private int filled;
   private final float[] ms = new float[8192];
   private int n;
   private long minuteStart;
   private long cpuStart;
   volatile long partStart;
   volatile boolean inTick;
   volatile long tickNo;
   volatile String dim;
   volatile long minuteNo;
   private final int[] histogram = new int[EDGES.length + 1];
   private long ticksAll;
   private double msAll;
   private final long[] longStart = new long[64];
   private final long[] longLen = new long[64];
   private int longAt;
   volatile long longParts;
   static final long LONG_NS = 150000000L;

   void tickStart(long var1) {
      long var3 = this.partStart;
      if (var3 != 0L && var1 - var3 > 150000000L) {
         this.remember(var3, var1 - var3);
      }

      this.inTick = true;
      this.partStart = var1;
      this.tickNo++;
   }

   void tickEnd(long var1, long var3, DiagLoad.Facts var5) {
      if (this.inTick) {
         long var6 = var1 - this.partStart;
         this.inTick = false;
         this.partStart = var1;
         this.dim = null;
         if (var6 > 150000000L) {
            this.remember(var1 - var6, var6);
         }

         float var8 = (float)var6 / 1000000.0F;
         if (this.n < this.ms.length) {
            this.ms[this.n++] = var8;
         }

         int var9 = 0;

         while (var9 < EDGES.length && var8 >= EDGES[var9]) {
            var9++;
         }

         this.histogram[var9]++;
         this.ticksAll++;
         this.msAll += var8;
         if (this.minuteStart == 0L) {
            this.minuteStart = var1;
            this.cpuStart = var3;
         } else if (var1 - this.minuteStart >= 60000000000L) {
            this.roll(var1, var3, var5);
         }
      }
   }

   private synchronized void remember(long var1, long var3) {
      this.longStart[this.longAt] = var1;
      this.longLen[this.longAt] = var3;
      this.longAt = (this.longAt + 1) % this.longStart.length;
      this.longParts++;
   }

   synchronized long[] newestLong() {
      int var1 = (this.longAt + this.longStart.length - 1) % this.longStart.length;
      return new long[]{this.longStart[var1], this.longLen[var1]};
   }

   synchronized long lengthOf(long var1) {
      for (int var3 = 0; var3 < this.longStart.length; var3++) {
         if (this.longStart[var3] == var1 && this.longLen[var3] > 0L) {
            return this.longLen[var3];
         }
      }

      return -1L;
   }

   private void roll(long var1, long var3, DiagLoad.Facts var5) {
      double var6 = (var1 - this.minuteStart) / 1.0E9;
      DiagLoad.Minute var8 = new DiagLoad.Minute();
      var8.at = System.currentTimeMillis() / 60000L;
      var8.ticks = this.n;
      float[] var9 = Arrays.copyOf(this.ms, this.n);
      Arrays.sort(var9);
      double var10 = 0.0;

      for (float var15 : var9) {
         var10 += var15;
         if (var15 > 50.0F) {
            var8.over50++;
         }
      }

      var8.avg = (float)(var10 / Math.max(1, this.n));
      var8.p95 = this.n == 0 ? 0.0F : var9[Math.min(this.n - 1, (int)(this.n * 0.95))];
      var8.max = this.n == 0 ? 0.0F : var9[this.n - 1];
      var8.tps = (float)Math.min(20.0, this.n / var6);
      var8.cpu = var3 >= 0L && this.cpuStart >= 0L && !(var10 <= 0.0) ? (float)((var3 - this.cpuStart) / 1000000.0 / var10) : 0.0F;

      try {
         if (var5 != null) {
            var5.fill(var8);
         }
      } catch (Throwable var16) {
      }

      this.add(var8);
      this.n = 0;
      this.minuteStart = var1;
      this.cpuStart = var3;
      this.minuteNo++;
   }

   synchronized void add(DiagLoad.Minute var1) {
      this.ring[this.next] = var1;
      this.next = (this.next + 1) % 1440;
      if (this.filled < 1440) {
         this.filled++;
      }
   }

   synchronized DiagLoad.Minute last() {
      return this.filled == 0 ? null : this.ring[(this.next + 1440 - 1) % 1440];
   }

   synchronized DiagLoad.Minute[] minutes() {
      DiagLoad.Minute[] var1 = new DiagLoad.Minute[this.filled];

      for (int var2 = 0; var2 < this.filled; var2++) {
         var1[var2] = this.ring[(this.next - this.filled + var2 + 1440) % 1440];
      }

      return var1;
   }

   double[] now(long var1) {
      int var3 = Math.min(this.n, this.ms.length);
      DiagLoad.Minute var4 = this.last();
      if (var3 < 100 && var4 != null) {
         return new double[]{var4.avg, var4.p95, var4.max, var4.tps};
      } else {
         float[] var5 = Arrays.copyOf(this.ms, var3);
         Arrays.sort(var5);
         double var6 = 0.0;

         for (float var11 : var5) {
            var6 += var11;
         }

         double var12 = Math.max(0.05, (var1 - this.minuteStart) / 1.0E9);
         return new double[]{
            var6 / Math.max(1, var3),
            var3 == 0 ? 0.0 : var5[Math.min(var3 - 1, (int)(var3 * 0.95))],
            var3 == 0 ? 0.0 : var5[var3 - 1],
            Math.min(20.0, var3 / var12)
         };
      }
   }

   long ticks() {
      return this.ticksAll;
   }

   void write(StringBuilder var1) {
      var1.append(
         String.format(
            Locale.ROOT,
            "Тиков с запуска %d, в среднем %.1f мс.\n\n-- Гистограмма тиков (мс: сколько, доля)\n",
            this.ticksAll,
            this.msAll / Math.max(1L, this.ticksAll)
         )
      );

      for (int var2 = 0; var2 <= EDGES.length; var2++) {
         String var3 = var2 == 0 ? "<" + EDGES[0] : (var2 == EDGES.length ? ">=" + EDGES[var2 - 1] : EDGES[var2 - 1] + "-" + EDGES[var2]);
         var1.append(String.format(Locale.ROOT, "%10s : %8d  %s\n", var3, this.histogram[var2], DiagProfile.pct(this.histogram[var2], this.ticksAll)));
      }

      DiagLoad.Minute[] var8 = this.minutes();
      DiagLoad.Minute[] var9 = (DiagLoad.Minute[])var8.clone();
      Arrays.sort(var9, (var0, var1x) -> Float.compare(var1x.avg, var0.avg));
      var1.append("\n-- 20 худших минут по средней длине тика\n").append(DiagLoad.Minute.header()).append('\n');

      for (int var4 = 0; var4 < Math.min(20, var9.length); var4++) {
         var1.append(var9[var4].line()).append('\n');
      }

      var1.append("\n-- По минутам за 24 часа (последние внизу)\n").append(DiagLoad.Minute.header()).append('\n');

      for (DiagLoad.Minute var7 : var8) {
         var1.append(var7.line()).append('\n');
      }
   }

   interface Facts {
      void fill(DiagLoad.Minute var1);
   }

   static final class Minute {
      long at;
      int ticks;
      int players;
      int heapMb;
      int heapLowMb;
      int gcMs;
      int gcN;
      int entities;
      int chunks;
      int outKb;
      int inKb;
      int wireKb;
      int stallMs;
      int over50;
      int vehicles;
      float avg;
      float p95;
      float max;
      float tps;
      float cpu;
      String top = "";

      String line() {
         return String.format(
            Locale.ROOT,
            "%s | %4.1f | %5.1f %5.1f %6.0f | %3d | %3.0f%% | %2d | %5d>%5d | %4d/%d | %5d %5d | %5d %5d %4d | %4d | %s",
            DiagLoad.CLOCK.format(Instant.ofEpochSecond(this.at * 60L)),
            this.tps,
            this.avg,
            this.p95,
            this.max,
            this.over50,
            this.cpu * 100.0F,
            this.players,
            this.heapMb,
            this.heapLowMb,
            this.gcMs,
            this.gcN,
            this.entities,
            this.chunks,
            this.outKb,
            this.wireKb,
            this.inKb,
            this.stallMs,
            this.top
         );
      }

      static String header() {
         return "МСК         |  TPS | mspt   p95    max | >50 | цп   | иг | куча>низ МБ | GC мс/раз | сущн. чанки | КБ/с: отдано, в проводе, принято | стоял мс | кто грузил (доля всего времени потока)";
      }
   }
}
