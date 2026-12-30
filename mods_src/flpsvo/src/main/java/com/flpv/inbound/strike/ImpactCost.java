package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.warhead.ExplosionStage;
import com.flpv.inbound.work.UnitQueue;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;

public final class ImpactCost {
   static final long SLOW_NANOS = 50000000L;
   static final int LOG_PERIOD = 100;
   static final int LONG_WAIT_TICKS = 20;
   private final long[] nanos = new long[ImpactCost.Kind.values().length];
   private final int[] counts = new int[ImpactCost.Kind.values().length];
   private final long[] rayStages = new long[ExplosionStage.values().length];
   private long total;
   private long lastLog = -4611686018427387904L;
   private int slowSinceLog;
   private long lastWaitLog = -4611686018427387904L;
   static final int SERIES_QUIET_TICKS = 100;
   private long seriesStart = -1L;
   private long seriesLastWork;
   private int seriesStrikes;
   private int seriesUnits;
   private long seriesNanos;
   private long seriesMaxUnit;
   private long seriesMaxTick;
   private int seriesSlowTicks;
   private long tickUnitsNanos;

   public void add(ImpactCost.Kind var1, long var2, int var4) {
      long[] var5 = this.nanos;
      int var6 = var1.ordinal();
      var5[var6] += var2;
      int[] var7 = this.counts;
      var6 = var1.ordinal();
      var7[var6] += var4;
      this.seriesUnits++;
      this.seriesNanos += var2;
      this.seriesMaxUnit = Math.max(this.seriesMaxUnit, var2);
      this.tickUnitsNanos += var2;
   }

   public void strikeDone() {
      this.seriesStrikes++;
   }

   public void addRayStages(long[] var1) {
      for (int var2 = 0; var2 < var1.length; var2++) {
         this.rayStages[var2] = this.rayStages[var2] + var1[var2];
      }
   }

   public void step(long var1) {
      this.total += var1;
   }

   private void endSeriesTick(ServerLevel var1, long var2, boolean var4) {
      if (this.tickUnitsNanos > 0L) {
         if (this.seriesStart < 0L) {
            this.seriesStart = var2;
         }

         this.seriesLastWork = var2;
         this.seriesMaxTick = Math.max(this.seriesMaxTick, this.total);
         if (this.total > 50000000L) {
            this.seriesSlowTicks++;
         }
      }

      if (this.seriesStart >= 0L && var4 && var2 - this.seriesLastWork >= 100L) {
         Inbound.LOG
            .info(
               String.format(
                  Locale.ROOT,
                  "Impact series summary (%s): strikes %d, units %d, total %.1f ms, longest unit %.1f ms, longest tick %.1f ms, ticks over 50 ms %d, over %d ticks",
                  var1.dimension().location(),
                  this.seriesStrikes,
                  this.seriesUnits,
                  this.seriesNanos / 1000000.0,
                  this.seriesMaxUnit / 1000000.0,
                  this.seriesMaxTick / 1000000.0,
                  this.seriesSlowTicks,
                  this.seriesLastWork - this.seriesStart + 1L
               )
            );
         this.seriesStart = -1L;
         this.seriesStrikes = this.seriesUnits = this.seriesSlowTicks = 0;
         this.seriesNanos = this.seriesMaxUnit = this.seriesMaxTick = 0L;
      }
   }

   void endTick(ServerLevel var1, UnitQueue var2) {
      long var3 = var1.getGameTime();
      this.endSeriesTick(var1, var3, var2.isEmpty());
      long var5 = var2.oldestWaitTicks(var1);
      if (var5 > 20L && var3 - this.lastWaitLog >= 100L) {
         Inbound.LOG.info("Impacts ({}): {} jobs queued, oldest waiting {} ticks", new Object[]{var1.dimension().location(), var2.size(), var5});
         this.lastWaitLog = var3;
      }

      if (this.total > 50000000L) {
         if (var3 - this.lastLog >= 100L) {
            StringBuilder var7 = new StringBuilder();

            for (ImpactCost.Kind var11 : ImpactCost.Kind.values()) {
               if (var7.length() > 0) {
                  var7.append(", ");
               }

               var7.append(var11.label)
                  .append(' ')
                  .append(this.nanos[var11.ordinal()] / 1000000L)
                  .append(" ms (")
                  .append(this.counts[var11.ordinal()])
                  .append(')');
            }

            var7.append("; explosion steps [");

            for (ExplosionStage var15 : ExplosionStage.values()) {
               if (var15.ordinal() > 0) {
                  var7.append(", ");
               }

               var7.append(var15.label).append(' ').append(this.rayStages[var15.ordinal()] / 1000000L);
            }

            var7.append(" ms]");
            Inbound.LOG
               .warn(
                  "Impacts ({}): {} ms in a tick — {}; queued {}; such ticks since the last line: {}",
                  new Object[]{var1.dimension().location(), this.total / 1000000L, var7, var2.size(), this.slowSinceLog}
               );
            this.lastLog = var3;
            this.slowSinceLog = 0;
         } else {
            this.slowSinceLog++;
         }
      }

      this.total = 0L;
      this.tickUnitsNanos = 0L;
      Arrays.fill(this.nanos, 0L);
      Arrays.fill(this.counts, 0);
      Arrays.fill(this.rayStages, 0L);
   }

   public static enum Kind {
      RAYS("explosions: rays"),
      BLOCKS("explosions: blocks"),
      GLASS("glass"),
      DEBRIS("debris"),
      GROUND("fire and ground"),
      HITS("explosions: Detonate and damage"),
      FRAGMENTS("fragments");

      private final String label;

      private Kind(String var3) {
         this.label = var3;
      }

      public String label() {
         return this.label;
      }
   }
}
