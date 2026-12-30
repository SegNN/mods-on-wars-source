package com.flpv.inbound.grid;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.compat.sable.math.BoundingBox3d;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.world.FarLods;
import com.flpv.inbound.nuclear.world.NuclearTickets;
import com.flpv.inbound.nuclear.world.WorkClock;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.util.Palettes;
import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BlackoutWorld {
   public static final int UNIT_WORK = 256;
   static final int WORLD_LAMP = 8;
   static final int LAMPS_PER_UNIT = 32;
   static final int CHUNKS_PER_UNIT = 256;
   private static final long SLOW_UNIT_NANOS = 10000000L;
   private long slowLogged = -4611686018427387904L;
   static final int NEAR_CHUNKS = 8;
   private static final int SCAN_COST = 128;
   public static final int PLOT_SCAN = 100;
   private static final double DISTRICT_SOUND_RANGE = 96.0;
   private final List<BlackoutWorld.Sweep> sweeps = new ArrayList<>();
   private final LongArrayFIFOQueue near = new LongArrayFIFOQueue();
   private final LongArrayFIFOQueue ready = new LongArrayFIFOQueue();
   private LongArrayFIFOQueue taken = this.ready;
   private final LongArrayList players = new LongArrayList();
   private final LongOpenHashSet queued = new LongOpenHashSet();
   private final Long2ObjectOpenHashMap<LongArrayList> staleLight = new Long2ObjectOpenHashMap();
   private final Long2ObjectOpenHashMap<LongArrayList> resignal = new Long2ObjectOpenHashMap();
   private final LongLinkedOpenHashSet relight = new LongLinkedOpenHashSet();
   private final Long2ObjectOpenHashMap<LongArrayList> relightWaiting = new Long2ObjectOpenHashMap();
   private final LongOpenHashSet plotsWaiting = new LongOpenHashSet();
   private final Long2IntOpenHashMap resume = new Long2IntOpenHashMap();
   private final Long2LongOpenHashMap sounded = new Long2LongOpenHashMap();
   private boolean restored;
   public static final int STATS_WINDOW = 100;
   private final long[] count = new long[BlackoutWorld.Work.values().length];
   private final long[] nanos = new long[BlackoutWorld.Work.values().length];
   private long[] lastCount = new long[BlackoutWorld.Work.values().length];
   private long[] lastNanos = new long[BlackoutWorld.Work.values().length];
   private long statsWindow;
   private long headChunk;
   private long repeatChunk;
   private long lastRepeatChunk;
   private int headRepeat;
   private int repeatMax;
   private int lastRepeatMax;
   private final long[] total = new long[BlackoutWorld.Work.values().length];

   private void note(BlackoutWorld.Work var1, long var2, long var4) {
      long[] var6 = this.count;
      int var7 = var1.ordinal();
      var6[var7] += var2;
      var6 = this.nanos;
      var7 = var1.ordinal();
      var6[var7] += var4;
      var6 = this.total;
      var7 = var1.ordinal();
      var6[var7] += var2;
   }

   public long[] totals() {
      return (long[])this.total.clone();
   }

   public long[][] work() {
      return new long[][]{(long[])this.lastCount.clone(), (long[])this.lastNanos.clone()};
   }

   @Nullable
   public ChunkPos repeatedChunk() {
      return this.lastRepeatMax > 1 ? new ChunkPos(this.lastRepeatChunk) : null;
   }

   public int repeatedTimes() {
      return this.lastRepeatMax;
   }

   public BlackoutWorld() {
      this.resume.defaultReturnValue(-1);
   }

   public static BlackoutWorld get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.BLACKOUT_WORLD);
   }

   void onOutage(Outage var1) {
      this.sweeps.add(new BlackoutWorld.Sweep(var1, false));
   }

   void onRestore(Outage var1) {
      this.sweeps.removeIf(var1x -> var1x.restore && var1x.outage.id() == var1.id());
      this.sweeps.add(new BlackoutWorld.Sweep(var1, true));
   }

   void enqueue(long var1) {
      if (this.queued.add(var1)) {
         this.resume.remove(var1);
         (this.nearPlayer(var1) ? this.near : this.ready).enqueue(var1);
      }
   }

   void lampPlaced(ServerLevel var1, BlockPos var2) {
      long var3 = ChunkPos.asLong(var2);
      int var5 = this.resume.get(var3);
      int var6 = var1.getSectionIndex(var2.getY()) << 12 | (var2.getY() & 15) << 8 | (var2.getZ() & 15) << 4 | var2.getX() & 15;
      if (var5 >= 0 && var6 < var5 >> 1) {
         this.resume.put(var3, var6 << 1 | var5 & 1);
      }

      this.enqueue(var3);
   }

   private boolean nearPlayer(long var1) {
      return this.playerDistance(var1) <= 8;
   }

   private int playerDistance(long var1) {
      int var3 = ChunkPos.getX(var1);
      int var4 = ChunkPos.getZ(var1);
      int var5 = Integer.MAX_VALUE;

      for (int var6 = 0; var6 < this.players.size(); var6++) {
         long var7 = this.players.getLong(var6);
         var5 = Math.min(var5, Math.max(Math.abs(ChunkPos.getX(var7) - var3), Math.abs(ChunkPos.getZ(var7) - var4)));
      }

      return var5;
   }

   void promoteNear() {
      if (!this.players.isEmpty() && !this.ready.isEmpty()) {
         for (int var1 = this.ready.size(); var1 > 0; var1--) {
            long var2 = this.ready.dequeueLong();
            (this.nearPlayer(var2) ? this.near : this.ready).enqueue(var2);
         }
      }
   }

   private boolean queueEmpty() {
      return this.near.isEmpty() && this.ready.isEmpty();
   }

   private long take() {
      this.taken = this.near.isEmpty() ? this.ready : this.near;
      return this.taken.dequeueLong();
   }

   public void relightLater(BlockPos var1) {
      this.relight.add(var1.asLong());
   }

   public static boolean powered(ServerLevel var0, BlockPos var1) {
      return SubLevels.isInPlot(var0, Vec3.atCenterOf(var1)) || !PowerGrid.get(var0).dark(var1.getX() >> 4, var1.getZ() >> 4, var0.getGameTime());
   }

   private void relightPlaced(ServerLevel var1, WorkClock var2) {
      while (!this.relight.isEmpty() && var2.canStart()) {
         long var3 = var2.begin();
         long var5 = System.nanoTime();
         long[] var7 = (long[])this.count.clone();
         long[] var8 = (long[])this.nanos.clone();
         int var9 = 0;
         boolean var10 = false;

         try {
            var10 = true;
            int var11 = 0;

            while (true) {
               if (var11 >= 32) {
                  var10 = false;
                  break;
               }

               if (this.relight.isEmpty()) {
                  var10 = false;
                  break;
               }

               BlockPos var12 = BlockPos.of(this.relight.removeFirstLong());
               boolean var13 = SubLevels.isInPlot(var1, Vec3.atCenterOf(var12));
               if (!Terrain.ready(var1, var12) || !var13 && !NuclearTickets.aroundLoaded(var1, var12)) {
                  long var22 = ChunkPos.asLong(var12);
                  if (inMemory(var1, var22) != null) {
                     ((LongArrayList)this.relightWaiting.computeIfAbsent(var22, var0 -> new LongArrayList())).add(var12.asLong());
                     this.note(BlackoutWorld.Work.RELIGHT_WAIT, 1L, 0L);
                  }
               } else {
                  BlockState var14 = var1.getBlockState(var12);
                  if (GridLights.isUnlit(var14) && powered(var1, var12)) {
                     ChunkLights.relight(var1, var12, var14);
                     var9++;
                  }
               }

               var11++;
            }
         } finally {
            if (var10) {
               this.note(BlackoutWorld.Work.RELIGHT, 1L, var2.end(var3));
               long var17 = System.nanoTime() - var5;
               if (this.slow(var1, var17)) {
                  this.logSlowUnit(var1, "relight", var17, "lamps " + var9, var7, var8);
               }
            }
         }

         this.note(BlackoutWorld.Work.RELIGHT, 1L, var2.end(var3));
         long var21 = System.nanoTime() - var5;
         if (this.slow(var1, var21)) {
            this.logSlowUnit(var1, "relight", var21, "lamps " + var9, var7, var8);
         }
      }
   }

   private static boolean relightReady(ServerLevel var0, long var1) {
      ChunkPos var3 = new ChunkPos(var1);
      return var0.getChunkSource().getChunkNow(var3.x, var3.z) != null
         && (SubLevels.containing(var0, var3) != null || NuclearTickets.neighbourhoodLoaded(var0, var3));
   }

   private void retryRelight(long var1) {
      LongArrayList var3 = (LongArrayList)this.relightWaiting.remove(var1);
      if (var3 != null) {
         this.relight.addAll(var3);
      }
   }

   public void relightPlots(ServerLevel var1, List<SubLevelAccess> var2) {
      for (SubLevelAccess var4 : var2) {
         BoundingBox3d var5 = var4.boundingBox();
         double var6 = var5.maxX() - var5.minX();
         double var8 = var5.maxY() - var5.minY();
         double var10 = var5.maxZ() - var5.minZ();
         double var12 = (Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10) / 2.0 + 2.0) / SubLevels.minScale(var4);
         Vec3 var14 = SubLevels.toPlot(var4, SubLevels.center(var4));

         for (int var15 = Mth.floor(var14.x - var12) >> 4; var15 <= Mth.floor(var14.x + var12) >> 4; var15++) {
            for (int var16 = Mth.floor(var14.z - var12) >> 4; var16 <= Mth.floor(var14.z + var12) >> 4; var16++) {
               if (SubLevels.containing(var1, new ChunkPos(var15, var16)) == var4
                  && var1.getChunk(var15, var16, ChunkStatus.FULL, false) instanceof LevelChunk var18
                  && ChunkLights.anyUnlit(var18.getSections())) {
                  int var19 = var15 << 4;
                  int var20 = var16 << 4;
                  LevelChunkSection[] var21 = var18.getSections();

                  for (int var22 = 0; var22 < var21.length; var22++) {
                     LevelChunkSection var23 = var21[var22];
                     if (!var23.hasOnlyAir() && Palettes.contains(var23.getStates(), GridLights::isUnlit)) {
                        int var24 = SectionPos.sectionToBlockCoord(var18.getSectionYFromSectionIndex(var22));

                        for (int var25 = 0; var25 < 16; var25++) {
                           for (int var26 = 0; var26 < 16; var26++) {
                              for (int var27 = 0; var27 < 16; var27++) {
                                 BlockState var28 = var23.getBlockState(var27, var25, var26);
                                 if (GridLights.isUnlit(var28)) {
                                    this.relight.add(BlockPos.asLong(var19 + var27, var24 + var25, var20 + var26));
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   void forget(long var1) {
      this.staleLight.remove(var1);
      this.resignal.remove(var1);
      this.resume.remove(var1);
      this.relightWaiting.remove(var1);
      this.plotsWaiting.remove(var1);
   }

   void neighbourLoaded(ChunkPos var1) {
      if (!this.resignal.isEmpty() || !this.relightWaiting.isEmpty()) {
         for (int var2 = -1; var2 <= 1; var2++) {
            for (int var3 = -1; var3 <= 1; var3++) {
               long var4 = ChunkPos.asLong(var1.x + var2, var1.z + var3);
               if ((var2 != 0 || var3 != 0) && this.resignal.containsKey(var4)) {
                  this.enqueue(var4);
               }

               this.retryRelight(var4);
            }
         }
      }
   }

   void staleLight(ChunkPos var1, LongArrayList var2) {
      if (var2.isEmpty()) {
         this.staleLight.remove(var1.toLong());
      } else {
         this.staleLight.put(var1.toLong(), var2);
      }
   }

   public int[] backlog() {
      return new int[]{this.near.size() + this.ready.size(), this.relight.size()};
   }

   public boolean busy() {
      return !this.idle() || !this.staleLight.isEmpty() || !this.resignal.isEmpty();
   }

   public boolean busy(ChunkPos var1) {
      return !this.idle() || this.staleLight.containsKey(var1.toLong()) || this.resignal.containsKey(var1.toLong());
   }

   public String busyState() {
      return "queue "
         + (this.idle() ? "empty" : "not empty")
         + ", disk light cleanup pending in "
         + this.staleLight.size()
         + " chunks, signal recheck in "
         + this.resignal.size();
   }

   public void tick(ServerLevel var1, WorkClock var2) {
      long var3 = var1.getGameTime();
      if (var3 / 100L != this.statsWindow) {
         boolean var5 = var3 / 100L == this.statsWindow + 1L;
         this.lastCount = var5 ? (long[])this.count.clone() : new long[this.count.length];
         this.lastNanos = var5 ? (long[])this.nanos.clone() : new long[this.nanos.length];
         Arrays.fill(this.count, 0L);
         Arrays.fill(this.nanos, 0L);
         this.lastRepeatChunk = this.repeatChunk;
         this.lastRepeatMax = var5 ? this.repeatMax : 0;
         this.repeatMax = 0;
         this.statsWindow = var3 / 100L;
      }

      this.players.clear();

      for (ServerPlayer var6 : var1.players()) {
         this.players.add(var6.chunkPosition().toLong());
      }

      PowerGrid var21 = PowerGrid.get(var1);
      if (!this.restored) {
         this.restore(var1, var21, var3);
      }

      this.relightPlaced(var1, var2);
      this.scheduleRestoreSweeps(var21, var3);
      if (var3 % 20L == 0L) {
         var21.prune(var3);
         this.sounded.long2LongEntrySet().removeIf(var2x -> var3 - var2x.getLongValue() > 200L);
         ChunkMap var22 = var1.getChunkSource().chunkMap;
         this.staleLight.keySet().removeIf(var1x -> var22.getVisibleChunkIfPresent(var1x) == null);
         this.resignal.keySet().removeIf(var1x -> var22.getVisibleChunkIfPresent(var1x) == null);
         this.relightWaiting.keySet().removeIf(var1x -> var22.getVisibleChunkIfPresent(var1x) == null);
         this.plotsWaiting.removeIf(var2x -> {
            if (var22.getVisibleChunkIfPresent(var2x) != null) {
               return false;
            } else {
               this.resume.remove(var2x);
               return true;
            }
         });
         LongIterator var7 = this.resignal.keySet().iterator();

         while (var7.hasNext()) {
            long var8 = var7.next();
            ChunkPos var10 = new ChunkPos(var8);
            if (var1.getChunkSource().getChunkNow(var10.x, var10.z) != null && NuclearTickets.neighbourhoodLoaded(var1, var10)) {
               this.enqueue(var8);
            }
         }

         for (long var11 : this.relightWaiting.keySet().toLongArray()) {
            if (relightReady(var1, var11)) {
               this.retryRelight(var11);
            }
         }

         for (long var31 : this.plotsWaiting.toLongArray()) {
            ChunkPos var13 = new ChunkPos(var31);
            if (var1.getChunkSource().getChunkNow(var13.x, var13.z) != null) {
               this.plotsWaiting.remove(var31);
               if (this.queued.add(var31)) {
                  (this.nearPlayer(var31) ? this.near : this.ready).enqueue(var31);
               }
            }
         }

         this.promoteNear();
      }

      this.advanceSweeps(var1, var21, var3, var2);

      while (!this.queueEmpty() && var2.canStart()) {
         long var23 = var2.begin();
         long var26 = System.nanoTime();
         long[] var30 = (long[])this.count.clone();
         long[] var32 = (long[])this.nanos.clone();
         long var12 = 0L;
         long var14 = 0L;
         int var16 = 0;

         try {
            for (int var17 = 0; var16 < 256 && var17 < 256 && !this.queueEmpty(); var16++) {
               var12 = this.take();
               if (var16 == 0) {
                  var14 = var12;
               }

               var17 += this.handle(var1, var21, var12, var3, 256 - var17);
            }
         } catch (RuntimeException var19) {
            if (!this.taken.isEmpty() && this.taken.firstLong() == var12) {
               this.taken.dequeueLong();
            }

            this.queued.remove(var12);
            this.resume.remove(var12);
            Inbound.LOG.error("Blackout: switching chunk {} failed with an exception; chunk skipped", new ChunkPos(var12), var19);
         }

         this.note(BlackoutWorld.Work.UNIT, 1L, var2.end(var23));
         long var33 = System.nanoTime() - var26;
         if (this.slow(var1, var33)) {
            this.logSlowUnit(var1, "queue", var33, "chunks " + var16 + (var16 > 0 ? ", first " + new ChunkPos(var14) : ""), var30, var32);
         }
      }
   }

   private boolean slow(ServerLevel var1, long var2) {
      long var4 = var1.getGameTime();
      if (var2 > 10000000L && var4 >= this.slowLogged + 200L) {
         this.slowLogged = var4;
         return true;
      } else {
         return false;
      }
   }

   private void logSlowUnit(ServerLevel var1, String var2, long var3, String var5, long[] var6, long[] var7) {
      StringBuilder var8 = new StringBuilder();
      long var9 = 0L;

      for (BlackoutWorld.Work var14 : BlackoutWorld.Work.values()) {
         long var15 = this.count[var14.ordinal()] - var6[var14.ordinal()];
         long var17 = this.nanos[var14.ordinal()] - var7[var14.ordinal()];
         if (var14 != BlackoutWorld.Work.UNIT && var14 != BlackoutWorld.Work.RELIGHT && var14 != BlackoutWorld.Work.BUILD && (var15 != 0L || var17 != 0L)) {
            var9 += var17;
            var8.append(' ').append(var14.name().toLowerCase(Locale.ROOT)).append('=').append(var15);
            if (var17 > 0L) {
               var8.append('/').append(ms(var17)).append("ms");
            }
         }
      }

      boolean var19 = var2.equals("queue");
      long var20 = Math.max(0L, var3 - var9);
      if (var19) {
         var8.append("; outside kinds ").append(ms(var20)).append("ms");
      }

      String var21 = "Blackout ({}): work unit ({}) {} ms, {}" + (var8.isEmpty() ? "{}" : ":{}");
      Object[] var22 = new Object[]{var1.dimension().location(), var2, ms(var3), var5, var8};
      if (var19 && var20 * 2L > var3) {
         Inbound.LOG.info(var21, var22);
      } else {
         Inbound.LOG.warn(var21, var22);
      }
   }

   private static String ms(long var0) {
      return String.format(Locale.ROOT, "%.1f", var0 / 1000000.0);
   }

   private void restore(ServerLevel var1, PowerGrid var2, long var3) {
      this.restored = true;

      for (Outage var6 : var2.outages()) {
         long var7 = var2.swept(var6.id(), false);
         boolean var9 = this.sweeps.stream().anyMatch(var1x -> !var1x.restore && var1x.outage.id() == var6.id());
         boolean var10 = this.sweeps.stream().anyMatch(var1x -> var1x.restore && var1x.outage.id() == var6.id());
         if (!var9 && var7 < var6.lastDark()) {
            this.sweeps.add(new BlackoutWorld.Sweep(var6, false));
         }

         if (!var10 && var6.restoreAt() != Long.MAX_VALUE && var3 >= var6.restoreAt()) {
            this.sweeps.add(new BlackoutWorld.Sweep(var6, true));
         }
      }
   }

   private void scheduleRestoreSweeps(PowerGrid var1, long var2) {
      for (Outage var5 : var1.outages()) {
         if (var5.restoreAt() != Long.MAX_VALUE
            && var2 >= var5.restoreAt()
            && this.sweeps.stream().noneMatch(var1x -> var1x.restore && var1x.outage.id() == var5.id())
            && var1.swept(var5.id(), true) < var5.restoreAt()) {
            this.sweeps.add(new BlackoutWorld.Sweep(var5, true));
         }
      }
   }

   private void advanceSweeps(ServerLevel var1, PowerGrid var2, long var3, WorkClock var5) {
      Iterator var6 = this.sweeps.iterator();

      while (var6.hasNext()) {
         BlackoutWorld.Sweep var7 = (BlackoutWorld.Sweep)var6.next();
         Optional var8 = var2.outages().stream().filter(var1x -> var1x.id() == var7.outage.id()).findFirst();
         if (!var8.isEmpty() && (!var7.restore || ((Outage)var8.get()).equals(var7.outage))) {
            while (!var7.built() && var5.canStart()) {
               long var9 = var5.begin();
               long var11 = System.nanoTime();
               long[] var13 = (long[])this.count.clone();
               long[] var14 = (long[])this.nanos.clone();
               var7.buildRow();
               this.note(BlackoutWorld.Work.BUILD, 1L, var5.end(var9));
               long var15 = System.nanoTime() - var11;
               if (this.slow(var1, var15)) {
                  this.logSlowUnit(var1, "cascade", var15, "row of " + (var7.maxX - var7.minX + 1) + " chunks", var13, var14);
               }
            }

            if (var7.built()) {
               for (; var7.cursor <= var3 && var7.cursor <= var7.last; var7.cursor++) {
                  LongArrayList var17 = (LongArrayList)var7.byDue.remove(var7.cursor);
                  if (var17 != null) {
                     if (!this.players.isEmpty()) {
                        long[] var10 = var17.toLongArray();
                        LongArrays.quickSort(var10, (var1x, var3x) -> Integer.compare(this.playerDistance(var1x), this.playerDistance(var3x)));
                        var17 = LongArrayList.wrap(var10);
                     }

                     for (int var18 = 0; var18 < var17.size(); var18++) {
                        long var19 = var17.getLong(var18);
                        if (inMemory(var1, var19) != null) {
                           this.enqueue(var19);
                        } else {
                           FarLods.request(var1, var19, false);
                        }
                     }
                  }
               }

               var2.swept(var7.outage.id(), var7.restore, var7.done() ? Long.MAX_VALUE : Math.min(var3, var7.last));
               if (var7.done()) {
                  var6.remove();
                  Inbound.LOG
                     .info(
                        "Blackout #{} ({}): {} cascade covered the whole area",
                        new Object[]{var7.outage.id(), var1.dimension().location(), var7.restore ? "restore" : "outage"}
                     );
               }
            }
         } else {
            var6.remove();
         }
      }
   }

   private int handle(ServerLevel var1, PowerGrid var2, long var3, long var5, int var7) {
      this.headRepeat = var3 == this.headChunk ? this.headRepeat + 1 : 1;
      this.headChunk = var3;
      if (this.headRepeat > this.repeatMax) {
         this.repeatMax = this.headRepeat;
         this.repeatChunk = var3;
      }

      LevelChunk var8 = inMemory(var1, var3);
      ChunkPos var9 = new ChunkPos(var3);
      if (var8 == null) {
         this.queued.remove(var3);
         this.staleLight.remove(var3);
         this.resignal.remove(var3);
         this.resume.remove(var3);
         this.note(BlackoutWorld.Work.GONE, 1L, 0L);
         return 0;
      } else {
         long var10 = System.nanoTime();
         boolean var12 = var1.getChunkSource().getChunkNow(var9.x, var9.z) == null || !NuclearTickets.neighbourhoodLoaded(var1, var9);
         LongArrayList var13 = (LongArrayList)this.staleLight.get(var3);
         if (var13 != null) {
            ThreadedLevelLightEngine var25 = var1.getChunkSource().getLightEngine();

            int var27;
            for (var27 = 0; var27 < var7 && !var13.isEmpty(); var27++) {
               var25.checkBlock(BlockPos.of(var13.removeLong(var13.size() - 1)));
            }

            if (var13.isEmpty()) {
               this.staleLight.remove(var3);
            }

            this.taken.enqueueFirst(var3);
            this.note(BlackoutWorld.Work.STALE, 1L, System.nanoTime() - var10);
            return var27;
         } else {
            LongArrayList var14 = (LongArrayList)this.resignal.get(var3);
            if (var14 != null && !var12) {
               int var26 = 0;

               for (int var28 = Math.max(1, var7 / 8); var26 < var28 && !var14.isEmpty(); var26++) {
                  ChunkLights.resignal(var1, BlockPos.of(var14.removeLong(var14.size() - 1)));
               }

               if (var14.isEmpty()) {
                  this.resignal.remove(var3);
               }

               this.taken.enqueueFirst(var3);
               this.note(BlackoutWorld.Work.RESIGNAL, 1L, System.nanoTime() - var10);
               return var26 * 8;
            } else {
               boolean var15 = var2.dark(var9.x, var9.z, var5);
               boolean var16 = ChunkLights.needs(var8, var15);
               if (var15 && var16) {
                  ModAttachments.set(var8, ModAttachments.GRID_DARK, true);
               }

               boolean var17 = var16 && SubLevels.containing(var1, var9) != null;
               if (var17 && var1.getChunkSource().getChunkNow(var9.x, var9.z) == null) {
                  this.queued.remove(var3);
                  this.plotsWaiting.add(var3);
                  this.note(BlackoutWorld.Work.EDGE, 1L, System.nanoTime() - var10);
                  return 128;
               } else {
                  int var18 = this.resume.remove(var3);
                  int var19 = var18 >= 0 && (var18 & 1) == (var15 ? 1 : 0) ? var18 >> 1 : 0;
                  ChunkLights.Pass var20 = ChunkLights.Pass.NONE;
                  int var21 = var17 ? 8 : 1;
                  int var22 = 0;
                  if (var17) {
                     var20 = ChunkLights.apply(var1, var8, var15, Math.max(1, var7 / var21), var19);
                  } else if (var16) {
                     LongArrayList var23 = new LongArrayList();
                     var20 = ChunkLights.applyInPlace(var1, var8, var15, var7, var19, !var12, var23);
                     if (var12) {
                        if (!var23.isEmpty()) {
                           ((LongArrayList)this.resignal.computeIfAbsent(var3, var0 -> new LongArrayList())).addAll(var23);
                        }
                     } else {
                        for (int var24 = 0; var24 < var23.size(); var24++) {
                           ChunkLights.resignal(var1, BlockPos.of(var23.getLong(var24)));
                        }

                        var22 = var23.size();
                     }
                  }

                  int var29 = var20.changed();
                  this.note(BlackoutWorld.Work.LAMPS, var29, 0L);
                  this.note(BlackoutWorld.Work.REVERTED, var20.reverted(), 0L);
                  this.note(
                     !var16
                        ? BlackoutWorld.Work.IDLE
                        : (var12 ? BlackoutWorld.Work.EDGE : (var20.done() ? BlackoutWorld.Work.PASS_DONE : BlackoutWorld.Work.PASS_MORE)),
                     1L,
                     System.nanoTime() - var10
                  );
                  if (var29 > 0) {
                     this.districtSound(var1, var8, var15, var5);
                     DhUpdates.mark(var1, var9, var1.getGameTime() + 10L);
                  }

                  int var30 = var29 * var21 + var22 * 8 + (var16 ? 128 : 0);
                  if (!var20.done()) {
                     this.resume.put(var3, var20.next() << 1 | (var15 ? 1 : 0));
                     this.taken.enqueueFirst(var3);
                     return var30;
                  } else {
                     this.queued.remove(var3);
                     if (!var15 && ModAttachments.has(var8, ModAttachments.GRID_DARK)) {
                        ModAttachments.remove(var8, ModAttachments.GRID_DARK);
                     }

                     return var30;
                  }
               }
            }
         }
      }
   }

   private void districtSound(ServerLevel var1, LevelChunk var2, boolean var3, long var4) {
      ChunkPos var6 = var2.getPos();
      long var7 = Districts.of(var6.x, var6.z);
      if (!this.sounded.containsKey(var7)) {
         this.sounded.put(var7, var4);
         int var9 = var6.getMiddleBlockX();
         int var10 = var6.getMiddleBlockZ();
         Vec3 var11 = new Vec3(var9 + 0.5, var2.getHeight(Types.MOTION_BLOCKING, var9 & 15, var10 & 15) + 1, var10 + 0.5);
         S2C.GridDistrict var12 = new S2C.GridDistrict(var11, !var3);

         for (ServerPlayer var14 : var1.players()) {
            double var15 = var14.getX() - var11.x;
            double var17 = var14.getZ() - var11.z;
            if (var15 * var15 + var17 * var17 <= 9216.0) {
               InboundNetwork.sendToPlayer(var14, var12);
            }
         }
      }
   }

   @Nullable
   static LevelChunk inMemory(ServerLevel var0, long var1) {
      ChunkHolder var3 = var0.getChunkSource().chunkMap.getVisibleChunkIfPresent(var1);
      return var3 == null ? null : (LevelChunk)var3.getFullChunkFuture().getNow(ChunkHolder.UNLOADED_LEVEL_CHUNK).left().orElse(null);
   }

   public boolean idle() {
      return this.sweeps.isEmpty() && this.relight.isEmpty() && this.queueEmpty();
   }

   private static final class Sweep {
      final Outage outage;
      final boolean restore;
      final int minX;
      final int maxX;
      final int maxZ;
      int row;
      final Long2ObjectOpenHashMap<LongArrayList> byDue = new Long2ObjectOpenHashMap();
      long first = Long.MAX_VALUE;
      long last = Long.MIN_VALUE;
      long cursor = Long.MIN_VALUE;

      Sweep(Outage var1, boolean var2) {
         this.outage = var1;
         this.restore = var2;
         double var3 = var1.radius() + 120.0;
         this.minX = (int)Math.floor((var1.x() - var3) / 16.0);
         this.maxX = (int)Math.floor((var1.x() + var3) / 16.0);
         this.row = (int)Math.floor((var1.z() - var3) / 16.0);
         this.maxZ = (int)Math.floor((var1.z() + var3) / 16.0);
      }

      boolean built() {
         return this.row > this.maxZ;
      }

      void buildRow() {
         int var1 = this.row++;

         for (int var2 = this.minX; var2 <= this.maxX; var2++) {
            long var3 = Districts.of(var2, var1);
            if (this.outage.covers(var3)) {
               long var5 = this.restore ? this.outage.lightAt(var3) : this.outage.darkAt(var3);
               if (var5 != Long.MAX_VALUE) {
                  ((LongArrayList)this.byDue.computeIfAbsent(var5, var0 -> new LongArrayList())).add(ChunkPos.asLong(var2, var1));
                  this.first = Math.min(this.first, var5);
                  this.last = Math.max(this.last, var5);
               }
            }
         }

         if (this.built() && this.cursor == Long.MIN_VALUE) {
            this.cursor = this.first;
         }
      }

      boolean done() {
         return this.built() && this.cursor > this.last;
      }
   }

   public static enum Work {
      UNIT,
      GONE,
      IDLE,
      STALE,
      RESIGNAL,
      PASS_DONE,
      PASS_MORE,
      EDGE,
      LAMPS,
      REVERTED,
      RELIGHT,
      RELIGHT_WAIT,
      BUILD;
   }
}
