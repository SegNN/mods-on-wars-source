package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.registry.ModAttachments;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongBidirectionalIterator;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class ScarQueue {
   private static final int OFFERS_PER_UNIT = 64;
   private static final int EARLY = 1;
   private static final int LOOKAHEAD = 20;
   static final long SEEN_BUSY_NANOS = 6000000L;
   private static final int NEIGHBOUR_RETRY = 10;
   static final int THROWN_PER_CHUNK = 8;
   private static final int RUINED = 0;
   private static final int AGAIN = 1;
   private static final int WAIT = 2;
   private static final int LOOKED = 0;
   private static final int PLANNED_WAITS = 1;
   private static final int WORKED = 2;
   private int inspected;
   private int waitedThisTick;
   private int diagSeen;
   private int diagUnseen;
   private int diagAhead;
   private long diagSeenLag;
   private String diagSource = "";
   private static final int TILE_HOLDS = 64;
   private int tileHolds;
   private int tileHoldsPeak;
   private int waitRadius;
   private final Long2ObjectOpenHashMap<ScarQueue.Parked> parked = new Long2ObjectOpenHashMap();
   private final Long2ObjectOpenHashMap<ScarQueue.Job> jobs = new Long2ObjectOpenHashMap();
   private final Long2IntOpenHashMap underHold = new Long2IntOpenHashMap();
   private long lastSlowChunk = -4611686018427387904L;
   private final PriorityQueue<ScarQueue.Job> byDue = new PriorityQueue<>(Comparator.comparingLong(var0 -> var0.due));
   private final PriorityQueue<ScarQueue.Ahead> ahead = new PriorityQueue<>(Comparator.comparingLong(ScarQueue.Ahead::wave));
   private final LinkedHashSet<ScarQueue.Job> readySeen = new LinkedHashSet<>();
   private final LinkedHashSet<ScarQueue.Job> readyUnseen = new LinkedHashSet<>();
   private final Long2ObjectOpenHashMap<List<ScarQueue.Log>> logs = new Long2ObjectOpenHashMap();
   private final Map<Integer, ColumnScar.Budget> budgets = new HashMap<>();
   private final ArrayDeque<ScarQueue.Scan> scans = new ArrayDeque<>();
   private final Map<Integer, Long2ObjectOpenHashMap<RuinPlan>> prepared = new HashMap<>();
   private int appliedPrepared;
   private int appliedFresh;
   private int stalePlans;
   private final Map<Integer, long[]> preparedStats = new HashMap<>();
   private static final int STATS = 27;
   private final Map<Integer, LongOpenHashSet> awaitingMemory = new HashMap<>();
   private final Map<Integer, LongOpenHashSet> sentEarly = new HashMap<>();
   private final Map<Integer, LongOpenHashSet> ruinedBy = new HashMap<>();
   private final Map<Integer, LongOpenHashSet> atDetonation = new HashMap<>();
   private final Map<Integer, LongOpenHashSet> withNeighbours = new HashMap<>();
   private final List<ScarQueue.Job> background = new ArrayList<>();
   private static final int WITHHOLD_LIMIT = 200;
   @Nullable
   private static volatile LongPredicate seenForTest;

   private static <T> T removeFirst(LinkedHashSet<T> var0) {
      Iterator var1 = var0.iterator();
      Object var2 = var1.next();
      var1.remove();
      return (T)var2;
   }

   public int size() {
      return this.jobs.size();
   }

   public void scanLoaded(Detonation var1) {
      this.scans.add(new ScarQueue.Scan(var1, new long[0]));
   }

   public void scanLoaded(Detonation var1, Long2ObjectOpenHashMap<RuinPlan> var2, long[] var3) {
      this.prepared.put(var1.id(), var2);
      this.scans.add(new ScarQueue.Scan(var1, var3));
   }

   public boolean hasPrepared(int var1) {
      Long2ObjectOpenHashMap var2 = this.prepared.get(var1);
      return var2 != null && !var2.isEmpty();
   }

   public void dropPrepared(int var1, LongPredicate var2) {
      Long2ObjectOpenHashMap var3 = this.prepared.remove(var1);
      long[] var4 = this.preparedStats.remove(var1);
      if (var4 == null) {
         var4 = new long[27];
      }

      Inbound.LOG
         .info(
            "Ruins for detonation #{}: from prepared plan {}, stale plan {}, on the spot {}, unplaced {}; lag behind the wave up to {} ticks (near players up to {}, elsewhere up to {}); chunk swap avg {} µs, longest {} ms",
            new Object[]{
               var1,
               var4[0],
               var4[1],
               var4[6],
               var3 == null ? 0 : var3.size(),
               Math.max(var4[2], var4[5]),
               var4[2],
               var4[5],
               var4[0] == 0L ? 0L : var4[3] / var4[0] / 1000L,
               String.format(Locale.ROOT, "%.1f", var4[4] / 1000000.0)
            }
         );
      if (var4[6] > 0L) {
         Inbound.LOG
            .info("Ruins for detonation #{}: plan and swap on the spot — avg {} ms, longest {} ms", new Object[]{var1, ms(var4[7] / var4[6]), ms(var4[8])});
      }

      criteria(var1, var4, "final");
      LongOpenHashSet var5 = this.awaitingMemory.remove(var1);
      if (var5 != null && !var5.isEmpty()) {
         Inbound.LOG
            .info(
               "Ruins for detonation #{}: {} chunks loaded at detonation still have no ruins (waiting for neighbours at the edge of the loaded world)",
               var1,
               var5.size()
            );
      }

      this.sentEarly.remove(var1);
      this.atDetonation.remove(var1);
      this.withNeighbours.remove(var1);
      this.ruinedBy.remove(var1);
      if (var3 != null && !var3.isEmpty()) {
         StringBuilder var6 = new StringBuilder();
         int var7 = 0;
         int var8 = 0;
         int var9 = 0;
         LongIterator var10 = var3.keySet().iterator();

         while (var10.hasNext()) {
            long var11 = var10.next();
            boolean var13 = this.jobs.containsKey(var11);
            if (var13) {
               var7++;
            }

            if (var2.test(var11)) {
               var8++;
               if (var9++ < 5) {
                  var6.append(var9 > 1 ? ", " : "").append(new ChunkPos(var11)).append(var13 ? " queued" : "");
               }
            }
         }

         Inbound.LOG
            .info(
               "Ruins for detonation #{}: unplaced {} chunks (in the zone behind the wave {}, beyond its edge {}), queued {}{}",
               new Object[]{var1, var3.size(), var8, var3.size() - var8, var7, var8 == 0 ? "" : "; in the zone: " + var6}
            );
      }

      long[] var14 = RuinPlan.PHASES;
      Inbound.LOG
         .info(
            "Ruins: chunk swap by phase (total since start, ms) — check {}, sections {}, heightmaps {}, light and packets {}, block entities {}",
            new Object[]{var14[0] / 1000000L, var14[1] / 1000000L, var14[2] / 1000000L, var14[3] / 1000000L, var14[4] / 1000000L}
         );
      if (RuinPlan.slowestWorldNanos > 0L) {
         Inbound.LOG
            .info(
               "Ruins: slowest through the world — chunk {}: {} cells, {} ms (block entities, POI, Distant Horizons LOD); slowest block {} — {} ms, Distant Horizons LOD {} ms",
               new Object[]{
                  new ChunkPos(RuinPlan.slowestWorldChunk),
                  RuinPlan.slowestWorldCells,
                  ms(RuinPlan.slowestWorldNanos),
                  RuinPlan.slowestWorldBlock == null ? "—" : BuiltInRegistries.BLOCK.getKey(RuinPlan.slowestWorldBlock.getBlock()),
                  ms(RuinPlan.slowestWorldBlockNanos),
                  ms(RuinPlan.slowestWorldDhNanos)
               }
            );
         RuinPlan.slowestWorldNanos = 0L;
         RuinPlan.slowestWorldBlock = null;
      }

      if (var3 != null) {
         LongIterator var15 = var3.keySet().iterator();

         while (var15.hasNext()) {
            long var16 = var15.next();
            if (!this.jobs.containsKey(var16)) {
               this.logs.remove(var16);
            }
         }
      }
   }

   private static void criteria(int var0, long[] var1, String var2) {
      Inbound.LOG
         .info(
            "Ruins for detonation #{} ({}): lag behind the wave near players up to {} ticks (prepared plan {}, planned on the spot {}), elsewhere up to {}; stale plan {}, re-planned ahead of the wave near players {}; a player waited for chunk ruins up to {} ticks (from the first chunk request after the wave)",
            new Object[]{var0, var2, var1[2], var1[24], var1[25], var1[5], var1[1], var1[26], var1[23]}
         );
      Inbound.LOG
         .info(
            "Ruins for detonation #{}: {} chunks loaded at detonation, {} of them with loaded neighbours; from prepared plan {} ({} % of all, {} % of chunks with neighbours); on a player's screen without neighbours {}",
            new Object[]{var0, var1[9], var1[10], var1[11], percent(var1[11], var1[9]), percent(var1[20], var1[10]), var1[19]}
         );
      Inbound.LOG.info("Ruins for detonation #{}: sent to players before ruins: {} (distinct chunks)", var0, var1[12]);
      Inbound.LOG
         .info(
            "Ruins for detonation #{}: disk windows — neighbours read {}, not whole on disk {} (solid in the window, like the world edge)",
            new Object[]{var0, var1[21], var1[22]}
         );
      Inbound.LOG
         .info(
            "Ruins for detonation #{}: {} chunks loaded after detonation, planned on the spot — ruins avg {} ticks after the wave, max {}; {} from prepared plan — avg {}, max {}",
            new Object[]{var0, var1[13], var1[13] == 0L ? 0L : var1[14] / var1[13], var1[15], var1[16], var1[16] == 0L ? 0L : var1[17] / var1[16], var1[18]}
         );
   }

   private static String percent(long var0, long var2) {
      return var2 == 0L ? "—" : String.format(Locale.ROOT, "%.1f", 100.0 * var0 / var2);
   }

   private static String ms(long var0) {
      return String.format(Locale.ROOT, "%.1f", var0 / 1000000.0);
   }

   public boolean pending(int var1) {
      if (this.prepared.containsKey(var1)) {
         return true;
      } else {
         for (ScarQueue.Scan var3 : this.scans) {
            if (var3.d.id() == var1) {
               return true;
            }
         }

         ObjectIterator var5 = this.jobs.values().iterator();

         while (var5.hasNext()) {
            ScarQueue.Job var6 = (ScarQueue.Job)var5.next();
            if (!var6.waitsNeighbours) {
               for (int var4 = var6.event; var4 < var6.events.size(); var4++) {
                  if (var6.events.get(var4).id() == var1) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   public boolean ruined(int var1, long var2) {
      LongOpenHashSet var4 = this.ruinedBy.get(var1);
      return var4 != null && var4.contains(var2);
   }

   public boolean queued(long var1) {
      return this.jobs.containsKey(var1);
   }

   @Nullable
   public String diagState(long var1, long var3) {
      ScarQueue.Job var5 = (ScarQueue.Job)this.jobs.get(var1);
      if (var5 == null) {
         return null;
      } else if (this.background.contains(var5)) {
         return "plan in the background";
      } else if (this.parked.containsKey(var1)) {
         return "plan waits for neighbours, own ticket r" + var5.held;
      } else if (var5.waitsNeighbours) {
         return "waits for neighbours, own ticket r" + var5.held + (var5.mayHold ? "" : " (under another ticket)");
      } else if (var5.ready) {
         return this.readySeen.contains(var5) ? "in the ready queue, visible" : "in the ready queue";
      } else {
         return var5.due > var3 ? "due in " + (var5.due - var3) : "due now";
      }
   }

   public boolean holdForTile(ServerLevel var1, long var2) {
      ScarQueue.Job var4 = (ScarQueue.Job)this.jobs.get(var2);
      if (var4 == null) {
         return true;
      } else if (var4.waitsNeighbours && var4.needs > 0) {
         if (var4.held < var4.needs) {
            this.unhold(var1, var4);
            this.hold(var1, var4, var4.needs);
            var4.tileHold = true;
            this.tileHolds++;
            this.tileHoldsPeak = Math.max(this.tileHoldsPeak, this.tileHolds);
         }

         return true;
      } else {
         return false;
      }
   }

   public String tileHoldsDiag() {
      return "now " + this.tileHolds + ", peak " + this.tileHoldsPeak + " of 64";
   }

   public int tileHoldsLeft() {
      return 64 - this.tileHolds;
   }

   public boolean waitsNeighbours(long var1) {
      ScarQueue.Job var3 = (ScarQueue.Job)this.jobs.get(var1);
      return var3 != null && var3.waitsNeighbours && var3.needs > 0;
   }

   public boolean pendingPlan(int var1, long var2) {
      Long2ObjectOpenHashMap var4 = this.prepared.get(var1);
      return var4 != null && var4.containsKey(var2);
   }

   public int[] ruinStats() {
      return new int[]{this.appliedPrepared, this.appliedFresh, this.stalePlans};
   }

   private static long[] loadedInRange(ServerLevel var0, Detonation var1, long[] var2) {
      double var3 = var1.ruinRadius();
      LongOpenHashSet var5 = new LongOpenHashSet(var2);
      LongArrayList var6 = new LongArrayList();
      ChunkMap var7 = var0.getChunkSource().chunkMap;

      for (ChunkHolder var9 : var7.getChunks()) {
         ChunkPos var10 = var9.getPos();
         if (nearest(var10, var1) <= var3 && var5.add(var10.toLong())) {
            var6.add(var10.toLong());
         }
      }

      LongBidirectionalIterator var11 = var7.pendingUnloads.keySet().iterator();

      while (var11.hasNext()) {
         long var12 = var11.next();
         if (nearest(new ChunkPos(var12), var1) <= var3 && var5.add(var12)) {
            var6.add(var12);
         }
      }

      return var6.toLongArray();
   }

   public void offer(LevelChunk var1, Detonation var2) {
      if (inRange(var1.getPos(), var2)) {
         int var3 = ModAttachments.existing(var1, ModAttachments.CHUNK_SCAR).orElse(0);
         if (var2.id() > var3) {
            long var4 = var1.getPos().toLong();
            ScarQueue.Job var6 = (ScarQueue.Job)this.jobs.get(var4);
            if (var6 == null || !var6.events.stream().anyMatch(var1x -> var1x.id() == var2.id())) {
               if (var6 == null) {
                  var6 = new ScarQueue.Job(var4, !this.underHold.containsKey(var4));
                  this.jobs.put(var4, var6);
               } else if (!var6.ready) {
                  this.byDue.remove(var6);
               }

               if (var6.events.stream().noneMatch(var1x -> var1x.id() == var2.id())) {
                  var6.events.add(var2);
                  var6.events.sort(Comparator.comparingInt(Detonation::id));
               }

               if (!var6.ready) {
                  var6.due = var6.wave = due(var6.events.get(var6.event), var1.getPos());
                  this.byDue.add(var6);
                  this.lookAheadLater(var6);
               }
            }
         }
      }
   }

   private void lookAheadLater(ScarQueue.Job var1) {
      int var2 = var1.events.get(var1.event).id();
      if (var1.aheadEvent != var2) {
         var1.aheadEvent = var2;
         this.ahead.add(new ScarQueue.Ahead(var1, var2, var1.wave));
      }
   }

   public boolean withholds(long var1, long var3) {
      ScarQueue.Job var5 = (ScarQueue.Job)this.jobs.get(var1);
      if (var5 != null && var5.event < var5.events.size() && var5.wave <= var3) {
         if (var5.asked == Long.MIN_VALUE) {
            var5.asked = var3;
            if (var5.ready && this.readyUnseen.remove(var5)) {
               this.readySeen.add(var5);
            }
         }

         return var3 - var5.asked < 200L;
      } else {
         return false;
      }
   }

   private static boolean watched(ServerLevel var0, ChunkPos var1) {
      LongPredicate var2 = seenForTest;
      if (var2 != null && var2.test(var1.toLong())) {
         return true;
      } else {
         for (ServerPlayer var4 : var0.players()) {
            if (var0.getChunkSource().chunkMap.getPlayers(var1, false).contains(var4)) {
               return true;
            }
         }

         return false;
      }
   }

   public static void seenForTest(@Nullable LongPredicate var0) {
      seenForTest = var0;
   }

   static boolean seenInTest(long var0) {
      LongPredicate var2 = seenForTest;
      return var2 != null && var2.test(var0);
   }

   public boolean mayWithhold() {
      return !this.jobs.isEmpty();
   }

   public void sent(long var1, long var3) {
      ScarQueue.Job var5 = (ScarQueue.Job)this.jobs.get(var1);
      if (var5 != null && var5.event < var5.events.size() && var5.wave <= var3) {
         int var6 = var5.events.get(var5.event).id();
         if (this.sentEarly.computeIfAbsent(var6, var0 -> new LongOpenHashSet()).add(var1)) {
            this.preparedStats.computeIfAbsent(var6, var0 -> new long[27])[12]++;
         }
      }
   }

   public long[] heldChunks() {
      return this.jobs.values().stream().filter(var0 -> var0.held > 0).mapToLong(var0 -> var0.chunk).toArray();
   }

   private void hold(ServerLevel var1, ScarQueue.Job var2, int var3) {
      NuclearTickets.holdForScar(var1, new ChunkPos(var2.chunk), true, var3);
      var2.held = var3;
      this.mark(var2.chunk, 1, var3);
   }

   private void release(ServerLevel var1, ScarQueue.Job var2) {
      this.parked.remove(var2.chunk);
      this.unhold(var1, var2);
   }

   private void unhold(ServerLevel var1, ScarQueue.Job var2) {
      if (var2.tileHold) {
         var2.tileHold = false;
         this.tileHolds--;
      }

      if (var2.held != 0) {
         NuclearTickets.holdForScar(var1, new ChunkPos(var2.chunk), false, var2.held);
         this.mark(var2.chunk, -1, var2.held);
         var2.held = 0;
      }
   }

   private void mark(long var1, int var3, int var4) {
      int var5 = ChunkPos.getX(var1);
      int var6 = ChunkPos.getZ(var1);

      for (int var7 = -var4; var7 <= var4; var7++) {
         for (int var8 = -var4; var8 <= var4; var8++) {
            long var9 = ChunkPos.asLong(var5 + var7, var6 + var8);
            if (this.underHold.addTo(var9, var3) + var3 <= 0) {
               this.underHold.remove(var9);
            }
         }
      }
   }

   private void placedFromMemory(int var1, long var2) {
      LongOpenHashSet var4 = this.awaitingMemory.get(var1);
      if (var4 != null) {
         var4.remove(var2);
         if (var4.isEmpty()) {
            this.awaitingMemory.remove(var1);
            criteria(var1, this.preparedStats.computeIfAbsent(var1, var0 -> new long[27]), "ruins placed for all chunks loaded at detonation");
         }
      }
   }

   public void drop(ServerLevel var1, ChunkPos var2) {
      for (int var4 : new ArrayList<>(this.awaitingMemory.keySet())) {
         this.placedFromMemory(var4, var2.toLong());
      }

      ScarQueue.Job var5 = (ScarQueue.Job)this.jobs.remove(var2.toLong());
      if (var5 != null) {
         this.release(var1, var5);
      }

      if (var5 != null && !var5.ready) {
         this.byDue.remove(var5);
      }

      this.logs.remove(var2.toLong());
   }

   ColumnScar.Budget budget(ServerLevel var1, Detonation var2) {
      return this.budgets.computeIfAbsent(var2.id(), var1x -> new ColumnScar.Budget(!NuclearEvents.get(var1).isPast(var1x)));
   }

   public void retainBudgets(Set<Integer> var1) {
      this.budgets.keySet().retainAll(var1);
      this.preparedStats.keySet().removeIf(var2 -> !var1.contains(var2) && !this.prepared.containsKey(var2));
      this.atDetonation.keySet().removeIf(var2 -> !var1.contains(var2) && !this.prepared.containsKey(var2));
      this.withNeighbours.keySet().retainAll(this.atDetonation.keySet());
      this.ruinedBy.keySet().removeIf(var2 -> !var1.contains(var2) && !this.prepared.containsKey(var2));
      this.sentEarly.keySet().removeIf(var2 -> !var1.contains(var2) && !this.prepared.containsKey(var2));
      this.awaitingMemory.keySet().removeIf(var2 -> !var1.contains(var2) && !this.prepared.containsKey(var2));
   }

   public void clear(ServerLevel var1) {
      this.jobs.values().forEach(var2 -> this.release(var1, var2));
      this.underHold.clear();
      this.tileHolds = 0;
      this.tileHoldsPeak = 0;
      this.scans.clear();
      this.prepared.clear();
      this.preparedStats.clear();
      this.atDetonation.clear();
      this.withNeighbours.clear();
      this.ruinedBy.clear();
      this.sentEarly.clear();
      this.awaitingMemory.clear();
      this.background.clear();
      this.jobs.clear();
      this.byDue.clear();
      this.ahead.clear();
      this.readySeen.clear();
      this.readyUnseen.clear();
      this.logs.clear();
      this.budgets.clear();
   }

   static boolean inRange(ChunkPos var0, Detonation var1) {
      return nearest(var0, var1) <= var1.ruinRadius();
   }

   boolean hasPlan(RuinContext var1, Detonation var2, long var3) {
      Long2ObjectOpenHashMap var5 = this.prepared.get(var2.id());
      if (var5 != null && var5.containsKey(var3)) {
         return true;
      } else {
         ScarQueue.Parked var6 = (ScarQueue.Parked)this.parked.get(var3);
         return var6 != null && var6.detonation() == var2.id() || var1.running(var3);
      }
   }

   private static double nearest(ChunkPos var0, Detonation var1) {
      return NuclearPrep.horizontal(var0, var1);
   }

   public static long due(Detonation var0, ChunkPos var1) {
      double var2 = var1.getMiddleBlockX() + 0.5 - var0.burst().x;
      double var4 = var1.getMiddleBlockZ() + 0.5 - var0.burst().z;
      double var6 = var0.burst().y - var0.groundY();
      return var0.gameTime() + (long)var0.arrivalTicks(Math.sqrt(var2 * var2 + var6 * var6 + var4 * var4));
   }

   public void work(ServerLevel var1, long var2, WorkClock var4) {
      if (!NukeDiag.ON) {
         this.queue(var1, var2, var4);
      } else {
         this.diagSeen = this.diagUnseen = this.diagAhead = 0;
         this.diagSeenLag = 0L;
         this.queue(var1, var2, var4);

         for (ScarQueue.Job var6 : this.readySeen) {
            var6.diagSkipped++;
         }

         if (this.diagSeen > 0 || !this.readySeen.isEmpty()) {
            Logger var8 = Inbound.LOG;
            Object[] var9 = new Object[]{
               var2,
               this.diagSeen,
               this.diagSeenLag,
               this.readySeen.size(),
               this.diagUnseen,
               this.readyUnseen.size(),
               this.diagAhead,
               this.inspected,
               this.waitedThisTick,
               ms(var4.usedThisTickNanos()),
               null
            };
            String var7;
            if (this.readySeen.isEmpty() && this.readyUnseen.isEmpty()) {
               var7 = "queue empty";
            } else if (this.readySeen.isEmpty() ? var4.canStart() : var4.canStartVisible(6000000L)) {
               var7 = "time over (overdue)";
            } else {
               var7 = "budget";
            }

            var9[10] = var7;
            var8.info(
               "DIAG ruin tick {}: seen ruined {} (lag up to {}), seen left {}, unseen ruined {}, unseen left {}, checked ahead {}, inspected {} (waited {}), nuclear lane {} ms, stopped: {}",
               var9
            );
         }
      }
   }

   private void queue(ServerLevel var1, long var2, WorkClock var4) {
      while (!this.scans.isEmpty() && var4.canStart()) {
         ScarQueue.Scan var32 = this.scans.peek();
         long var35 = var4.begin();

         try {
            if (var32.chunks == null) {
               long[] var8 = loadedInRange(var1, var32.d, var32.first);
               var32.chunks = new long[var32.first.length + var8.length];
               System.arraycopy(var32.first, 0, var32.chunks, 0, var32.first.length);
               System.arraycopy(var8, 0, var32.chunks, var32.first.length, var8.length);
            } else {
               int var37 = Math.min(var32.chunks.length, var32.next + 64);
               long[] var39 = this.preparedStats.computeIfAbsent(var32.d.id(), var0 -> new long[27]);
               LongOpenHashSet var41 = this.atDetonation.computeIfAbsent(var32.d.id(), var0 -> new LongOpenHashSet());

               while (var32.next < var37) {
                  long var44 = var32.chunks[var32.next++];
                  LevelChunk var13 = NuclearTickets.inMemory(var1, var44);
                  if (var13 != null) {
                     this.offer(var13, var32.d);
                     if (inRange(var13.getPos(), var32.d) && var41.add(var44)) {
                        var39[9]++;
                        if (NuclearTickets.neighbourhoodLoaded(var1, var13.getPos(), 2)) {
                           var39[10]++;
                           this.withNeighbours.computeIfAbsent(var32.d.id(), var0 -> new LongOpenHashSet()).add(var44);
                        } else if (watched(var1, var13.getPos())) {
                           var39[19]++;
                        }
                     }
                  }
               }
            }
         } catch (RuntimeException var28) {
            Inbound.LOG.error("Queueing chunks of detonation #{} failed with an exception; dropped", var32.d.id(), var28);
            this.scans.poll();
            continue;
         } finally {
            var4.end(var35);
         }

         if (var32.next >= var32.chunks.length) {
            this.scans.poll();
            LongOpenHashSet var38 = this.atDetonation.get(var32.d.id());
            if (var38 != null) {
               LongOpenHashSet var40 = new LongOpenHashSet();
               LongIterator var42 = var38.iterator();

               while (var42.hasNext()) {
                  long var45 = var42.next();
                  ScarQueue.Job var46 = (ScarQueue.Job)this.jobs.get(var45);
                  if (var46 != null && var46.event < var46.events.size() && var46.events.subList(var46.event, var46.events.size()).contains(var32.d)) {
                     var40.add(var45);
                  }
               }

               this.awaitingMemory.put(var32.d.id(), var40);
               this.placedFromMemory(var32.d.id(), Long.MIN_VALUE);
            }
         }
      }

      Iterator var5 = this.background.iterator();

      while (var5.hasNext()) {
         ScarQueue.Job var6 = (ScarQueue.Job)var5.next();
         if (this.jobs.get(var6.chunk) != var6) {
            var5.remove();
         } else {
            RuinContext var7 = NuclearWorld.get(var1).ruins(var1, var6.events.get(var6.event), var2);
            if (!var7.running(var6.chunk) || var7.done(var6.chunk)) {
               var5.remove();
               var6.ready = true;
               (watched(var1, new ChunkPos(var6.chunk)) ? this.readySeen : this.readyUnseen).add(var6);
            }
         }
      }

      while (!this.byDue.isEmpty() && this.byDue.peek().due <= var2 + 1L) {
         ScarQueue.Job var33 = this.byDue.poll();
         var33.ready = true;
         (watched(var1, new ChunkPos(var33.chunk)) ? this.readySeen : this.readyUnseen).add(var33);
      }

      this.inspected = this.waitedThisTick = 0;

      while (var4.canStartVisible(6000000L)) {
         if (this.inspected > 0 && var4.overdueVisible(6000000L)) {
            return;
         }

         ScarQueue.Job var34;
         if (!this.readySeen.isEmpty()) {
            var34 = removeFirst(this.readySeen);
         } else {
            if (this.lookAheadNext(var1, var2, var4)) {
               continue;
            }

            if (this.readyUnseen.isEmpty() || !var4.canStart() || this.inspected > 0 && var4.overdue()) {
               return;
            }

            var34 = removeFirst(this.readyUnseen);
         }

         var34.ready = false;
         if (this.jobs.get(var34.chunk) == var34) {
            long var36 = var4.begin();
            int var9 = 2;
            boolean var10 = false;

            label495: {
               try {
                  var10 = true;
                  var9 = this.work(var1, var34, var2);
                  var10 = false;
                  break label495;
               } catch (RuntimeException var30) {
                  Inbound.LOG.error("Damage to chunk {} failed with an exception; chunk removed from the queue", new ChunkPos(var34.chunk), var30);
                  this.jobs.remove(var34.chunk);
                  this.logs.remove(var34.chunk);
                  this.release(var1, var34);
                  var10 = false;
               } finally {
                  if (var10) {
                     long var18 = var9 == 0 ? var4.spent(var36) : var4.end(var36);
                     this.inspected++;
                     if (var9 != 2) {
                        this.waitedThisTick++;
                     }

                     if (var18 > 50000000L && var2 - this.lastSlowChunk >= 100L) {
                        this.lastSlowChunk = var2;
                        Inbound.LOG.warn("Slow ruin chunk {}: {} ms", new ChunkPos(var34.chunk), var18 / 1000000L);
                     }
                  }
               }

               long var11 = var9 == 0 ? var4.spent(var36) : var4.end(var36);
               this.inspected++;
               if (var9 != 2) {
                  this.waitedThisTick++;
               }

               if (var11 > 50000000L && var2 - this.lastSlowChunk >= 100L) {
                  this.lastSlowChunk = var2;
                  Inbound.LOG.warn("Slow ruin chunk {}: {} ms", new ChunkPos(var34.chunk), var11 / 1000000L);
               }
               continue;
            }

            long var43 = var9 == 0 ? var4.spent(var36) : var4.end(var36);
            this.inspected++;
            if (var9 != 2) {
               this.waitedThisTick++;
            }

            if (var43 > 50000000L && var2 - this.lastSlowChunk >= 100L) {
               this.lastSlowChunk = var2;
               Inbound.LOG.warn("Slow ruin chunk {}: {} ms", new ChunkPos(var34.chunk), var43 / 1000000L);
            }
         }
      }
   }

   private boolean lookAheadNext(ServerLevel var1, long var2, WorkClock var4) {
      ScarQueue.Ahead var5;
      while ((var5 = this.ahead.peek()) != null && var5.wave() - 20L <= var2) {
         this.ahead.poll();
         ScarQueue.Job var6 = var5.job();
         if (this.jobs.get(var6.chunk) == var6
            && var6.event < var6.events.size()
            && var6.events.get(var6.event).id() == var5.detonation()
            && !var6.ready
            && var6.wave > var2 + 1L) {
            ChunkPos var7 = new ChunkPos(var6.chunk);
            if (watched(var1, var7)) {
               long var8 = var4.begin();
               boolean var10 = false;

               try {
                  var10 = this.lookAhead(var1, var6, var7, var2);
                  this.diagAhead++;
               } catch (RuntimeException var15) {
                  Inbound.LOG.error("Ruins: checking chunk {} ahead of the wave failed with an exception", var7, var15);
               } finally {
                  if (var10) {
                     var4.end(var8);
                  } else {
                     var4.spent(var8);
                  }

                  this.inspected++;
                  if (!var10) {
                     this.waitedThisTick++;
                  }
               }

               return true;
            }
         }
      }

      return false;
   }

   private boolean lookAhead(ServerLevel var1, ScarQueue.Job var2, ChunkPos var3, long var4) {
      LevelChunk var6 = var1.getChunkSource().getChunkNow(var3.x, var3.z);
      if (var6 == null) {
         return false;
      } else {
         Detonation var7 = var2.events.get(var2.event);
         Long2ObjectOpenHashMap var8 = this.prepared.get(var7.id());
         RuinPlan var9 = var8 != null ? (RuinPlan)var8.get(var2.chunk) : null;
         ScarQueue.Parked var10 = (ScarQueue.Parked)this.parked.get(var2.chunk);
         if (var9 == null && var10 != null && var10.detonation() == var7.id()) {
            return false;
         } else {
            long[] var11 = this.preparedStats.computeIfAbsent(var7.id(), var0 -> new long[27]);
            if (var9 != null) {
               if (var9.current(var6, var7)) {
                  return true;
               }

               var8.remove(var2.chunk);
               this.stalePlans++;
               var11[1]++;
            }

            RuinContext var12 = NuclearWorld.get(var1).ruins(var1, var7, var4);
            if (background(var12, var2.chunk) && var12.running(var2.chunk)) {
               var12.promote(var2.chunk, RuinWorkers.Priority.SEEN);
               return var9 != null;
            } else if (!background(var12, var2.chunk)) {
               return var9 != null;
            } else if (var12.requestWindow(var1, var3, RuinWorkers.Priority.SEEN) > 0) {
               return var9 != null;
            } else if (!var12.submit(var1, var6, RuinWorkers.Priority.SEEN)) {
               return var9 != null;
            } else {
               var11[26]++;
               return true;
            }
         }
      }
   }

   String tickSummary() {
      return "inspected " + this.inspected + ", waited " + this.waitedThisTick;
   }

   int inspectedLastTick() {
      return this.inspected;
   }

   private static void buried(ServerLevel var0, Detonation var1, List<LivingEntity> var2) {
      for (LivingEntity var4 : var2) {
         if (var4.isAlive() && BlastBody.buried(var0, var4)) {
            NuclearWorld.get(var0).buried(var1, var4);
         }
      }
   }

   private int ruin(ServerLevel var1, Detonation var2, LevelChunk var3, ColumnScar.Budget var4, long var5, boolean var7) {
      long var8 = var3.getPos().toLong();
      Long2ObjectOpenHashMap var10 = this.prepared.get(var2.id());
      RuinPlan var11 = var10 != null ? (RuinPlan)var10.get(var8) : null;
      if (var11 != null && (this.waitRadius = var11.waitsNeighbours(var1, var3)) > 0) {
         return 2;
      } else {
         if (var11 != null) {
            var10.remove(var8);
         }

         long[] var12 = this.preparedStats.computeIfAbsent(var2.id(), var0 -> new long[27]);
         if (var7) {
            var12[2] = Math.max(var12[2], var5);
         } else {
            var12[5] = Math.max(var12[5], var5);
         }

         if (var11 != null) {
            List var27 = BlastBody.free(var1, var3);
            if (var11 != RuinPlan.EMPTY) {
               NuclearWorld.get(var1).beforeRuins(var1, var2, var3);
            }

            RuinPlan.Debris var14 = debris(var1, var3, var11);
            long var28 = System.nanoTime();
            if (var11.apply(var1, var3, var2, var4)) {
               long var29 = System.nanoTime() - var28;
               buried(var1, var2, var27);
               thrown(var1, var2, var3, var14);
               this.diagSource = "prepared";
               this.appliedPrepared++;
               var12[0]++;
               if (var7) {
                  var12[24] = Math.max(var12[24], var5);
               }

               var12[3] += var29;
               var12[4] = Math.max(var12[4], var29);
               LongOpenHashSet var30 = this.atDetonation.get(var2.id());
               if (var30 != null && var30.contains(var8)) {
                  var12[11]++;
                  LongOpenHashSet var31 = this.withNeighbours.get(var2.id());
                  if (var31 != null && var31.contains(var8)) {
                     var12[20]++;
                  }
               } else {
                  var12[16]++;
                  var12[17] += var5;
                  var12[18] = Math.max(var12[18], var5);
               }

               this.deferLogs(var1, var2, var11);
               return 0;
            } else {
               this.stalePlans++;
               var12[1]++;
               return 1;
            }
         } else {
            long var13 = System.nanoTime();
            RuinContext var15 = NuclearWorld.get(var1).ruins(var1, var2, var1.getGameTime());
            boolean var16 = false;
            ScarQueue.Parked var17 = (ScarQueue.Parked)this.parked.get(var8);
            this.diagSource = "parked";
            if (var17 != null && var17.detonation() == var2.id()) {
               var11 = var17.plan();
               if ((this.waitRadius = var11.waitsNeighbours(var1, var3)) > 0) {
                  return 2;
               }

               this.parked.remove(var8);
            } else if (background(var15, var8)) {
               this.diagSource = "background";
               var11 = var15.collect(var1, var3);
               if (var11 == null) {
                  return 1;
               }

               if ((this.waitRadius = var11.waitsNeighbours(var1, var3)) > 0) {
                  this.parked.put(var8, new ScarQueue.Parked(var2.id(), var11));
                  return 2;
               }
            } else {
               if (!RuinPlanner.blastsReady(var1, var2, var3)) {
                  return 1;
               }

               var11 = RuinPlanner.plan(var1, var2, var3);
               this.diagSource = "server thread";
               var16 = true;
            }

            List var18 = BlastBody.free(var1, var3);
            if (var11 != RuinPlan.EMPTY) {
               NuclearWorld.get(var1).beforeRuins(var1, var2, var3);
            }

            RuinPlan.Debris var19 = debris(var1, var3, var11);
            boolean var20 = var11.apply(var1, var3, var2, var4);
            if (var20) {
               buried(var1, var2, var18);
            }

            if (!var20 && !var16) {
               this.stalePlans++;
               var12[1]++;
               var15.planOnServer(var8);
               return 1;
            } else {
               LongOpenHashSet var21 = this.atDetonation.get(var2.id());
               if (var21 == null || !var21.contains(var8)) {
                  var12[13]++;
                  var12[14] += var5;
                  var12[15] = Math.max(var12[15], var5);
               }

               long var22 = System.nanoTime() - var13;
               thrown(var1, var2, var3, var19);
               this.appliedFresh++;
               var12[6]++;
               if (var7) {
                  var12[25] = Math.max(var12[25], var5);
               }

               var12[7] += var22;
               var12[8] = Math.max(var12[8], var22);
               this.deferLogs(var1, var2, var11);
               return 0;
            }
         }
      }
   }

   private static RuinPlan.Debris debris(ServerLevel var0, LevelChunk var1, RuinPlan var2) {
      return RuinPlan.Debris.NONE;
   }

   private static void thrown(ServerLevel var0, Detonation var1, LevelChunk var2, RuinPlan.Debris var3) {
      if (!var3.pieces().isEmpty()) {
         S2C.NukeDebris var4 = new S2C.NukeDebris(var1.id(), var3.pieces(), var3.removed());

         for (ServerPlayer var6 : var0.getChunkSource().chunkMap.getPlayers(var2.getPos(), false)) {
            InboundNetwork.sendToPlayer(var6, var4);
         }
      }
   }

   private boolean hasPlan(int var1, long var2) {
      ScarQueue.Parked var4 = (ScarQueue.Parked)this.parked.get(var2);
      return this.pendingPlan(var1, var2) || var4 != null && var4.detonation() == var1;
   }

   private static boolean background(RuinContext var0, long var1) {
      return (Boolean)InboundConfig.SERVER.nukeBlockDamage.get() && !var0.failed(var1);
   }

   private void waitNeighbours(ServerLevel var1, ScarQueue.Job var2, long var3, int var5) {
      var2.needs = var5;
      boolean var6 = var2.held > 0;
      if (var5 > 0 && var2.held < var5 && (var6 || var2.mayHold && !this.underHold.containsKey(var2.chunk))) {
         boolean var7 = var2.tileHold;
         this.unhold(var1, var2);
         this.hold(var1, var2, var5);
         if (var7) {
            var2.tileHold = true;
            this.tileHolds++;
            this.tileHoldsPeak = Math.max(this.tileHoldsPeak, this.tileHolds);
         }
      }

      var2.waitsNeighbours = true;
      var2.due = var3 + 10L;
      this.byDue.add(var2);
   }

   private void deferLogs(ServerLevel var1, Detonation var2, RuinPlan var3) {
      for (int var4 = 0; var4 < var3.outsideCount(); var4++) {
         long var5 = var3.outsidePos(var4);
         long var7 = ChunkPos.asLong(BlockPos.getX(var5) >> 4, BlockPos.getZ(var5) >> 4);
         ScarQueue.Job var9 = (ScarQueue.Job)this.jobs.get(var7);
         if (var9 != null
            ? var9.events.stream().anyMatch(var1x -> var1x.id() == var2.id()) && var9.events.indexOf(var2) >= var9.event
            : this.pendingPlan(var2.id(), var7)) {
            ((List)this.logs.computeIfAbsent(var7, var0 -> new ArrayList())).add(new ScarQueue.Log(var5, var3.outsideState(var4)));
         } else {
            RuinPlan.placeLog(var1, var5, var3.outsideState(var4));
         }
      }
   }

   private static void waited(ScarQueue.Job var0, NukeDiag.Wait var1) {
      NukeDiag.waited(var1);
      if (NukeDiag.ON) {
         if (var0.diagWaits == null) {
            var0.diagWaits = new int[NukeDiag.Wait.values().length];
         }

         var0.diagWaits[var1.ordinal()]++;
      }
   }

   private void diagRuined(ServerLevel var1, ScarQueue.Job var2, ChunkPos var3, long var4, boolean var6) {
      if (var6) {
         this.diagSeen++;
         this.diagSeenLag = Math.max(this.diagSeenLag, var4);
      } else {
         this.diagUnseen++;
      }

      if (var6 && var4 > 5L) {
         this.diagLate(var1, var2, var3, var4);
      }

      var2.diagWaits = null;
      var2.diagSkipped = 0;
   }

   private void diagLate(ServerLevel var1, ScarQueue.Job var2, ChunkPos var3, long var4) {
      int var6 = Integer.MAX_VALUE;

      for (ServerPlayer var8 : var1.players()) {
         ChunkPos var9 = var8.chunkPosition();
         var6 = Math.min(var6, Math.max(Math.abs(var9.x - var3.x), Math.abs(var9.z - var3.z)));
      }

      StringBuilder var12 = new StringBuilder();
      if (var2.diagWaits != null) {
         for (NukeDiag.Wait var11 : NukeDiag.Wait.values()) {
            if (var2.diagWaits[var11.ordinal()] != 0) {
               if (!var12.isEmpty()) {
                  var12.append(", ");
               }

               var12.append(var11.text).append(' ').append(var2.diagWaits[var11.ordinal()]);
            }
         }
      }

      Inbound.LOG
         .info(
            "DIAG late seen chunk {}: lag {} ticks, {} chunks from the nearest player, plan {}, ticks left in the ready queue {}, waited: {}",
            new Object[]{var3, var4, var6, this.diagSource, var2.diagSkipped, var12.isEmpty() ? "nothing" : var12}
         );
   }

   private int work(ServerLevel var1, ScarQueue.Job var2, long var3) {
      if (NuclearTickets.inMemory(var1, var2.chunk) == null) {
         this.jobs.remove(var2.chunk);
         this.release(var1, var2);
         this.logs.remove(var2.chunk);
         return 0;
      } else {
         ChunkPos var5 = new ChunkPos(var2.chunk);
         LevelChunk var6 = var1.getChunkSource().getChunkNow(var5.x, var5.z);
         Detonation var7 = var2.events.get(var2.event);
         RuinContext var8 = NuclearWorld.get(var1).ruins(var1, var7, var3);
         boolean var9 = this.hasPlan(var7.id(), var2.chunk);
         boolean var10 = background(var8, var2.chunk);
         if (var6 == null) {
            waited(var2, NukeDiag.Wait.BELOW_FULL);
            this.waitNeighbours(var1, var2, var3, 0);
            return 0;
         } else if (!var9 && !var10 && !NuclearTickets.neighbourhoodLoaded(var1, var5, 2)) {
            waited(var2, NukeDiag.Wait.SERVER_PLAN);
            this.waitNeighbours(var1, var2, var3, 2);
            return 0;
         } else {
            var2.waitsNeighbours = false;
            boolean var11 = watched(var1, var5);
            RuinWorkers.Priority var12 = var11 ? RuinWorkers.Priority.SEEN : RuinWorkers.Priority.NEAR;
            boolean var13 = !var9 && var10 && !var8.running(var2.chunk);
            if (!var9 && var10 && var8.running(var2.chunk) && !var8.done(var2.chunk)) {
               var8.promote(var2.chunk, var12);
               waited(var2, NukeDiag.Wait.BACKGROUND);
               this.background.add(var2);
               return 0;
            } else {
               int var14 = var13 ? var8.requestWindow(var1, var5, var12) : 0;
               long[] var15 = this.preparedStats.get(var7.id());
               if (var15 != null) {
                  var15[21] = var8.windowReads;
                  var15[22] = var8.windowAbsent;
               }

               if (!var13 || var14 <= 0 && RuinWorkers.admit(var12)) {
                  ColumnScar.Budget var16 = this.budget(var1, var7);
                  if (var13) {
                     if (var8.submit(var1, var6, var12)) {
                        this.background.add(var2);
                     } else {
                        waited(var2, NukeDiag.Wait.SUBMIT);
                        var2.due = var3 + 1L;
                        this.byDue.add(var2);
                     }

                     return 2;
                  } else {
                     int var17 = this.ruin(var1, var7, var6, var16, Math.max(0L, var3 - var2.wave), var11);
                     if (var17 == 1) {
                        waited(var2, NukeDiag.Wait.AGAIN);
                        var2.ready = true;
                        (var11 ? this.readySeen : this.readyUnseen).add(var2);
                        return 2;
                     } else if (var17 == 2) {
                        waited(var2, this.waitRadius > 1 ? NukeDiag.Wait.PLAN_R2 : NukeDiag.Wait.PLAN_R1);
                        this.waitNeighbours(var1, var2, var3, this.waitRadius);
                        return 1;
                     } else {
                        if (NukeDiag.ON) {
                           this.diagRuined(var1, var2, var5, Math.max(0L, var3 - var2.wave), var11);
                        }

                        ModAttachments.set(var6, ModAttachments.CHUNK_SCAR, var7.id());
                        var6.setUnsaved(true);
                        if (var2.asked != Long.MIN_VALUE) {
                           long[] var18 = this.preparedStats.computeIfAbsent(var7.id(), var0 -> new long[27]);
                           var18[23] = Math.max(var18[23], var3 - var2.asked);
                           var2.asked = Long.MIN_VALUE;
                        }

                        this.placedFromMemory(var7.id(), var2.chunk);
                        if (this.prepared.containsKey(var7.id())) {
                           this.ruinedBy.computeIfAbsent(var7.id(), var0 -> new LongOpenHashSet()).add(var2.chunk);
                        }

                        List<ScarQueue.Log> var19 = this.logs.remove(var2.chunk);
                        if (var19 != null) {
                           var19.forEach(var1x -> RuinPlan.placeLog(var1, var1x.at(), var1x.state()));
                        }

                        var2.event++;
                        if (var2.event >= var2.events.size()) {
                           this.release(var1, var2);
                           this.jobs.remove(var2.chunk);
                        } else {
                           var2.due = var2.wave = due(var2.events.get(var2.event), var6.getPos());
                           this.byDue.add(var2);
                           this.lookAheadLater(var2);
                        }

                        return 2;
                     }
                  }
               } else {
                  waited(var2, var14 > 0 ? NukeDiag.Wait.WINDOW : NukeDiag.Wait.ADMIT);
                  var2.due = var3 + 1L;
                  this.byDue.add(var2);
                  return 0;
               }
            }
         }
      }
   }

   private record Ahead(ScarQueue.Job job, int detonation, long wave) {
   }

   private static final class Job {
      final long chunk;
      final List<Detonation> events = new ArrayList<>();
      int event;
      long due;
      long wave;
      final boolean mayHold;
      int held;
      boolean ready;
      boolean waitsNeighbours;
      int needs;
      boolean tileHold;
      long asked = Long.MIN_VALUE;
      int aheadEvent = -1;
      @Nullable
      int[] diagWaits;
      int diagSkipped;

      Job(long var1, boolean var3) {
         this.chunk = var1;
         this.mayHold = var3;
      }
   }

   private record Log(long at, BlockState state) {
   }

   private record Parked(int detonation, RuinPlan plan) {
   }

   private static final class Scan {
      final Detonation d;
      final long[] first;
      @Nullable
      long[] chunks;
      int next;

      Scan(Detonation var1, long[] var2) {
         this.d = var1;
         this.first = var2;
      }
   }
}
