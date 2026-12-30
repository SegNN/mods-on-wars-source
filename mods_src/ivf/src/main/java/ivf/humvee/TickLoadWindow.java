package ivf.humvee;

import java.util.Arrays;
import java.util.Locale;

public final class TickLoadWindow {
   public static final long BUDGET_NANOS = 50000000L;
   private long[] tickNanos = new long[1024];
   private long[] vehicleNanos = new long[1024];
   private int ticks;
   private long prepare;
   private long solver;
   private long publish;
   private long worldTicks;
   private long steps;
   private long vehicleEntityNanos;
   private long allEntityNanos;
   private long vehicleEntities;
   private long allEntities;
   private int worstMicrosteps;
   private long solves;
   private String worstLimiter;
   private long maxTick;
   private long maxTickVehicles;
   private int overBudget;
   private int overBudgetByVehicles;
   private long nowWorld;
   private long nowEntities;

   public void world(long prepareNanos, long solverNanos, long publishNanos, int stepCount, int heaviestMicrosteps) {
      this.world(prepareNanos, solverNanos, publishNanos, stepCount, heaviestMicrosteps, stepCount, null);
   }

   public void world(long prepareNanos, long solverNanos, long publishNanos, int stepCount, int heaviestMicrosteps, int solveCount, String limiter) {
      this.prepare += prepareNanos;
      this.solver += solverNanos;
      this.publish += publishNanos;
      this.worldTicks++;
      this.steps += stepCount;
      this.solves += solveCount;
      if (heaviestMicrosteps > this.worstMicrosteps || this.worstLimiter == null && heaviestMicrosteps == this.worstMicrosteps) {
         this.worstLimiter = limiter;
      }

      this.worstMicrosteps = Math.max(this.worstMicrosteps, heaviestMicrosteps);
      this.nowWorld += prepareNanos + solverNanos + publishNanos;
   }

   public void entity(long nanos, boolean vehicle) {
      this.allEntityNanos += nanos;
      this.allEntities++;
      if (vehicle) {
         this.vehicleEntityNanos += nanos;
         this.vehicleEntities++;
         this.nowEntities += nanos;
      }
   }

   public void endTick(long totalNanos) {
      if (this.ticks == this.tickNanos.length) {
         this.tickNanos = Arrays.copyOf(this.tickNanos, this.ticks * 2);
         this.vehicleNanos = Arrays.copyOf(this.vehicleNanos, this.ticks * 2);
      }

      long vehicles = this.nowWorld + this.nowEntities;
      this.tickNanos[this.ticks] = totalNanos;
      this.vehicleNanos[this.ticks] = vehicles;
      this.ticks++;
      if (totalNanos > this.maxTick) {
         this.maxTick = totalNanos;
         this.maxTickVehicles = vehicles;
      }

      if (totalNanos > 50000000L) {
         this.overBudget++;
         if (vehicles * 2L > totalNanos) {
            this.overBudgetByVehicles++;
         }
      }

      this.nowWorld = 0L;
      this.nowEntities = 0L;
   }

   public int ticks() {
      return this.ticks;
   }

   public void reset() {
      this.ticks = 0;
      this.prepare = this.solver = this.publish = this.worldTicks = this.steps = this.vehicleEntityNanos = this.allEntityNanos = this.vehicleEntities = this.allEntities = 0L;
      this.worstMicrosteps = 0;
      this.solves = 0L;
      this.worstLimiter = null;
      this.maxTick = this.maxTickVehicles = 0L;
      this.overBudget = this.overBudgetByVehicles = 0;
      this.nowWorld = this.nowEntities = 0L;
   }

   public double tps(double seconds) {
      return seconds <= 0.0 ? 0.0 : Math.min(20.0, this.ticks / seconds);
   }

   public String summary(double seconds) {
      if (this.ticks == 0) {
         return String.format(Locale.ROOT, "tps=%.2f no ticks", this.tps(seconds));
      } else {
         long[] sorted = Arrays.copyOf(this.tickNanos, this.ticks);
         Arrays.sort(sorted);
         long[] vehicles = Arrays.copyOf(this.vehicleNanos, this.ticks);
         Arrays.sort(vehicles);
         long sum = 0L;
         long vehicleSum = 0L;

         for (int i = 0; i < this.ticks; i++) {
            sum += this.tickNanos[i];
            vehicleSum += this.vehicleNanos[i];
         }

         StringBuilder text = new StringBuilder();
         text.append(
            String.format(
               Locale.ROOT,
               "tps=%.2f busy=%.0f%% mspt avg=%s p50=%s p95=%s p99=%s max=%s (vehicles %s of it) over%dms=%d",
               this.tps(seconds),
               100.0 * sum / this.ticks / 5.0E7,
               ms(sum, this.ticks),
               ms(percentile(sorted, 0.5)),
               ms(percentile(sorted, 0.95)),
               ms(percentile(sorted, 0.99)),
               ms(this.maxTick),
               ms(this.maxTickVehicles),
               50L,
               this.overBudget
            )
         );
         if (this.overBudget > 0) {
            text.append(String.format(Locale.ROOT, " (%d mostly vehicles)", this.overBudgetByVehicles));
         }

         text.append(" | ");
         if (this.worldTicks == 0L && this.vehicleEntities == 0L) {
            text.append("vehicles none");
         } else {
            text.append(
               String.format(
                  Locale.ROOT,
                  "vehicles avg=%s (%.0f%% of the tick) p95=%s max=%s = prepare %s + solver %s + publish %s + entities %s",
                  ms(vehicleSum, this.ticks),
                  sum == 0L ? 0.0 : 100.0 * vehicleSum / sum,
                  ms(percentile(vehicles, 0.95)),
                  ms(vehicles[this.ticks - 1]),
                  ms(this.prepare, this.ticks),
                  ms(this.solver, this.ticks),
                  ms(this.publish, this.ticks),
                  ms(this.vehicleEntityNanos, this.ticks)
               )
            );
            if (this.worldTicks > 0L) {
               text.append(
                  String.format(
                     Locale.ROOT,
                     " | physics steps=%.1f/tick solves=%.1f/tick microsteps<=%d",
                     (double)this.steps / this.worldTicks,
                     (double)this.solves / this.worldTicks,
                     this.worstMicrosteps
                  )
               );
               if (this.worstMicrosteps > 1 && this.worstLimiter != null) {
                  text.append(" (").append(this.worstLimiter).append(')');
               }
            }
         }

         text.append(" | ");
         text.append(
            String.format(
               Locale.ROOT,
               "entities avg=%s over %s/tick (vehicles %s over %s/tick)",
               ms(this.allEntityNanos, this.ticks),
               count((double)this.allEntities / this.ticks),
               ms(this.vehicleEntityNanos, this.ticks),
               count((double)this.vehicleEntities / this.ticks)
            )
         );
         return text.toString();
      }
   }

   private static long percentile(long[] sorted, double share) {
      return sorted[Math.max(0, Math.min(sorted.length - 1, (int)Math.ceil(share * sorted.length) - 1))];
   }

   private static String count(double perTick) {
      return String.format(Locale.ROOT, perTick < 10.0 ? "%.1f" : "%.0f", perTick);
   }

   private static String ms(long nanos) {
      return String.format(Locale.ROOT, "%.1f", nanos / 1000000.0);
   }

   private static String ms(long nanosTotal, int per) {
      return ms(per == 0 ? 0L : Math.round((double)nanosTotal / per));
   }
}
