package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.strike.AreaLoader;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.DiskStatus;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.work.WorkScheduler;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.LongPredicate;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class NuclearPrep {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_nuclear_prep", Comparator.naturalOrder());
   static final double PSI = 5.0;
   private static final int TILE_RADIUS = 2;
   private static final int TILE = 5;
   private static final int ALL = 33554431;
   private static final int WINDOWS_REACH = 4;
   private static final int WINDOWS = 9;
   private static final int RELEASE_PER_TICK = 2;
   private static final int LOADING_TILES = 6;
   private static final int SCANS = 64;
   private static final int MIN_LEAD = 100;
   private static final int HELD_TILES = 6;
   private static final int REFRESH = 40;
   private static final int ZONE_REPORT = 600;
   private static final int ZONE_HOLD = 12000;
   static final long PLANS_CAP = 536870912L;
   private static final int READS = 64;
   private static final long READ_BYTES = 98304L;
   private static final double SAME_PLACE = 8.0;
   private long lastMeasured;
   private int heapStrikes;
   private final List<NuclearPrep.Prep> preps = new ArrayList<>();
   private final Set<Integer> failed = new HashSet<>();
   private final WorkClock clock = WorkClock.decaying(0.5);

   public int plannedChunks() {
      return this.preps.stream().mapToInt(var0 -> var0.plans.size()).sum();
   }

   public boolean idle() {
      return this.preps.isEmpty();
   }

   void forget(long var1) {
      for (NuclearPrep.Prep var4 : this.preps) {
         var4.submitted.rem(var1);
         if (var4.ruins != null && var4.detonation < 0) {
            var4.ruins.forget(var1);
         }

         var4.considered.remove(var1);
      }
   }

   private static long memory(ServerLevel var0, NuclearPrep.Prep var1) {
      return var1.planBytes + var1.ruins.shotBytes() + var1.reading.size() * 98304L + RuinWorkers.bufferBytes(var0.getHeight());
   }

   public int heldTiles() {
      return (int)this.preps
         .stream()
         .flatMap(var0 -> var0.tiles.stream())
         .filter(var0 -> var0.state == NuclearPrep.TileState.LOADING || var0.state == NuclearPrep.TileState.READY)
         .count();
   }

   public void tick(ServerLevel var1, NuclearEvents var2, ScarQueue var3, WorkClock var4) {
      long var5 = var1.getGameTime();
      long var7 = WorkScheduler.prepCapNanos();

      for (NuclearEvents.ScheduledStrike var10 : var2.scheduled()) {
         if (!(Boolean)InboundConfig.SERVER.nukeBlockDamage.get()) {
            break;
         }

         if (var10.detonateTime() - var5 >= 100L
            && !this.failed.contains(var10.id())
            && !this.preps.stream().anyMatch(var1x -> var1x.strike == var10.id())
            && !this.preps
               .stream()
               .anyMatch(
                  var1x -> var1x.geometry != null
                     && var1x.detonation < 0
                     && Math.hypot(var1x.geometry.burst().x - var10.target().x, var1x.geometry.burst().z - var10.target().z)
                        < 2.0 * heavyRadius(var1x.geometry) + 64.0
               )) {
            this.preps.add(new NuclearPrep.Prep(var10.id(), var10.detonateTime()));
         }
      }

      this.clock.start(Math.max(1000000L, var7));
      Iterator var15 = this.preps.iterator();

      while (var15.hasNext()) {
         NuclearPrep.Prep var16 = (NuclearPrep.Prep)var15.next();

         try {
            if (var16.draining) {
               var16.plans.clear();
               var16.lods.clear(var1);
               if (var16.ruins != null && var16.detonation < 0) {
                  var16.ruins.cancelTasks();
               }

               if (releaseSome(var1, var16, 2) == 0) {
                  var15.remove();
               }
            } else if (var16.detonation >= 0) {
               if (!var16.heapStop && this.heapTight()) {
                  stopForHeap(var16);
               }

               Detonation var17 = var2.detonations().stream().filter(var1x -> var1x.id() == var16.detonation).findFirst().orElse((Detonation)null);
               behindWave(var1, var16, var3, var17, var5, var4);
               if (var17 != null && var16.ruins != null) {
                  this.far(var1, var16, var4);
               }

               if (var17 != null) {
                  farLods(var1, var16, var17, var5);
               }

               frontLods(var1, var16, var5);
               boolean var12 = var16.tiles.stream().noneMatch(var0 -> var0.state != NuclearPrep.TileState.SKIP);
               if (var12 && !var3.hasPrepared(var16.detonation) || var5 - var16.handedOff > 12000L) {
                  zoneReport(var16, var3, var17, var5);
                  var3.dropPrepared(var16.detonation, zone(var16));
                  var16.draining = true;
               }
            } else {
               NuclearEvents.ScheduledStrike var11 = var2.scheduled()
                  .stream()
                  .filter(var1x -> var1x.id() == var16.strike)
                  .findFirst()
                  .orElse((NuclearEvents.ScheduledStrike)null);
               if (var11 == null) {
                  var16.draining = true;
               } else {
                  this.work(var1, var11, var16, var4);
               }
            }
         } catch (RuntimeException var14) {
            Inbound.LOG.error("Ruin preparation for strike #{} failed with an exception; dropped", var16.strike, var14);
            this.failed.add(var16.strike);
            if (var16.draining) {
               var15.remove();

               try {
                  release(var1, var16);
               } catch (RuntimeException var13) {
                  Inbound.LOG.error("Ruin preparation for strike #{}: tiles not released", var16.strike, var13);
               }
            } else {
               if (var16.detonation >= 0) {
                  var3.dropPrepared(var16.detonation, zone(var16));
               }

               var16.draining = true;
            }
         }
      }
   }

   private void work(ServerLevel var1, NuclearEvents.ScheduledStrike var2, NuclearPrep.Prep var3, WorkClock var4) {
      if (var3.geometry == null) {
         if (!Terrain.ready(var1, BlockPos.containing(var2.target()))) {
            return;
         }

         var3.geometry = NuclearWarhead.geometry(
            var1,
            var2.surface() ? NuclearWarhead.surfaceAt(var1, var2.target()) : var2.target(),
            var2.yieldKt(),
            var2.airBurst(),
            (float)InboundConfig.SERVER.effectsScale()
         );
         Detonation var5 = var3.geometry;
         var3.layout = CompletableFuture.supplyAsync(() -> layout(var5), Util.backgroundExecutor());
         var3.ruins = new RuinContext(var1, var3.geometry);
      }

      if (var3.layout != null) {
         NuclearPrep.Layout var8 = var3.layout.getNow((NuclearPrep.Layout)null);
         if (var8 == null) {
            return;
         }

         install(var3, var8);
      }

      long var9 = var1.getGameTime();
      if (var9 >= var3.nextRefresh) {
         var3.nextRefresh = var9 + 40L;
         refresh(var1, var3);
      }

      if (!var3.heapStop && var3.nextTodo < var3.todo.size() && this.heapTight()) {
         stopForHeap(var3);
      }

      var3.ruins.expire(var9);
      this.harvest(var1, var3, var4);
      if (!var3.heapStop && !var3.capped) {
         this.submit(var1, var3, var4);
      }

      this.far(var1, var3, var4);
      frontLods(var1, var3, var9);
      if (!var3.announced && var3.nextTodo >= var3.todo.size() && var3.submitted.isEmpty() && var3.nextFar >= var3.order.length && var3.farRunning.isEmpty()) {
         var3.announced = true;
         Runtime var7 = Runtime.getRuntime();
         Inbound.LOG
            .info(
               "Ruins for strike #{} ready: plans for loaded chunks {} (chunks loaded during flight {}), from disk {} (heavy zone {} chunks), not from disk {} (unread {}{}; {} s to detonation), plans {} MB, snapshots {} MB, background threads {} busy {} %, heap {} of {} MB",
               new Object[]{
                  var3.strike,
                  var3.nearPlans,
                  var3.everInMemory.size(),
                  var3.farPlans,
                  var3.order.length,
                  var3.farSkipped,
                  var3.unreadable.size(),
                  why(var3.unreadWhy),
                  Math.max(0L, var3.detonateTime - var9) / 20L,
                  var3.planBytes >> 20,
                  var3.ruins.shotBytes() >> 20,
                  RuinWorkers.summary(),
                  Math.round(RuinWorkers.utilisation() * 100.0),
                  var7.totalMemory() - var7.freeMemory() >> 20,
                  var7.maxMemory() >> 20
               }
            );
      }
   }

   private static String why(Object2IntOpenHashMap<String> var0) {
      StringBuilder var1 = new StringBuilder();
      var0.object2IntEntrySet()
         .stream()
         .sorted((var0x, var1x) -> Integer.compare(var1x.getIntValue(), var0x.getIntValue()))
         .forEach(var1x -> var1.append(var1.isEmpty() ? ": " : ", ").append((String)var1x.getKey()).append(' ').append(var1x.getIntValue()));
      return var1.toString();
   }

   private static void refresh(ServerLevel var0, NuclearPrep.Prep var1) {
      Detonation var2 = var1.geometry;
      double var3 = var2.ruinRadius();
      LongArrayList var5 = new LongArrayList();

      for (ChunkHolder var7 : var0.getChunkSource().chunkMap.getChunks()) {
         ChunkPos var8 = var7.getPos();
         if (!var1.considered.contains(var8.toLong()) && !(horizontal(var8, var2) > var3) && NuclearTickets.inMemory(var0, var8.toLong()) != null) {
            var1.considered.add(var8.toLong());
            var1.everInMemory.add(var8.toLong());
            var5.add(var8.toLong());
         }
      }

      if (!var5.isEmpty()) {
         LongArrayList var13 = new LongArrayList(var1.todo.subList(var1.nextTodo, var1.todo.size()));
         var13.addAll(var5);
         long[] var14 = new long[var13.size()];

         for (int var15 = 0; var15 < var14.length; var15++) {
            var14[var15] = (long)(horizontal(new ChunkPos(var13.getLong(var15)), var2) * 16.0) << 24 | var15;
         }

         Arrays.sort(var14);
         var1.todo.clear();

         for (long var11 : var14) {
            var1.todo.add(var13.getLong((int)(var11 & 16777215L)));
         }

         var1.nextTodo = 0;
      }
   }

   private static double nearest(ChunkPos var0, Detonation var1) {
      double var2 = horizontal(var0, var1);
      double var4 = var1.burst().y - var1.groundY();
      return Math.sqrt(var2 * var2 + var4 * var4);
   }

   private void harvest(ServerLevel var1, NuclearPrep.Prep var2, WorkClock var3) {
      int var4 = 0;

      while (var4 < var2.submitted.size() && this.clock.canStart() && var3.canStart()) {
         long var5 = var2.submitted.getLong(var4);
         if (!var2.ruins.done(var5)) {
            if (!var2.ruins.running(var5)) {
               var2.submitted.removeLong(var4);
            } else {
               var4++;
            }
         } else {
            var2.submitted.removeLong(var4);
            LevelChunk var7 = var1.getChunkSource().getChunkNow(ChunkPos.getX(var5), ChunkPos.getZ(var5));
            long var8 = var3.begin();

            try {
               RuinPlan var10 = var7 != null ? var2.ruins.collect(var1, var7) : var2.ruins.collect(new ChunkPos(var5));
               if (var10 != null) {
                  keep(var1, var2, var5, var10);
                  var2.nearPlans++;
               } else if (var2.ruins.running(var5)) {
                  var2.submitted.add(var5);
               }
            } catch (RuntimeException var14) {
               Inbound.LOG.error("Pre-built ruins: plan for chunk {} failed with an exception; its ruins will be built on the spot", new ChunkPos(var5), var14);
            } finally {
               this.clock.record(var3.end(var8));
            }
         }
      }
   }

   private static void keep(ServerLevel var0, NuclearPrep.Prep var1, long var2, RuinPlan var4) {
      var1.plans.put(var2, var4);
      var1.planned.add(var2);
      var1.planBytes = var1.planBytes + var4.bytes();
      if (var1.planBytes + RuinWorkers.bufferBytes(var0.getHeight()) > 536870912L && !var1.capped) {
         var1.capped = true;
         Inbound.LOG
            .warn(
               "Ruins for strike #{}: finished plans take {} MB — no more ruins are pre-built (plans {}, heavy zone chunks {})",
               new Object[]{var1.strike, var1.planBytes >> 20, var1.plans.size(), var1.order.length}
            );
      }
   }

   private void far(ServerLevel var1, NuclearPrep.Prep var2, WorkClock var3) {
      if (!var2.heapStop && (Boolean)InboundConfig.SERVER.nukeBlockDamage.get()) {
         if (var2.format == null) {
            var2.format = DiskShots.Format.of(var1);

            for (long var7 : var2.edge) {
               var2.ruins.markNoPlan(var7);
            }
         }

         DiskShots.Read var39;
         while (this.clock.canStart() && var3.canStart() && (var39 = var2.reads.poll()) != null) {
            long var40 = var39.pos().toLong();
            var2.reading.remove(var40);
            long var45 = var3.begin();

            try {
               if (var39.skip() != null) {
                  var2.unreadable.add(var40);
                  var2.unreadWhy.addTo(var39.skip().split(":", 2)[0], 1);
               } else {
                  var2.ruins.putDisk(var1, var39);
                  var2.diskShots++;
               }
            } catch (RuntimeException var35) {
               var2.unreadable.add(var40);
               Inbound.LOG.error("Pre-built ruins: snapshot of chunk {} from disk failed", var39.pos(), var35);
            } finally {
               this.clock.record(var3.end(var45));
            }
         }

         int var41 = 0;

         while (var41 < var2.farRunning.size() && this.clock.canStart() && var3.canStart()) {
            long var42 = var2.farRunning.getLong(var41);
            if (var2.ruins.running(var42) && !var2.ruins.done(var42)) {
               var41++;
            } else {
               var2.farRunning.removeLong(var41);
               if (var2.ruins.done(var42)) {
                  long var8 = var3.begin();

                  try {
                     RuinPlan var10 = var2.ruins.collect(new ChunkPos(var42));
                     if (var10 != null) {
                        keep(var1, var2, var42, var10);
                        var2.farPlans++;
                        var2.lods.offer(var42);
                     }
                  } catch (RuntimeException var33) {
                     Inbound.LOG
                        .error(
                           "Pre-built ruins: plan for chunk {} from disk failed with an exception; its ruins will be built on the spot",
                           new ChunkPos(var42),
                           var33
                        );
                  } finally {
                     this.clock.record(var3.end(var8));
                  }
               }
            }
         }

         while (var2.nextRead < var2.order.length && var2.reading.size() < 64 && memory(var1, var2) < 536870912L) {
            long var43 = var2.order[var2.nextRead];
            boolean var46 = true;

            for (int var9 = -2; var46 && var9 <= 2; var9++) {
               for (int var49 = -2; var46 && var49 <= 2; var49++) {
                  long var11 = ChunkPos.asLong(ChunkPos.getX(var43) + var9, ChunkPos.getZ(var43) + var49);
                  if (!var2.reading.contains(var11) && !var2.unreadable.contains(var11) && !var2.ruins.shotAvailable(var1, var11)) {
                     if (var2.reading.size() >= 64) {
                        var46 = false;
                     } else {
                        var2.reading.add(var11);
                        ConcurrentLinkedQueue var13 = var2.reads;
                        DiskShots.read(var2.format, new ChunkPos(var11), RuinWorkers.Priority.FAR).thenAccept(var13::add);
                     }
                  }
               }
            }

            if (!var46) {
               break;
            }

            var2.nextRead++;
         }

         while (var2.nextFar < var2.order.length && !var2.capped && this.clock.canStart() && var3.canStart()) {
            long var44 = var2.order[var2.nextFar];
            if (!var2.plans.containsKey(var44)
               && !var2.ruins.running(var44)
               && !var2.ruins.failed(var44)
               && var2.ruins.doneAt(var44) < 0L
               && readyChunk(var1, var44) == null) {
               int var47 = 0;
               boolean var48 = false;

               for (int var50 = -2; var50 <= 2; var50++) {
                  for (int var52 = -2; var52 <= 2; var52++) {
                     long var12 = ChunkPos.asLong(ChunkPos.getX(var44) + var50, ChunkPos.getZ(var44) + var52);
                     if (var2.unreadable.contains(var12) && !var2.ruins.shotAvailable(var1, var12)) {
                        var48 = true;
                     } else if (!var2.ruins.shotAvailable(var1, var12)) {
                        var47++;
                     }
                  }
               }

               if (var48) {
                  var2.farSkipped++;
                  var2.ruins.noPlan(var44);
                  var2.nextFar++;
               } else {
                  if (var47 > 0 || !RuinWorkers.admit(RuinWorkers.Priority.FAR) || var2.detonation >= 0 && RuinWorkers.inFlight() >= RuinWorkers.capacity() / 2
                     )
                   {
                     break;
                  }

                  long var51 = var3.begin();

                  try {
                     if (!var2.ruins.submitDisk(var1, new ChunkPos(var44))) {
                        break;
                     }

                     var2.farRunning.add(var44);
                     var2.nextFar++;
                  } catch (RuntimeException var37) {
                     var2.nextFar++;
                     Inbound.LOG
                        .error(
                           "Pre-built ruins: snapshots of chunk {} from disk failed with an exception; its ruins will be built on the spot",
                           new ChunkPos(var44),
                           var37
                        );
                  } finally {
                     this.clock.record(var3.end(var51));
                  }
               }
            } else {
               var2.nextFar++;
            }
         }
      }
   }

   private static void farLods(ServerLevel var0, NuclearPrep.Prep var1, Detonation var2, long var3) {
      while (var1.nextLod < var1.order.length) {
         long var5 = var1.order[var1.nextLod];
         if (ScarQueue.due(var2, new ChunkPos(var5)) <= var3) {
            FarLods.request(var0, var5, true);
            var1.nextLod++;
            continue;
         }
         break;
      }
   }

   private static void frontLods(ServerLevel var0, NuclearPrep.Prep var1, long var2) {
      if (var1.ruins != null) {
         if (var1.heapStop) {
            var1.lods.clear(var0);
         } else {
            boolean var4 = var1.capped || var1.nextFar >= var1.order.length && var1.farRunning.isEmpty();
            var1.lods.tick(var0, var1.plans, 536870912L - memory(var0, var1), var4, var2);
         }
      }
   }

   int frontClaim(ServerLevel var1, long var2, boolean var4, long var5) {
      for (NuclearPrep.Prep var8 : this.preps) {
         if (!var8.draining) {
            int var9 = var8.lods.claim(var1, var2, var4, var5);
            if (var9 != 0) {
               return var9;
            }
         }
      }

      return 0;
   }

   void loaded(long var1) {
      for (NuclearPrep.Prep var4 : this.preps) {
         var4.lods.loaded(var1);
      }
   }

   @Nullable
   long[] frontStats(int var1) {
      for (NuclearPrep.Prep var3 : this.preps) {
         if (var3.strike == var1) {
            return var3.lods.stats();
         }
      }

      return null;
   }

   @Nullable
   RuinPlan arrivedPlan(ServerLevel var1, NuclearEvents var2, long var3, long var5) {
      for (NuclearPrep.Prep var8 : this.preps) {
         if (var8.detonation >= 0 && !var8.draining) {
            RuinPlan var9 = (RuinPlan)var8.plans.get(var3);
            if (var9 != null) {
               for (Detonation var11 : var2.detonations()) {
                  if (var11.id() == var8.detonation && ScarQueue.due(var11, new ChunkPos(var3)) <= var5) {
                     return var9;
                  }
               }
            }
         }
      }

      return null;
   }

   private void submit(ServerLevel var1, NuclearPrep.Prep var2, WorkClock var3) {
      while (var2.nextTodo < var2.todo.size() && RuinWorkers.admit(RuinWorkers.Priority.NEAR) && this.clock.canStart() && var3.canStart()) {
         long var4 = var2.todo.getLong(var2.nextTodo++);
         if (!var2.plans.containsKey(var4) && !var2.ruins.running(var4)) {
            LevelChunk var6 = readyChunk(var1, var4);
            if (var6 == null) {
               var2.considered.remove(var4);
            } else {
               long var7 = var3.begin();

               try {
                  if (var2.ruins.submit(var1, var6)) {
                     var2.submitted.add(var4);
                  } else {
                     var2.nextTodo--;
                  }
               } catch (RuntimeException var13) {
                  Inbound.LOG
                     .error("Pre-built ruins: snapshots of chunk {} failed with an exception; its ruins will be built on the spot", new ChunkPos(var4), var13);
               } finally {
                  this.clock.record(var3.end(var7));
               }
            }
         }
      }
   }

   static double heavyRadius(Detonation var0) {
      double var1 = 0.0;
      double var3 = var0.radiusMax();

      for (int var5 = 0; var5 < 40; var5++) {
         double var6 = (var1 + var3) / 2.0;
         if (var0.psi(new Vec3(var0.burst().x + var6, var0.groundY() + 1.0, var0.burst().z)) >= 5.0) {
            var1 = var6;
         } else {
            var3 = var6;
         }
      }

      return var1;
   }

   private static void install(NuclearPrep.Prep var0, NuclearPrep.Layout var1) {
      var0.layout = null;
      var0.order = var1.order;
      var0.edge = var1.edge;
      var0.tiles = var1.tiles;
      var0.askedBy = var1.askedBy;
      var0.toScan = var1.toScan;
   }

   private static NuclearPrep.Layout layout(Detonation var0) {
      double var1 = heavyRadius(var0) + 16.0;
      int var3 = Mth.floor(var0.burst().x) >> 4;
      int var4 = Mth.floor(var0.burst().z) >> 4;
      int var5 = Mth.ceil(var1 / 16.0) + 1;
      LongArrayList var6 = new LongArrayList();

      for (int var7 = var3 - var5; var7 <= var3 + var5; var7++) {
         for (int var8 = var4 - var5; var8 <= var4 + var5; var8++) {
            ChunkPos var9 = new ChunkPos(var7, var8);
            if (horizontal(var9, var0) <= var1) {
               var6.add(var9.toLong());
            }
         }
      }

      long[] var26 = var6.toLongArray();
      long[] var27 = new long[var26.length];

      for (int var28 = 0; var28 < var26.length; var28++) {
         var27[var28] = (long)(horizontal(new ChunkPos(var26[var28]), var0) * 16.0) << 20 | var28;
      }

      Arrays.sort(var27);
      LongOpenHashSet var29 = new LongOpenHashSet(var26);
      LongOpenHashSet var10 = new LongOpenHashSet();

      for (long var14 : var26) {
         for (int var16 = -2; var16 <= 2; var16++) {
            for (int var17 = -2; var17 <= 2; var17++) {
               long var18 = ChunkPos.asLong(ChunkPos.getX(var14) + var16, ChunkPos.getZ(var14) + var17);
               if (!var29.contains(var18)) {
                  var10.add(var18);
               }
            }
         }
      }

      NuclearPrep.Layout var30 = new NuclearPrep.Layout(
         new long[var26.length], var10.toLongArray(), new ArrayList<>(), new Long2ObjectOpenHashMap(), new LongArrayList()
      );

      for (int var31 = 0; var31 < var26.length; var31++) {
         var30.order[var31] = var26[(int)(var27[var31] & 1048575L)];
      }

      LongOpenHashSet var32 = new LongOpenHashSet();

      for (long var35 : var30.order) {
         ChunkPos var36 = new ChunkPos(var35);
         ChunkPos var19 = new ChunkPos(Math.floorDiv(var36.x, 5) * 5 + 2, Math.floorDiv(var36.z, 5) * 5 + 2);
         if (var32.add(var19.toLong())) {
            NuclearPrep.Tile var20 = new NuclearPrep.Tile(var19);
            var30.tiles.add(var20);

            for (int var21 = -4; var21 <= 4; var21++) {
               for (int var22 = -4; var22 <= 4; var22++) {
                  long var23 = ChunkPos.asLong(var19.x + var21, var19.z + var22);
                  List<NuclearPrep.Tile> var25 = (List<NuclearPrep.Tile>)var30.askedBy.get(var23);
                  if (var25 == null) {
                     var30.askedBy.put(var23, var25 = new ArrayList<>(1));
                     var30.toScan.add(var23);
                  }

                  var25.add(var20);
               }
            }
         }
      }

      return var30;
   }

   static double horizontal(ChunkPos var0, Detonation var1) {
      double var2 = Math.max((double)var0.getMinBlockX(), Math.min(var1.burst().x, (double)(var0.getMaxBlockX() + 1)));
      double var4 = Math.max((double)var0.getMinBlockZ(), Math.min(var1.burst().z, (double)(var0.getMaxBlockZ() + 1)));
      return Math.hypot(var2 - var1.burst().x, var4 - var1.burst().z);
   }

   private static void scan(ServerLevel var0, NuclearPrep.Prep var1) {
      long[] var2;
      while ((var2 = var1.scanned.poll()) != null) {
         var1.scanning--;
         answer(var1, var2[0], var2[1] != 0L);
      }

      while (var1.nextScan < var1.toScan.size() && var1.scanning < 64) {
         long var3 = var1.toScan.getLong(var1.nextScan++);
         if (NuclearTickets.inMemory(var0, var3) != null) {
            answer(var1, var3, true);
         } else {
            var1.scanning++;
            ConcurrentLinkedQueue var5 = var1.scanned;
            DiskStatus.scan(var0, new ChunkPos(var3)).thenAccept(var3x -> var5.add(new long[]{var3, var3x == DiskStatus.State.WHOLE ? 1L : 0L}));
         }
      }
   }

   private static void answer(NuclearPrep.Prep var0, long var1, boolean var3) {
      List<NuclearPrep.Tile> var4 = (List<NuclearPrep.Tile>)var0.askedBy.get(var1);
      if (var4 != null) {
         int var5 = ChunkPos.getX(var1);
         int var6 = ChunkPos.getZ(var1);

         for (NuclearPrep.Tile var8 : var4) {
            if (!var3) {
               for (int var9 = Math.max(-2, var5 - var8.centre.x - 2); var9 <= Math.min(2, var5 - var8.centre.x + 2); var9++) {
                  for (int var10 = Math.max(-2, var6 - var8.centre.z - 2); var10 <= Math.min(2, var6 - var8.centre.z + 2); var10++) {
                     var8.partial = var8.partial | NuclearPrep.Tile.bit(var9, var10);
                  }
               }
            }

            if (--var8.unknown == 0 && var8.state == NuclearPrep.TileState.SCAN) {
               var8.state = var8.loads() == 0 ? NuclearPrep.TileState.SKIP : NuclearPrep.TileState.WAIT;
            }
         }
      }
   }

   private static void load(ServerLevel var0, NuclearPrep.Prep var1, ScarQueue var2, Detonation var3, long var4) {
      int var6 = 0;
      int var7 = 0;

      for (NuclearPrep.Tile var9 : var1.tiles) {
         if (var9.state == NuclearPrep.TileState.LOADING) {
            if (ready(var0, var9)) {
               var9.state = NuclearPrep.TileState.READY;
               var9.readyAt = var4;
            } else {
               var6++;
            }
         }

         if ((var9.state == NuclearPrep.TileState.LOADING || var9.state == NuclearPrep.TileState.READY) && !var9.resident) {
            var7++;
         }
      }

      byte var17 = 3;

      for (NuclearPrep.Tile var10 : var1.tiles) {
         if (var10.state == NuclearPrep.TileState.SCAN) {
            var17 = 1;
            break;
         }

         if (var10.state == NuclearPrep.TileState.WAIT) {
            if (var4 < var3.gameTime() + var3.arrivalTicks(nearest(new ChunkPos(var10.centre.x - 2, var10.centre.z - 2), var10, var3))) {
               var17 = 2;
               break;
            }

            int var11 = withPlan(var1, var2, var10);
            int var12 = var1.heapStop ? var11 : var10.loads();
            if (full(var0, var10.centre, var12)) {
               if (var11 == 0) {
                  var10.state = NuclearPrep.TileState.SKIP;
               } else {
                  var10.hold(var0, var1.strike, var12);
                  var10.resident = true;
                  var10.state = NuclearPrep.TileState.READY;
                  var10.heldAt = var10.readyAt = var4;
               }
            } else {
               if (var6 >= 6 || var7 >= 6) {
                  var17 = 0;
                  break;
               }

               var10.hold(var0, var1.strike, var12);
               var10.state = NuclearPrep.TileState.LOADING;
               if (NukeDiag.ON) {
                  var10.heldAt = var4;
                  long var13 = var4
                     - var3.gameTime()
                     - (long)Math.ceil(var3.arrivalTicks(nearest(new ChunkPos(var10.centre.x - 2, var10.centre.z - 2), var10, var3)));
                  var1.diagDone[5] = var1.diagDone[5] + var13;
                  var1.diagDone[7]++;
                  var1.diagDone[6] = Math.max(var1.diagDone[6], var13);
               }

               var6++;
               var7++;
            }
         }
      }

      var1.diagStops[var17]++;
   }

   private static int withPlan(NuclearPrep.Prep var0, ScarQueue var1, NuclearPrep.Tile var2) {
      int var3 = 0;

      for (int var4 = -2; var4 <= 2; var4++) {
         for (int var5 = -2; var5 <= 2; var5++) {
            if ((var2.loads() & NuclearPrep.Tile.bit(var4, var5)) != 0 && var1.pendingPlan(var0.detonation, var2.chunk(var4, var5))) {
               var3 |= NuclearPrep.Tile.bit(var4, var5);
            }
         }
      }

      return var3;
   }

   private static double nearest(ChunkPos var0, NuclearPrep.Tile var1, Detonation var2) {
      double var3 = Math.max((double)var0.getMinBlockX(), Math.min(var2.burst().x, (var1.centre.x + 2 + 1) * 16.0));
      double var5 = Math.max((double)var0.getMinBlockZ(), Math.min(var2.burst().z, (var1.centre.z + 2 + 1) * 16.0));
      double var7 = var3 - var2.burst().x;
      double var9 = var5 - var2.burst().z;
      double var11 = var2.burst().y - var2.groundY();
      return Math.sqrt(var7 * var7 + var11 * var11 + var9 * var9);
   }

   public static boolean tileFull(ServerLevel var0, ChunkPos var1) {
      return full(var0, var1, 33554431);
   }

   private static boolean full(ServerLevel var0, ChunkPos var1, int var2) {
      for (int var3 = -2; var3 <= 2; var3++) {
         for (int var4 = -2; var4 <= 2; var4++) {
            if ((var2 & NuclearPrep.Tile.bit(var3, var4)) != 0 && var0.getChunkSource().getChunkNow(var1.x + var3, var1.z + var4) == null) {
               return false;
            }
         }
      }

      return true;
   }

   private static void behindWave(ServerLevel var0, NuclearPrep.Prep var1, ScarQueue var2, @Nullable Detonation var3, long var4, WorkClock var6) {
      if (var3 != null) {
         scan(var0, var1);
         load(var0, var1, var2, var3, var4);
      } else {
         for (NuclearPrep.Tile var8 : var1.tiles) {
            if (var8.state == NuclearPrep.TileState.SCAN || var8.state == NuclearPrep.TileState.WAIT) {
               var8.state = NuclearPrep.TileState.SKIP;
            }
         }

         var1.diagStops[4]++;
      }

      releaseDone(var0, var1, var2, var6);
      if (NukeDiag.ON && var4 >= var1.nextIoReport) {
         var1.nextIoReport = var4 + 200L;
         Inbound.LOG.info("DIAG I/O #{}: {}", var1.detonation, NukeDiag.io(var0));
      }

      if (var4 >= var1.nextZoneReport) {
         var1.nextZoneReport = var4 + 600L;
         zoneReport(var1, var2, var3, var4);
         if (NukeDiag.ON) {
            diagReport(var0, var1, var2, var4);
         }
      }
   }

   private static void diagReport(ServerLevel var0, NuclearPrep.Prep var1, ScarQueue var2, long var3) {
      int[] var5 = new int[NuclearPrep.TileState.values().length];

      for (NuclearPrep.Tile var7 : var1.tiles) {
         var5[var7.state.ordinal()]++;
      }

      long[] var19 = var1.diagStops;
      long[] var20 = var1.diagDone;
      long var8 = Math.max(1L, var20[0]);
      Inbound.LOG
         .info(
            "DIAG zone #{}: tiles SCAN {}, SKIP {}, WAIT {}, LOADING {}, READY {}; headers read {} of {} (in flight {}); intake stalled, ticks — slots {}, disk reply {}, wave {}, nothing to take {}, detonation forgotten {}; released {}: ticket→full avg {} (max {}), full→released {} ({}), wave→ticket {} ({}); holds for tiles {}, tile releases refused (too few holds) {}",
            new Object[]{
               var1.detonation,
               var5[0],
               var5[1],
               var5[2],
               var5[3],
               var5[4],
               var1.nextScan - var1.scanning,
               var1.toScan.size(),
               var1.scanning,
               var19[0],
               var19[1],
               var19[2],
               var19[3],
               var19[4],
               var20[0],
               var20[1] / var8,
               var20[2],
               var20[3] / var8,
               var20[4],
               var20[5] / Math.max(1L, var20[7]),
               var20[6],
               var2.tileHoldsDiag(),
               var1.diagRefused
            }
         );
      Arrays.fill(var19, 0L);

      for (NuclearPrep.Tile var11 : var1.tiles) {
         if (var11.state == NuclearPrep.TileState.LOADING) {
            int var21 = 0;

            for (int var22 = -2; var22 <= 2; var22++) {
               for (int var23 = -2; var23 <= 2; var23++) {
                  if ((var11.held & NuclearPrep.Tile.bit(var22, var23)) != 0
                     && !Terrain.ready(var0, var11.centre.x + var22, var11.centre.z + var23)) {
                     var21++;
                  }
               }
            }

            Inbound.LOG
               .info(
                  "DIAG tile {} loading for {} ticks: {} of {} chunks not full",
                  new Object[]{var11.centre, var3 - var11.heldAt, var21, Integer.bitCount(var11.held)}
               );
         } else if (var11.state == NuclearPrep.TileState.READY) {
            TreeMap<String, Integer> var12 = new TreeMap<>();
            String var13 = null;

            for (int var14 = -2; var14 <= 2; var14++) {
               for (int var15 = -2; var15 <= 2; var15++) {
                  if ((var11.held & NuclearPrep.Tile.bit(var14, var15)) != 0) {
                     long var16 = var11.chunk(var14, var15);
                     String var18 = var2.diagState(var16, var3);
                     if (var18 == null && var2.pendingPlan(var1.detonation, var16)) {
                        var18 = "finished plan, no queued work";
                     }

                     if (var18 != null) {
                        var12.merge(var18, 1, Integer::sum);
                        if (var13 == null) {
                           var13 = new ChunkPos(var16) + " — " + var18;
                        }
                     }
                  }
               }
            }

            Inbound.LOG
               .info(
                  "DIAG tile {} ready for {} ticks (loaded in {}): held by {}{}",
                  new Object[]{
                     var11.centre,
                     var3 - var11.readyAt,
                     var11.readyAt - var11.heldAt,
                     var12.isEmpty() ? "nothing" : var12,
                     var13 == null ? "" : "; e.g. " + var13
                  }
               );
         }
      }

      Inbound.LOG.info("DIAG ruin queue: {}", NukeDiag.takeWaits());
   }

   private static void zoneReport(NuclearPrep.Prep var0, ScarQueue var1, @Nullable Detonation var2, long var3) {
      int var5 = 0;

      for (long var9 : var0.order) {
         if (var1.ruined(var0.detonation, var9)) {
            var5++;
         }
      }

      Inbound.LOG
         .info(
            "Detonation #{}: zone behind the wave — {} of {} chunks done, tiles held {}",
            new Object[]{var0.detonation, var5, var0.order.length, heldTiles(var0)}
         );
      if (var2 != null && var0.farAtDetonation != null && var0.ruins != null) {
         int var24 = 0;
         int var25 = 0;
         int var26 = 0;
         int var27 = 0;
         int var10 = 0;
         long var11 = 0L;
         long var13 = 0L;

         for (long var18 : var0.farAtDetonation) {
            long var20 = var2.gameTime() + (long)Math.ceil(var2.arrivalTicks(nearest(new ChunkPos(var18), var2)));
            if (var20 <= var3) {
               var24++;
               long var22 = var0.ruins.doneAt(var18);
               if (var22 >= 0L && var22 <= var20) {
                  var25++;
               } else if (var22 >= 0L) {
                  var26++;
                  var11 += var22 - var20;
                  var13 = Math.max(var13, var22 - var20);
               } else if (var0.unreadable.contains(var18)) {
                  var10++;
               } else {
                  var27++;
               }
            }
         }

         Inbound.LOG
            .info(
               "Detonation #{}: far rings: ready for the wave {} of {} (after the wave {}: avg {} ticks late, max {}; no plan yet {}, not from disk {}; wave still ahead for {})",
               new Object[]{var0.detonation, var25, var24, var26, var26 == 0 ? 0L : var11 / var26, var13, var27, var10, var0.farAtDetonation.length - var24}
            );
      }
   }

   private static boolean ready(ServerLevel var0, NuclearPrep.Tile var1) {
      for (int var2 = -2; var2 <= 2; var2++) {
         for (int var3 = -2; var3 <= 2; var3++) {
            if ((var1.held & NuclearPrep.Tile.bit(var2, var3)) != 0 && !Terrain.ready(var0, var1.centre.x + var2, var1.centre.z + var3)) {
               return false;
            }
         }
      }

      return true;
   }

   private boolean heapTight() {
      HeapWatch var1 = HeapWatch.get();
      long var2 = var1.measured();
      if (var2 != this.lastMeasured) {
         this.lastMeasured = var2;
         long var4 = var1.live();
         this.heapStrikes = HeapWatch.strikes(this.heapStrikes, var4, var1.limit());
         if (NukeDiag.ON) {
            Inbound.LOG
               .info(
                  "DIAG heap: {} after GC {} MB of {}, consecutive over the limit {}",
                  new Object[]{var1.available() ? "old generation" : "heap", var4 >> 20, Runtime.getRuntime().maxMemory() >> 20, this.heapStrikes}
               );
         }
      }

      return this.heapStrikes >= 2;
   }

   void stopAllForHeap() {
      for (NuclearPrep.Prep var2 : this.preps) {
         if (!var2.heapStop && !var2.draining) {
            stopForHeap(var2);
         }
      }
   }

   private static void stopForHeap(NuclearPrep.Prep var0) {
      Runtime var1 = Runtime.getRuntime();
      Inbound.LOG
         .warn(
            "Ruins for strike #{}: heap after GC {} of {} MB — no more ruins are pre-built (plans {}, heavy zone chunks {})",
            new Object[]{var0.strike, HeapWatch.get().live() >> 20, var1.maxMemory() >> 20, var0.plans.size(), var0.order.length}
         );
      var0.heapStop = true;
   }

   @Nullable
   private static LevelChunk readyChunk(ServerLevel var0, long var1) {
      ChunkPos var3 = new ChunkPos(var1);
      return NuclearTickets.neighbourhoodLoaded(var0, var3, 2) ? var0.getChunkSource().getChunkNow(var3.x, var3.z) : null;
   }

   @Nullable
   NuclearPrep.Handoff handOff(ServerLevel var1, Detonation var2, long var3) {
      Iterator var5 = this.preps.iterator();

      NuclearPrep.Prep var6;
      while (true) {
         if (!var5.hasNext()) {
            return null;
         }

         var6 = (NuclearPrep.Prep)var5.next();
         if (preparedFor(var6, var2)) {
            if (var6.layout == null) {
               break;
            }

            try {
               install(var6, var6.layout.join());
               break;
            } catch (RuntimeException var8) {
               Inbound.LOG.error("Ruin preparation for strike #{} failed with an exception; dropped", var6.strike, var8);
               this.failed.add(var6.strike);
               var6.draining = true;
            }
         }
      }

      var6.detonation = var2.id();
      var6.handedOff = var3;
      var6.farAtDetonation = Arrays.stream(var6.order)
         .filter(var1x -> var1.getChunkSource().getChunkNow(ChunkPos.getX(var1x), ChunkPos.getZ(var1x)) == null)
         .toArray();
      Inbound.LOG
         .info(
            "Detonation #{}: pre-built ruins — plans for loaded chunks {} (chunks loaded during flight {}), still building {}; from disk {} (zone chunks not loaded at detonation {}), still building {}, not from disk {}; background threads {}",
            new Object[]{
               var2.id(),
               var6.nearPlans,
               var6.everInMemory.size(),
               var6.submitted.size(),
               var6.farPlans,
               var6.farAtDetonation.length,
               var6.farRunning.size(),
               var6.farSkipped,
               RuinWorkers.summary()
            }
         );
      var6.nextZoneReport = var3 + 600L;
      var6.lods.handOff(var2);
      return new NuclearPrep.Handoff(var6.plans, var6.planned.toLongArray(), var6.ruins);
   }

   Detonation planned(Detonation var1) {
      for (NuclearPrep.Prep var3 : this.preps) {
         if (preparedFor(var3, var1)) {
            return var3.geometry;
         }
      }

      return var1;
   }

   private static boolean preparedFor(NuclearPrep.Prep var0, Detonation var1) {
      Detonation var2 = var0.geometry;
      return var0.detonation < 0
         && !var0.draining
         && var2 != null
         && var2.yieldKt() == var1.yieldKt()
         && var2.surface() == var1.surface()
         && var2.scale() == var1.scale()
         && var2.burst().distanceTo(var1.burst()) <= 8.0;
   }

   private static LongPredicate zone(NuclearPrep.Prep var0) {
      return new LongOpenHashSet(var0.order)::contains;
   }

   private static int heldTiles(NuclearPrep.Prep var0) {
      int var1 = 0;

      for (NuclearPrep.Tile var3 : var0.tiles) {
         if (var3.state == NuclearPrep.TileState.LOADING || var3.state == NuclearPrep.TileState.READY) {
            var1++;
         }
      }

      return var1;
   }

   private static void releaseDone(ServerLevel var0, NuclearPrep.Prep var1, ScarQueue var2, WorkClock var3) {
      int var4 = 0;

      for (NuclearPrep.Tile var6 : var1.tiles) {
         if (var4 >= 2 || !var3.canStart()) {
            return;
         }

         if (var6.state == NuclearPrep.TileState.READY) {
            boolean var7 = true;
            int var8 = 0;

            for (int var9 = -2; var7 && var9 <= 2; var9++) {
               for (int var10 = -2; var7 && var10 <= 2; var10++) {
                  if ((var6.held & NuclearPrep.Tile.bit(var9, var10)) != 0) {
                     long var11 = var6.chunk(var9, var10);
                     if (var2.pendingPlan(var1.detonation, var11) || var2.queued(var11)) {
                        var7 = var2.waitsNeighbours(var11);
                        if (var7) {
                           var8++;
                        }
                     }
                  }
               }
            }

            if (var7) {
               if (var8 > var2.tileHoldsLeft()) {
                  var1.diagRefused++;
               } else {
                  long var20 = var3.begin();
                  if (var8 > 0) {
                     for (int var21 = -2; var21 <= 2; var21++) {
                        for (int var12 = -2; var12 <= 2; var12++) {
                           if ((var6.held & NuclearPrep.Tile.bit(var21, var12)) != 0) {
                              var2.holdForTile(var0, var6.chunk(var21, var12));
                           }
                        }
                     }
                  }

                  var6.release(var0, var1.strike);
                  var3.end(var20);
                  var6.state = NuclearPrep.TileState.SKIP;
                  var4++;
                  if (NukeDiag.ON) {
                     long var22 = var0.getGameTime();
                     long var13 = var6.readyAt - var6.heldAt;
                     long var15 = var22 - var6.readyAt;
                     long[] var17 = var1.diagDone;
                     var17[0]++;
                     var17[1] += var13;
                     var17[2] = Math.max(var17[2], var13);
                     var17[3] += var15;
                     var17[4] = Math.max(var17[4], var15);
                  }
               }
            }
         }
      }
   }

   private static int releaseSome(ServerLevel var0, NuclearPrep.Prep var1, int var2) {
      int var3 = 0;

      for (NuclearPrep.Tile var5 : var1.tiles) {
         if (var5.state == NuclearPrep.TileState.READY || var5.state == NuclearPrep.TileState.LOADING) {
            if (var2-- > 0) {
               var5.release(var0, var1.strike);
               var5.state = NuclearPrep.TileState.SKIP;
            } else {
               var3++;
            }
         }
      }

      return var3;
   }

   private static void release(ServerLevel var0, NuclearPrep.Prep var1) {
      for (NuclearPrep.Tile var3 : var1.tiles) {
         if (var3.state == NuclearPrep.TileState.LOADING || var3.state == NuclearPrep.TileState.READY) {
            var3.release(var0, var1.strike);
         }
      }

      var1.tiles.clear();
   }

   public void clear(ServerLevel var1, ScarQueue var2) {
      for (NuclearPrep.Prep var4 : this.preps) {
         release(var1, var4);
         var4.lods.clear(var1);
         if (var4.ruins != null && var4.detonation < 0) {
            var4.ruins.cancelTasks();
         }

         if (var4.detonation >= 0 && !var4.draining) {
            var2.dropPrepared(var4.detonation, zone(var4));
         }
      }

      this.preps.clear();
   }

   record Handoff(Long2ObjectOpenHashMap<RuinPlan> plans, long[] order, RuinContext ruins) {
   }

   private record Layout(long[] order, long[] edge, List<NuclearPrep.Tile> tiles, Long2ObjectOpenHashMap<List<NuclearPrep.Tile>> askedBy, LongArrayList toScan) {
   }

   private static final class Prep {
      final int strike;
      final long detonateTime;
      @Nullable
      Detonation geometry;
      @Nullable
      CompletableFuture<NuclearPrep.Layout> layout;
      long[] order = new long[0];
      final LongArrayList todo = new LongArrayList();
      int nextTodo;
      final LongOpenHashSet considered = new LongOpenHashSet();
      final LongOpenHashSet everInMemory = new LongOpenHashSet();
      int nearPlans;
      final LongArrayList submitted = new LongArrayList();
      long nextRefresh;
      long planBytes;
      boolean capped;
      long nextZoneReport;
      long[] edge = new long[0];
      List<NuclearPrep.Tile> tiles = new ArrayList<>();
      Long2ObjectOpenHashMap<List<NuclearPrep.Tile>> askedBy = new Long2ObjectOpenHashMap();
      boolean heapStop;
      LongArrayList toScan = new LongArrayList();
      int nextScan;
      int scanning;
      final ConcurrentLinkedQueue<long[]> scanned = new ConcurrentLinkedQueue<>();
      final long[] diagStops = new long[5];
      final long[] diagDone = new long[8];
      long diagRefused;
      long nextIoReport;
      final Long2ObjectOpenHashMap<RuinPlan> plans = new Long2ObjectOpenHashMap();
      @Nullable
      RuinContext ruins;
      final LongArrayList planned = new LongArrayList();
      int detonation = -1;
      boolean draining;
      long handedOff;
      boolean announced;
      @Nullable
      DiskShots.Format format;
      final LongOpenHashSet reading = new LongOpenHashSet();
      final ConcurrentLinkedQueue<DiskShots.Read> reads = new ConcurrentLinkedQueue<>();
      final LongOpenHashSet unreadable = new LongOpenHashSet();
      final Object2IntOpenHashMap<String> unreadWhy = new Object2IntOpenHashMap();
      int nextRead;
      int nextFar;
      final LongArrayList farRunning = new LongArrayList();
      int farPlans;
      int diskShots;
      int farSkipped;
      int nextLod;
      @Nullable
      long[] farAtDetonation;
      final FrontLods lods;

      Prep(int var1, long var2) {
         this.strike = var1;
         this.detonateTime = var2;
         this.lods = new FrontLods(var1);
      }
   }

   private static final class Tile {
      final ChunkPos centre;
      NuclearPrep.TileState state = NuclearPrep.TileState.SCAN;
      int unknown = 81;
      int partial;
      int held;
      boolean resident;
      long heldAt = -1L;
      long readyAt = -1L;

      Tile(ChunkPos var1) {
         this.centre = var1;
      }

      int loads() {
         return 33554431 & ~this.partial;
      }

      static int bit(int var0, int var1) {
         return 1 << (var0 + 2) * 5 + var1 + 2;
      }

      long chunk(int var1, int var2) {
         return ChunkPos.asLong(this.centre.x + var1, this.centre.z + var2);
      }

      AreaLoader.Area area(int var1, int var2, int var3) {
         ChunkPos var4 = new ChunkPos(this.centre.x + var2, this.centre.z + var3);
         return new AreaLoader.Area(NuclearPrep.TYPE, var4, 0, new UUID(var1, var4.toLong()), false);
      }

      void hold(ServerLevel var1, int var2, int var3) {
         this.held = var3;
         this.tickets(var1, var2, true);
      }

      void release(ServerLevel var1, int var2) {
         this.tickets(var1, var2, false);
         this.held = 0;
      }

      private void tickets(ServerLevel var1, int var2, boolean var3) {
         AreaLoader var4 = StrikeWorld.get(var1).areas();

         for (int var5 = -2; var5 <= 2; var5++) {
            for (int var6 = -2; var6 <= 2; var6++) {
               if ((this.held & bit(var5, var6)) != 0) {
                  if (var3) {
                     var4.hold(var1, this.area(var2, var5, var6));
                  } else {
                     var4.release(var1, this.area(var2, var5, var6));
                  }
               }
            }
         }
      }
   }

   private static enum TileState {
      SCAN,
      SKIP,
      WAIT,
      LOADING,
      READY;
   }
}
