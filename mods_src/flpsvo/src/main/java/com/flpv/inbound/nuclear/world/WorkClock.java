package com.flpv.inbound.nuclear.world;

import java.util.Arrays;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

public final class WorkClock {
   private static final double DECAY = 0.95;
   private static final BooleanSupplier ALWAYS = () -> true;
   private final LongSupplier time;
   private final long unitCost;
   private final double tickDecay;
   private int unitsLastTick;
   private long largest;
   private long largestBefore;
   private int ticks;
   private long usedThisTick;
   private long maxTickNanos;
   private long fakeNow;
   private long sampled;
   private long deadline;
   private long busyDeadline;
   private BooleanSupplier spare = ALWAYS;
   private double estimate;
   private double[] kindEstimate = new double[0];
   private boolean worked;
   private boolean lateStart;
   private int unitsThisTick;
   private int maxUnitsPerTick;
   private int ticksWorked;
   private int units;

   public WorkClock() {
      this(System::nanoTime, 0L, 1.0);
   }

   private WorkClock(LongSupplier var1, long var2, double var4) {
      this.time = var1 == null ? () -> this.fakeNow : var1;
      this.unitCost = var2;
      this.tickDecay = var4;
   }

   public static WorkClock counting(long var0) {
      return new WorkClock((LongSupplier)null, var0, 1.0);
   }

   public static WorkClock decaying(double var0) {
      return decaying(System::nanoTime, var0);
   }

   public static WorkClock decaying(LongSupplier var0, double var1) {
      if (var1 > 0.0 && var1 <= 1.0) {
         return new WorkClock(var0, 0L, var1);
      } else {
         throw new IllegalArgumentException("tickDecay " + var1 + " outside (0, 1]");
      }
   }

   public void start(long var1) {
      this.start(var1, ALWAYS, var1);
   }

   public void start(long var1, BooleanSupplier var3, long var4) {
      this.spare = this.unitCost > 0L ? ALWAYS : var3;
      long var6 = this.time.getAsLong();
      this.deadline = var6 + var1;
      this.busyDeadline = var6 + Math.min(var1, var4);
      this.worked = false;
      this.lateStart = false;
      this.unitsLastTick = this.unitsThisTick;
      this.unitsThisTick = 0;
      this.usedThisTick = 0L;
      this.estimate = this.estimate * this.tickDecay;

      for (int var8 = 0; var8 < this.kindEstimate.length; var8++) {
         this.kindEstimate[var8] = this.kindEstimate[var8] * this.tickDecay;
      }

      if (++this.ticks % 100 == 0) {
         this.largestBefore = this.largest;
         this.largest = 0L;
      }
   }

   public void resume(long var1, BooleanSupplier var3, long var4) {
      this.spare = this.unitCost > 0L ? ALWAYS : var3;
      long var6 = this.time.getAsLong();
      this.deadline = var6 + Math.max(0L, var1);
      this.busyDeadline = var6 + Math.max(0L, Math.min(var1, var4));
   }

   public void allowLateStart() {
      this.lateStart = true;
   }

   public boolean isCounting() {
      return this.unitCost > 0L;
   }

   public boolean canStart() {
      return this.fits((long)this.estimate);
   }

   public boolean canStart(int var1) {
      return this.fits((long)this.kindEstimate(var1));
   }

   private boolean fits(long var1) {
      if (this.worked && !this.lateStart) {
         long var3 = this.time.getAsLong();
         return this.spare.getAsBoolean() ? var3 + var1 < this.deadline : var3 < this.busyDeadline;
      } else {
         return true;
      }
   }

   public boolean canStartVisible(long var1) {
      if (!this.worked) {
         return true;
      } else {
         long var3 = this.time.getAsLong();
         return this.spare.getAsBoolean() ? var3 + (long)this.estimate < this.deadline : var3 < this.visibleBusyDeadline(var1);
      }
   }

   public boolean overdueVisible(long var1) {
      return this.time.getAsLong() >= (this.spare.getAsBoolean() ? this.deadline : this.visibleBusyDeadline(var1));
   }

   private long visibleBusyDeadline(long var1) {
      return Math.min(this.deadline, this.busyDeadline + var1);
   }

   private double kindEstimate(int var1) {
      return var1 < this.kindEstimate.length ? this.kindEstimate[var1] : 0.0;
   }

   public LongSupplier sampler() {
      return this.unitCost > 0L ? () -> this.sampled = this.sampled + this.unitCost : this.time;
   }

   public long begin() {
      return this.time.getAsLong();
   }

   public long end(long var1) {
      if (this.unitCost > 0L) {
         this.fakeNow = this.fakeNow + this.unitCost;
      }

      long var3 = this.time.getAsLong() - var1;
      this.record(var3);
      return var3;
   }

   public long end(long var1, int var3) {
      long var4 = this.end(var1);
      if (var3 >= this.kindEstimate.length) {
         this.kindEstimate = Arrays.copyOf(this.kindEstimate, var3 + 1);
      }

      this.kindEstimate[var3] = Math.max((double)var4, this.kindEstimate[var3] * 0.95);
      return var4;
   }

   public boolean overdue() {
      return this.time.getAsLong() >= (this.spare.getAsBoolean() ? this.deadline : this.busyDeadline);
   }

   public long spent(long var1) {
      long var3 = this.time.getAsLong() - var1;
      this.usedThisTick += var3;
      this.maxTickNanos = Math.max(this.maxTickNanos, this.usedThisTick);
      return var3;
   }

   public void record(long var1) {
      this.lateStart = false;
      this.estimate = Math.max((double)var1, this.estimate * 0.95);
      this.largest = Math.max(this.largest, var1);
      this.usedThisTick += var1;
      this.maxTickNanos = Math.max(this.maxTickNanos, this.usedThisTick);
      if (!this.worked) {
         this.ticksWorked++;
      }

      this.worked = true;
      this.maxUnitsPerTick = Math.max(this.maxUnitsPerTick, ++this.unitsThisTick);
      this.units++;
   }

   public int unitsLastTick() {
      return this.unitsLastTick;
   }

   public long estimateNanos() {
      return (long)this.estimate;
   }

   public long largestRecentNanos() {
      return Math.max(this.largest, this.largestBefore);
   }

   public long usedThisTickNanos() {
      return this.usedThisTick;
   }

   public boolean workedThisTick() {
      return this.worked;
   }

   public long maxTickNanos() {
      return this.maxTickNanos;
   }

   public int maxUnitsPerTick() {
      return this.maxUnitsPerTick;
   }

   public int units() {
      return this.units;
   }

   public int ticksWorked() {
      return this.ticksWorked;
   }
}
