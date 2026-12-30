package com.flpv.inbound.work;

import com.flpv.inbound.nuclear.world.WorkClock;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.LongToIntFunction;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.profiling.metrics.MetricCategory;

public final class ImpactTiming implements ProfilerFiller {
   final TickReserve reserve = new TickReserve();
   private final LongSupplier time;
   private ProfilerFiller previous;
   private ProfilerFiller installed;
   private BooleanSupplier savingOnly = () -> false;
   private long started;
   private long optionalStarted;
   private long optionalNanos;
   private int depth;
   private int optionalDepth = -1;
   private int chunkUnloadSections;
   private boolean unloadDebt;
   boolean earlyVisited;
   boolean active;
   WorkClock earlyClock;
   long earlyUsed;
   long earlyBudget;

   public ImpactTiming() {
      this(Util::getNanos);
   }

   public ImpactTiming(LongSupplier var1) {
      this.time = var1;
   }

   void begin(MinecraftServer var1) {
      this.begin((BooleanSupplier)(() -> false));
      this.active = true;
      this.previous = var1.getProfiler();
      this.installed = ProfilerFiller.tee(this.previous, this);
      var1.profiler = this.installed;
   }

   public void begin(BooleanSupplier var1) {
      this.savingOnly = var1;
      this.started = this.time.getAsLong();
      this.optionalNanos = 0L;
      this.depth = 0;
      this.optionalDepth = -1;
      this.chunkUnloadSections = 0;
      this.unloadDebt = false;
      this.earlyVisited = false;
      this.earlyClock = null;
      this.active = false;
      this.earlyUsed = 0L;
      this.earlyBudget = 0L;
   }

   void level(ServerLevel var1) {
      ChunkMap var2 = var1.getChunkSource().chunkMap;
      LongToIntFunction var3 = var1x -> {
         ChunkHolder var3x = var2.getUpdatingChunkIfPresent(var1x);
         return var3x == null ? 0 : 0;
      };
      this.savingOnly = () -> !hasMandatoryUnloads(var2.toDrop, var3, var2.unloadQueue);
   }

   static boolean hasMandatoryUnloads(LongSet var0, LongToIntFunction var1, Iterable<?> var2) {
      LongIterator var3 = var0.iterator();

      while (var3.hasNext()) {
         if (var1.applyAsInt(var3.nextLong()) == 0) {
            return true;
         }
      }

      int var4 = 0;

      for (Object var6 : var2) {
         if (++var4 > 2000) {
            return true;
         }
      }

      return false;
   }

   void finish(MinecraftServer var1, long var2) {
      if (var1.profiler == this.installed) {
         var1.profiler = this.previous;
      }

      this.reserve.observe(this.mandatoryNanos(var2));
      this.previous = this.installed = null;
      this.active = false;
      this.savingOnly = () -> false;
      this.earlyClock = null;
   }

   public long mandatoryNanos(long var1) {
      return Math.max(0L, this.time.getAsLong() - this.started - this.optionalNanos - var1);
   }

   public long optionalNanos() {
      return this.optionalNanos;
   }

   public int chunkUnloadSections() {
      return this.chunkUnloadSections;
   }

   public boolean hasUnloadDebt() {
      return this.unloadDebt;
   }

   public void push(String var1) {
      this.depth++;
      if (this.optionalDepth < 0 && "chunk_unload".equals(var1)) {
         this.chunkUnloadSections++;
         if (this.savingOnly.getAsBoolean()) {
            this.optionalDepth = this.depth;
            this.optionalStarted = this.time.getAsLong();
         } else {
            this.unloadDebt = true;
         }
      }
   }

   public void push(Supplier<String> var1) {
      this.depth++;
   }

   public void pop() {
      if (this.optionalDepth >= 0 && this.depth == this.optionalDepth) {
         this.optionalNanos = this.optionalNanos + (this.time.getAsLong() - this.optionalStarted);
         this.optionalDepth = -1;
      }

      this.depth--;
   }

   public void popPush(String var1) {
      this.pop();
      this.push(var1);
   }

   public void popPush(Supplier<String> var1) {
      this.pop();
      this.push(var1);
   }

   public void startTick() {
   }

   public void endTick() {
   }

   public void markForCharting(MetricCategory var1) {
   }

   public void incrementCounter(String var1, int var2) {
   }

   public void incrementCounter(Supplier<String> var1, int var2) {
   }
}
