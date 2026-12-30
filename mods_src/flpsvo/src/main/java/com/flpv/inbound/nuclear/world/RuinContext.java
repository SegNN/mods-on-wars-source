package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.WorldNoise;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.LongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class RuinContext {
   final Detonation d;
   private final ConcurrentHashMap<Long, Blast> blasts = new ConcurrentHashMap<>();
   private final Long2ObjectLinkedOpenHashMap<ChunkShot> shots = new Long2ObjectLinkedOpenHashMap();
   private final ConcurrentHashMap<Long, int[]> heights = new ConcurrentHashMap<>();
   private long appliedBytes;
   private final Long2ObjectOpenHashMap<RuinContext.Applied> applied = new Long2ObjectOpenHashMap();
   private final LongOpenHashSet planned = new LongOpenHashSet();
   private final LongOpenHashSet stood = new LongOpenHashSet();
   long used;
   final double ruinRadius;
   final WorldNoise noise;
   private final Long2ObjectOpenHashMap<RuinPlan> flashed = new Long2ObjectOpenHashMap();
   private long flashedBytes;
   private static final int PUTS_PER_WINDOW = 25;
   private final LongOpenHashSet reading = new LongOpenHashSet();
   private final LongOpenHashSet pendingWindows = new LongOpenHashSet();
   private final ConcurrentLinkedQueue<DiskShots.Read> reads = new ConcurrentLinkedQueue<>();
   private final LongOpenHashSet absent = new LongOpenHashSet();
   int windowReads;
   int windowAbsent;
   private final Long2LongOpenHashMap doneAt = new Long2LongOpenHashMap();
   private long now;
   private long shotBytes;
   static final int TASK_AGE_LIMIT = 600;
   private final Long2ObjectOpenHashMap<RuinContext.Task> tasks = new Long2ObjectOpenHashMap();
   private final LongOpenHashSet failed = new LongOpenHashSet();
   private int failures;

   RuinContext(ServerLevel var1, Detonation var2) {
      this.d = var2;
      this.noise = new WorldNoise(var1.getSeed(), var2.scale());
      this.ruinRadius = var2.ruinRadius();
   }

   @Nullable
   RuinContext.Applied applied(long var1) {
      return (RuinContext.Applied)this.applied.get(var1);
   }

   @Nullable
   ChunkShot shot(ServerLevel var1, int var2, int var3) {
      LevelChunk var4 = var1.getChunkSource().getChunkNow(var2, var3);
      long var5 = ChunkPos.asLong(var2, var3);
      if (var4 == null) {
         ChunkShot var10 = (ChunkShot)this.shots.getAndMoveToLast(var5);
         return var10 != null && var10.fromDisk() && var10.fresh() ? var10 : null;
      } else {
         RuinContext.Applied var7 = (RuinContext.Applied)this.applied.get(var5);
         ChunkShot var8 = (ChunkShot)this.shots.getAndMoveToLast(var5);
         if (var8 == null || !var8.current(var4, var7)) {
            RuinPlan var9 = (RuinPlan)this.flashed.get(var5);
            this.putShot(var5, var8 = ChunkShot.take(var4, var7, var9, var9 == null && var7 == null && FlashScorch.marked(var4, this.d.id())));
         }

         return var8;
      }
   }

   @Nullable
   RuinPlan flashed(long var1) {
      return (RuinPlan)this.flashed.get(var1);
   }

   boolean beforeFlash(ServerLevel var1, LevelChunk var2) {
      ChunkPos var3 = var2.getPos();
      this.captureHeights(var1, var3.x, var3.z);
      ChunkShot var4 = (ChunkShot)this.shots.getAndMoveToLast(var3.toLong());
      return var4 != null && !var4.fromDisk() && var4.current(var2, (RuinContext.Applied)this.applied.get(var3.toLong()));
   }

   void flashed(LevelChunk var1, RuinPlan var2, boolean var3) {
      long var4 = var1.getPos().toLong();
      RuinPlan var6 = (RuinPlan)this.flashed.put(var4, var2);
      this.flashedBytes = this.flashedBytes + (var2.bytes() - (var6 == null ? 0L : var6.bytes()));
      ChunkShot var7 = (ChunkShot)this.shots.getAndMoveToLast(var4);
      if (var7 != null) {
         if (var3) {
            var7.relive(var1, var2);
         } else {
            this.dropShot(var4);
         }
      }
   }

   RuinContext.Grid flashGrid(ServerLevel var1, ChunkPos var2, boolean var3) {
      ChunkShot[] var4 = new ChunkShot[25];

      for (int var5 = -1; var5 <= 1; var5++) {
         for (int var6 = -1; var6 <= 1; var6++) {
            if (var1.getChunkSource().getChunkNow(var2.x + var6, var2.z + var5) != null) {
               var4[(var5 + 2) * 5 + var6 + 2] = this.shot(var1, var2.x + var6, var2.z + var5);
            }
         }
      }

      this.captureBand(var1, var2);
      RuinPlanner.ensureOwnStates();
      Blast.PropsView var7 = var3 ? Blast.publish() : Blast.SERVER;
      return new RuinContext.Grid(
         this,
         var2,
         var1.getMinBuildHeight(),
         var1.getMaxBuildHeight(),
         var4,
         var7,
         (Boolean)InboundConfig.SERVER.nukeBlockDamage.get(),
         (Boolean)InboundConfig.SERVER.nukeTreeFall.get(),
         false
      );
   }

   void putDisk(ServerLevel var1, DiskShots.Read var2) {
      long var3 = var2.pos().toLong();
      ChunkShot var5 = (ChunkShot)this.shots.getAndMoveToLast(var3);
      if (var5 == null || var5.fromDisk() || var1.getChunkSource().getChunkNow(var2.pos().x, var2.pos().z) == null) {
         DiskShots.Read var6 = var2.primed(Blast.SERVER);
         RuinContext.Applied var7 = (RuinContext.Applied)this.applied.get(var3);
         RuinPlan var8 = (RuinPlan)this.flashed.get(var3);
         this.putShot(var3, ChunkShot.fromDisk(var6, var7, var8, var8 == null && var7 == null && FlashScorch.marks(var6.flashLayer(), this.d.id())));
         this.putHeights(var3, var6.motion());
      }
   }

   boolean shotAvailable(ServerLevel var1, long var2) {
      if (var1.getChunkSource().getChunkNow(ChunkPos.getX(var2), ChunkPos.getZ(var2)) != null) {
         return true;
      } else {
         ChunkShot var4 = (ChunkShot)this.shots.getAndMoveToLast(var2);
         return var4 != null && var4.fromDisk() && var4.fresh();
      }
   }

   int requestWindow(ServerLevel var1, ChunkPos var2) {
      return this.requestWindow(var1, var2, RuinWorkers.Priority.NEAR);
   }

   int requestWindow(ServerLevel var1, ChunkPos var2, RuinWorkers.Priority var3) {
      this.pendingWindows.add(var2.toLong());
      int var5 = 0;

      DiskShots.Read var4;
      while ((var4 = this.reads.peek()) != null && (var5 == 0 || var5 + var4.cost() <= 25)) {
         this.reads.poll();
         long var6 = var4.pos().toLong();
         this.reading.remove(var6);
         this.windowReads++;
         if (var4.skip() != null) {
            if (this.absent.add(var6)) {
               this.windowAbsent++;
            }
         } else {
            this.putDisk(var1, var4);
         }

         var5 += var4.cost();
      }

      var5 = 0;
      DiskShots.Format var12 = null;

      for (int var7 = -2; var7 <= 2; var7++) {
         for (int var8 = -2; var8 <= 2; var8++) {
            long var9 = ChunkPos.asLong(var2.x + var8, var2.z + var7);
            if (!this.absent.contains(var9) && !this.shotAvailable(var1, var9)) {
               var5++;
               if (this.reading.add(var9)) {
                  if (var12 == null) {
                     var12 = DiskShots.Format.of(var1);
                  }

                  DiskShots.read(var12, new ChunkPos(var9), var3).thenAccept(this.reads::add);
               }
            }
         }
      }

      return var5;
   }

   void noPlan(long var1) {
      if (this.planned.add(var1)) {
         ChunkPos var3 = new ChunkPos(var1);
         forget(var3, 1, this.planned, var1x -> this.blasts.remove(var1x));
         forget(var3, 2, this.planned, this::dropShot);
      }
   }

   void markNoPlan(long var1) {
      this.planned.add(var1);
   }

   long doneAt(long var1) {
      return this.doneAt.getOrDefault(var1, -1L);
   }

   private void putShot(long var1, ChunkShot var3) {
      ChunkShot var4 = (ChunkShot)this.shots.putAndMoveToLast(var1, var3);
      this.shotBytes = this.shotBytes + (var3.bytes - (var4 == null ? 0L : var4.bytes));
   }

   void dropShot(long var1) {
      ChunkShot var3 = (ChunkShot)this.shots.remove(var1);
      if (var3 != null) {
         this.shotBytes = this.shotBytes - var3.bytes;
      }
   }

   void trimShots(long var1, WorkClock var3) {
      long var4 = Math.max(0L, this.shotBytes - var1);
      int var6 = this.shots.size();

      while (this.shotBytes > var4 && var6-- > 0 && !this.shots.isEmpty() && var3.canStart()) {
         long var7 = var3.begin();

         try {
            long var9 = this.shots.firstLongKey();
            boolean var11 = false;
            int var12 = ChunkPos.getX(var9);
            int var13 = ChunkPos.getZ(var9);

            for (int var14 = -2; !var11 && var14 <= 2; var14++) {
               for (int var15 = -2; !var11 && var15 <= 2; var15++) {
                  var11 = this.tasks.containsKey(ChunkPos.asLong(var12 + var14, var13 + var15))
                     || this.pendingWindows.contains(ChunkPos.asLong(var12 + var14, var13 + var15));
               }
            }

            if (var11) {
               this.shots.getAndMoveToLast(var9);
            } else {
               this.dropShot(var9);
               this.blasts.remove(var9);
            }
         } finally {
            var3.end(var7);
         }
      }
   }

   void dropShotsForTest() {
      this.shots.clear();
      this.shotBytes = 0L;
      this.blasts.clear();
   }

   boolean hasShot(long var1) {
      return this.shots.containsKey(var1);
   }

   int shotCount() {
      return this.shots.size();
   }

   void putHeights(long var1, int[] var3) {
      this.heights.putIfAbsent(var1, var3);
   }

   private void captureHeights(ServerLevel var1, int var2, int var3) {
      long var4 = ChunkPos.asLong(var2, var3);
      if (!this.heights.containsKey(var4)) {
         LevelChunk var6 = var1.getChunkSource().getChunkNow(var2, var3);
         if (var6 != null) {
            RuinContext.Applied var7 = (RuinContext.Applied)this.applied.get(var4);
            int[] var8 = new int[256];

            for (int var9 = 0; var9 < 256; var9++) {
               int var10 = var6.getHeight(Types.MOTION_BLOCKING, var9 & 15, var9 >> 4) + 1;
               var8[var9] = var7 == null ? var10 : Math.max(var10, var7.motion[var9]);
            }

            this.heights.put(var4, var8);
         }
      }
   }

   private void captureBand(ServerLevel var1, ChunkPos var2) {
      int var3 = Mth.floor(this.d.burst().x) >> 4;
      int var4 = Mth.floor(this.d.burst().z) >> 4;
      int var5 = Math.max(Math.abs(var2.x - var3), Math.abs(var2.z - var4));

      for (int var6 = 0; var6 <= var5; var6++) {
         int var7 = var3 + (int)Math.round((double)(var2.x - var3) * var6 / Math.max(1, var5));
         int var8 = var4 + (int)Math.round((double)(var2.z - var4) * var6 / Math.max(1, var5));

         for (int var9 = -1; var9 <= 1; var9++) {
            for (int var10 = -1; var10 <= 1; var10++) {
               this.captureHeights(var1, var7 + var9, var8 + var10);
            }
         }
      }
   }

   private int height(int var1, int var2, int var3) {
      int[] var4 = this.heights.get(ChunkPos.asLong(var1 >> 4, var2 >> 4));
      return var4 == null ? var3 : var4[(var2 & 15) << 4 | var1 & 15];
   }

   double lit(BlockPos var1, int var2) {
      Vec3 var3 = Vec3.atCenterOf(var1).add(0.0, 0.5, 0.0);
      return ThermalShadow.visible(this.d.burst(), var3, (var2x, var3x) -> this.height(var2x, var3x, var2)) ? this.d.fluence(var3) : 0.0;
   }

   boolean sees(Vec3 var1, int var2) {
      return ThermalShadow.visible(this.d.burst(), var1, (var2x, var3) -> this.height(var2x, var3, var2));
   }

   long retainedBytes() {
      long var1 = this.shotBytes() + this.applied.size() * 640L + (this.planned.size() + this.stood.size()) * 32L;
      return var1 + this.appliedBytes;
   }

   long shotBytes() {
      return this.shotBytes + this.heights.size() * 1100L + this.flashedBytes;
   }

   RuinContext.Grid grid(ServerLevel var1, ChunkPos var2, boolean var3) {
      ChunkShot[] var4 = new ChunkShot[25];

      for (int var5 = -2; var5 <= 2; var5++) {
         for (int var6 = -2; var6 <= 2; var6++) {
            var4[(var5 + 2) * 5 + var6 + 2] = this.shot(var1, var2.x + var6, var2.z + var5);
         }
      }

      this.captureBand(var1, var2);
      RuinPlanner.ensureOwnStates();
      Blast.PropsView var7 = var3 ? Blast.publish() : Blast.SERVER;
      return new RuinContext.Grid(
         this,
         var2,
         var1.getMinBuildHeight(),
         var1.getMaxBuildHeight(),
         var4,
         var7,
         (Boolean)InboundConfig.SERVER.nukeBlockDamage.get(),
         (Boolean)InboundConfig.SERVER.nukeTreeFall.get(),
         false
      );
   }

   RuinContext.Grid cachedGridForTest(ServerLevel var1, ChunkPos var2) {
      ChunkShot[] var3 = new ChunkShot[25];

      for (int var4 = -2; var4 <= 2; var4++) {
         for (int var5 = -2; var5 <= 2; var5++) {
            var3[(var4 + 2) * 5 + var5 + 2] = (ChunkShot)this.shots.getAndMoveToLast(ChunkPos.asLong(var2.x + var5, var2.z + var4));
         }
      }

      this.captureBand(var1, var2);
      RuinPlanner.ensureOwnStates();
      return new RuinContext.Grid(
         this,
         var2,
         var1.getMinBuildHeight(),
         var1.getMaxBuildHeight(),
         var3,
         Blast.publish(),
         (Boolean)InboundConfig.SERVER.nukeBlockDamage.get(),
         (Boolean)InboundConfig.SERVER.nukeTreeFall.get(),
         false
      );
   }

   RuinContext.Grid scorchGrid(ServerLevel var1, ChunkShot var2, Blast.PropsView var3) {
      ChunkShot[] var4 = new ChunkShot[25];
      var4[12] = var2;
      return new RuinContext.Grid(
         this,
         var2.pos(),
         var1.getMinBuildHeight(),
         var1.getMaxBuildHeight(),
         var4,
         var3,
         (Boolean)InboundConfig.SERVER.nukeBlockDamage.get(),
         (Boolean)InboundConfig.SERVER.nukeTreeFall.get(),
         false
      );
   }

   boolean blastsReady(ServerLevel var1, ChunkPos var2) {
      this.pendingWindows.add(var2.toLong());
      RuinContext.Grid var3 = this.grid(var1, var2, false);

      for (int var4 = 0; var4 < 9; var4++) {
         int var5 = var4 % 3 - 1;
         int var6 = var4 / 3 - 1;
         if (var3.at(var5, var6) != null && !var3.hasBlast(var5, var6)) {
            var3.blast(var5, var6);
            return false;
         }
      }

      return true;
   }

   boolean submit(ServerLevel var1, LevelChunk var2) {
      return this.submit(var1, var2, RuinWorkers.Priority.NEAR);
   }

   boolean submit(ServerLevel var1, LevelChunk var2, RuinWorkers.Priority var3) {
      return this.submit(var1, var2.getPos(), System.identityHashCode(var2), var3);
   }

   boolean submitDisk(ServerLevel var1, ChunkPos var2) {
      return this.submit(var1, var2, 0, RuinWorkers.Priority.FAR);
   }

   private boolean submit(ServerLevel var1, ChunkPos var2, int var3, RuinWorkers.Priority var4) {
      long var5 = var2.toLong();
      if (this.tasks.containsKey(var5)) {
         return true;
      } else if (RuinWorkers.admit(var4) && (var4 == RuinWorkers.Priority.SEEN || this.tasks.size() < 2 * RuinWorkers.capacity())) {
         RuinContext.Grid var7 = this.grid(var1, var2, true);
         if (var7.at(0, 0) == null) {
            throw new IllegalStateException("no snapshot of chunk " + var2);
         } else {
            this.tasks.put(var5, new RuinContext.Task(RuinWorkers.submit(() -> {
               RuinWorkers.checkStop();
               Collapse var1x = Collapse.solve(var7);
               RuinWorkers.checkStop();
               return RuinPlanner.finish(var7, var1x);
            }, var4), var3, var1.getGameTime(), var4));
            this.pendingWindows.remove(var5);
            return true;
         }
      } else {
         return false;
      }
   }

   boolean running(long var1) {
      return this.tasks.containsKey(var1);
   }

   void promote(long var1, RuinWorkers.Priority var3) {
      RuinContext.Task var4 = (RuinContext.Task)this.tasks.get(var1);
      if (var4 != null && var4.priority.compareTo(var3) > 0) {
         Future var5 = RuinWorkers.promote(var4.future, var3);
         if (var5 != null) {
            this.tasks.put(var1, new RuinContext.Task(var5, var4.chunkId, var4.since, var3));
         }
      }
   }

   int tasks() {
      return this.tasks.size();
   }

   boolean done(long var1) {
      RuinContext.Task var3 = (RuinContext.Task)this.tasks.get(var1);
      return var3 != null && var3.future.isDone();
   }

   boolean failed(long var1) {
      return this.failed.contains(var1);
   }

   void planOnServer(long var1) {
      this.failed.add(var1);
   }

   void expire(long var1) {
      this.now = var1;
      if (!this.tasks.isEmpty()) {
         ObjectIterator var3 = this.tasks.long2ObjectEntrySet().fastIterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            RuinContext.Task var5 = (RuinContext.Task)var4.getValue();
            if (!var5.future.isDone()) {
               if (!RuinWorkers.started(var5.future)) {
                  if (var5.since != var1) {
                     var4.setValue(new RuinContext.Task(var5.future, var5.chunkId, var1, var5.priority));
                  }
               } else if (var1 - var5.since >= 600L) {
                  var5.future.cancel(true);
                  var3.remove();
                  this.failed.add(var4.getLongKey());
                  RuinWorkers.expired();
                  Inbound.LOG
                     .warn(
                        "Ruins for detonation #{}: background plan for chunk {} not ready in {} ticks — abandoned, building on the server thread",
                        new Object[]{this.d.id(), new ChunkPos(var4.getLongKey()), 600}
                     );
               }
            }
         }
      }
   }

   @Nullable
   RuinPlan collect(ServerLevel var1, LevelChunk var2) {
      RuinContext.Task var3 = (RuinContext.Task)this.tasks.get(var2.getPos().toLong());
      if (var3 != null && var3.chunkId != 0 && var3.future.isDone() && System.identityHashCode(var2) != var3.chunkId) {
         this.tasks.remove(var2.getPos().toLong());
         this.submit(var1, var2, var3.priority);
         return null;
      } else {
         return this.collect(var2.getPos());
      }
   }

   @Nullable
   RuinPlan collect(ChunkPos var1) {
      long var2 = var1.toLong();
      RuinContext.Task var4 = (RuinContext.Task)this.tasks.get(var2);
      if (var4 != null && var4.future.isDone()) {
         this.tasks.remove(var2);

         RuinPlan var5;
         try {
            var5 = var4.future.get();
         } catch (ExecutionException var7) {
            this.failed.add(var2);
            if (this.failures++ < 3) {
               Inbound.LOG
                  .error(
                     "Ruins for detonation #{}: background plan for chunk {} failed; building on the server thread",
                     new Object[]{this.d.id(), var1, var7.getCause()}
                  );
            }

            return null;
         } catch (InterruptedException | CancellationException var8) {
            return null;
         }

         this.planned(var1);
         this.doneAt.put(var2, this.now);
         return var5;
      } else {
         return null;
      }
   }

   void forget(long var1) {
      this.pendingWindows.remove(var1);
      RuinContext.Task var3 = (RuinContext.Task)this.tasks.get(var1);
      if (var3 != null && var3.chunkId != 0) {
         this.tasks.remove(var1);
         var3.future.cancel(false);
      }

      this.dropShot(var1);
   }

   void cancelTasks() {
      ObjectIterator var1 = this.tasks.values().iterator();

      while (var1.hasNext()) {
         RuinContext.Task var2 = (RuinContext.Task)var1.next();
         var2.future.cancel(false);
      }

      this.tasks.clear();
      this.pendingWindows.clear();
   }

   void planned(ChunkPos var1) {
      this.pendingWindows.remove(var1.toLong());
      this.planned.add(var1.toLong());
      forget(var1, 1, this.planned, var1x -> this.blasts.remove(var1x));
      forget(var1, 2, this.planned, this::dropShot);
   }

   void applied(LevelChunk var1, RuinPlan var2, short[] var3) {
      ChunkPos var4 = var1.getPos();
      RuinContext.Applied var5 = (RuinContext.Applied)this.applied.put(var4.toLong(), new RuinContext.Applied(var2, var3));
      this.appliedBytes = this.appliedBytes + (var2.bytes() - (var5 != null && var5.plan != null ? var5.plan.bytes() : 0L));
      this.finished(var4);
   }

   void finished(ChunkPos var1) {
      this.pendingWindows.remove(var1.toLong());
      this.planned.add(var1.toLong());
      this.stood.add(var1.toLong());
      forget(var1, 1, this.stood, var1x -> this.blasts.remove(var1x));
      forget(var1, 2, this.stood, this::dropShot);
      forget(var1, 2, this.stood, var1x -> {
         RuinContext.Applied var3 = (RuinContext.Applied)this.applied.get(var1x);
         if (var3 != null && var3.plan != null) {
            this.appliedBytes = this.appliedBytes - var3.plan.bytes();
            this.applied.put(var1x, new RuinContext.Applied((RuinPlan)null, var3.motion));
         }

         RuinPlan var4 = (RuinPlan)this.flashed.remove(var1x);
         if (var4 != null) {
            this.flashedBytes = this.flashedBytes - var4.bytes();
         }
      });
   }

   private static void forget(ChunkPos var0, int var1, LongOpenHashSet var2, LongConsumer var3) {
      for (int var4 = -var1; var4 <= var1; var4++) {
         for (int var5 = -var1; var5 <= var1; var5++) {
            int var6 = var0.x + var4;
            int var7 = var0.z + var5;
            boolean var8 = true;

            for (int var9 = -var1; var8 && var9 <= var1; var9++) {
               for (int var10 = -var1; var8 && var10 <= var1; var10++) {
                  var8 = var2.contains(ChunkPos.asLong(var6 + var9, var7 + var10));
               }
            }

            if (var8) {
               var3.accept(ChunkPos.asLong(var6, var7));
            }
         }
      }
   }

   record Applied(@Nullable RuinPlan plan, short[] motion) {
   }

   record Grid(
      RuinContext ctx, ChunkPos centre, int minY, int maxY, ChunkShot[] shots, Blast.PropsView view, boolean blockDamage, boolean treeFall, boolean fires
   ) {
      static final int R = 2;
      static final int SIDE = 5;

      @Nullable
      ChunkShot at(int var1, int var2) {
         return this.shots[(var2 + 2) * 5 + var1 + 2];
      }

      ChunkShot[] window(int var1, int var2) {
         ChunkShot[] var3 = new ChunkShot[9];

         for (int var4 = 0; var4 < 9; var4++) {
            var3[var4] = this.at(var1 + var4 % 3 - 1, var2 + var4 / 3 - 1);
         }

         return var3;
      }

      RuinWindow windowOf(int var1, int var2) {
         return new RuinWindow(new ChunkPos(this.centre.x + var1, this.centre.z + var2), this.minY, this.maxY, this.window(var1, var2), this.view);
      }

      Blast blast(int var1, int var2) {
         ChunkPos var3 = new ChunkPos(this.centre.x + var1, this.centre.z + var2);
         ChunkShot[] var4 = this.window(var1, var2);
         Blast var5 = this.ctx.blasts.get(var3.toLong());
         if (var5 != null && var5.stamp().same(RuinWindow.Stamp.of(var4))) {
            return var5;
         } else {
            var5 = Blast.solve(new RuinWindow(var3, this.minY, this.maxY, var4, this.view), this.ctx.d, this.blockDamage, this.treeFall);
            this.ctx.blasts.put(var3.toLong(), var5);
            return var5;
         }
      }

      double lit(BlockPos var1) {
         return this.ctx.lit(var1, this.minY);
      }

      boolean sees(Vec3 var1) {
         return this.ctx.sees(var1, this.minY);
      }

      boolean hasBlast(int var1, int var2) {
         Blast var3 = this.ctx.blasts.get(ChunkPos.asLong(this.centre.x + var1, this.centre.z + var2));
         return var3 != null && var3.stamp().same(RuinWindow.Stamp.of(this.window(var1, var2)));
      }
   }

   private record Task(Future<RuinPlan> future, int chunkId, long since, RuinWorkers.Priority priority) {
   }
}
