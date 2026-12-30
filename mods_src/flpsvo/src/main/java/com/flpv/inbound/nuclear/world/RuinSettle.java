package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.strike.AreaLoader;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.DiskStatus;
import com.flpv.inbound.work.WorkScheduler;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

final class RuinSettle {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_ruin_settle", Comparator.naturalOrder());
   static final int PENDING = 2048;
   static final int READS = 128;
   private final SettleWindow window = new SettleWindow();
   private CompletableFuture<long[]> layout;
   private long[] order;
   private int loadingLimit;
   private long adaptAt;
   private boolean spare = true;
   private static final int RETRY = 20;
   private final HeapWatch.Tracker heap = new HeapWatch.Tracker();
   private final Map<Long, RuinSettle.Entry> entries = new LinkedHashMap<>();
   private Detonation detonation;
   private RuinProgress.Pass pass;
   private long nextReport;
   private long settled;
   private long loaded;
   private long began;
   private long checkAt;
   private boolean busy;

   boolean busy() {
      return this.busy;
   }

   void work(ServerLevel var1, NuclearEvents var2, WorkClock var3) {
      if (this.detonation != null || var1.getGameTime() >= this.checkAt && (!var2.past().isEmpty() || !var2.detonations().isEmpty())) {
         RuinProgress var4 = RuinProgress.get(var1);
         if (this.detonation == null) {
            if (!var3.canStart()) {
               return;
            }

            long var5 = var3.begin();

            try {
               this.select(var1, var2, var4);
            } finally {
               var3.end(var5);
            }

            if (this.detonation == null) {
               this.checkAt = var1.getGameTime() + 100L;
               return;
            }
         }

         if (this.order == null) {
            if (!this.layout.isDone()) {
               return;
            }

            this.order = this.layout.join();
            this.layout = null;
         }

         long var38 = var1.getGameTime();
         NuclearWorld var7 = NuclearWorld.get(var1);
         long var8 = Math.max(0L, var7.settleMemoryRoom(var1.getHeight()) - this.order.length * 8L);
         if (var8 < 67108864L) {
            var7.trimSettleCache(this.detonation.id(), var3);
            var8 = Math.max(0L, var7.settleMemoryRoom(var1.getHeight()) - this.order.length * 8L);
         }

         boolean var10 = var7.settleCanAdmit() && !this.heap.tight() && var8 > 0L;
         if (var38 >= this.adaptAt) {
            this.window.adapt(externalMillis(var1), ((Integer)InboundConfig.SERVER.workBudgetMs.get()).intValue(), this.spare, var10);
            this.adaptAt = var38 + 20L;
         }

         this.loadingLimit = var10 ? this.window.limit(var8, var1.getHeight()) : 0;
         int var11 = (int)this.entries.values().stream().filter(var0 -> var0.held).count();
         int var12 = (int)this.entries.values().stream().filter(var0 -> var0.read != null).count();
         int var13 = 0;

         for (RuinSettle.Entry var15 : new ArrayList<>(this.entries.values())) {
            if (var13++ >= 2048 || !var3.canStart()) {
               break;
            }

            long var16 = var3.begin();

            try {
               if (var15.held && var38 - var15.heldAt > 6000L) {
                  this.release(var1, var15);
                  var11--;
                  var15.finalBlocks = false;
                  var15.retryAt = var38 + 20L;
                  Inbound.LOG.warn("Ruin settlement: chunk {} did not finish; releasing and retrying", var15.pos);
               }

               if (var15.held) {
                  LevelChunk var18 = NuclearTickets.inMemory(var1, var15.pos.toLong());
                  if (var18 != null) {
                     ScarQueue var19 = NuclearWorld.get(var1).scars();
                     var19.offer(var18, this.detonation);
                     if (ModAttachments.existing(var18, ModAttachments.CHUNK_SCAR).orElse(0) >= this.detonation.id()) {
                        var15.applied = true;
                        this.release(var1, var15);
                        var11--;
                     } else if (var19.waitsNeighbours(var15.pos.toLong()) && var19.tileHoldsLeft() > 0) {
                        var19.holdForTile(var1, var15.pos.toLong());
                     }
                  }
               }

               if (var15.read != null && var15.read.isDone()) {
                  RuinSettle.Header var41;
                  try {
                     var41 = var15.read.join();
                  } catch (RuntimeException var36) {
                     var15.read = null;
                     var12--;
                     var15.retryAt = var38 + 20L;
                     Inbound.LOG.warn("Ruin settlement: chunk {} read failed; retrying", var15.pos, var36);
                     continue;
                  }

                  var15.read = null;
                  var12--;
                  if (!var41.finalBlocks || var41.scar >= this.detonation.id()) {
                     if (var15.held) {
                        var11--;
                     }

                     this.release(var1, var15);
                     this.entries.remove(var15.pos.toLong());
                     this.pass.pending.remove(var15.pos.toLong());
                     var4.setDirty();
                     if (var41.scar >= this.detonation.id()) {
                        this.settled++;
                     }
                     continue;
                  }

                  var15.finalBlocks = true;
                  var15.retryAt = var38 + 20L;
               }

               if (var15.finalBlocks && !var15.applied && !var15.held && var10 && var11 < this.loadingLimit) {
                  StrikeWorld.get(var1).areas().hold(var1, this.area(var15));
                  var15.held = true;
                  var15.heldAt = var38;
                  var11++;
                  this.loaded++;
               }

               if (var15.read == null && !var15.held && (!var15.finalBlocks || var15.applied) && var38 >= var15.retryAt && var12 < 128) {
                  var15.read = read(var1, var15.pos);
                  var12++;
               }

               this.entries.remove(var15.pos.toLong());
               this.entries.put(var15.pos.toLong(), var15);
            } finally {
               var3.end(var16);
            }
         }

         while (var10 && this.entries.size() < 2048 && this.pass.cursor < this.total() && var3.canStart()) {
            long var39 = var3.begin();

            try {
               ChunkPos var40 = new ChunkPos(this.order[(int)(this.pass.cursor++)]);
               if (this.pass.pending.add(var40.toLong())) {
                  this.entries.put(var40.toLong(), new RuinSettle.Entry(var40.toLong()));
               }

               var4.setDirty();
            } finally {
               var3.end(var39);
            }
         }

         this.spare = !var3.overdue();
         if (this.pass.cursor >= this.total() && this.entries.isEmpty()) {
            this.report(var38, true);
            this.pass.complete = true;
            var4.setDirty();
            this.detonation = null;
            this.order = null;
            this.pass = null;
            this.busy = false;
         } else if (var38 >= this.nextReport) {
            this.report(var38, false);
            this.nextReport = var38 + 1200L;
         }
      }
   }

   private void select(ServerLevel var1, NuclearEvents var2, RuinProgress var3) {
      ArrayList<Detonation> var4 = new ArrayList<>(var2.past());
      var4.addAll(var2.detonations());
      var4.sort(Comparator.comparingInt(Detonation::id));
      this.busy = false;

      for (Detonation var6 : var4) {
         RuinProgress.Pass var7 = var3.pass(var6.id());
         if (!var7.complete || !var7.pending.isEmpty()) {
            this.busy = true;
            if (!(var1.getGameTime() < var6.gameTime() + var6.arrivalTicks(Math.hypot(var6.ruinRadius() + 32.0, var6.burst().y - var6.groundY())))) {
               this.detonation = var6;
               this.pass = var7;
               this.layout = CompletableFuture.supplyAsync(() -> layout(var6), Util.backgroundExecutor());
               LongIterator var8 = var7.pending.iterator();

               while (var8.hasNext()) {
                  long var9 = var8.next();
                  this.entries.put(var9, new RuinSettle.Entry(var9));
               }

               this.began = var1.getGameTime();
               this.nextReport = this.began + 1200L;
               this.settled = this.loaded = 0L;
               return;
            }
         }
      }
   }

   static long[] layout(Detonation var0) {
      int var1 = (int)Math.floor(var0.burst().x / 16.0);
      int var2 = (int)Math.floor(var0.burst().z / 16.0);
      int var3 = (int)Math.ceil(var0.ruinRadius() / 16.0) + 1;
      LongArrayList var4 = new LongArrayList();

      for (int var5 = var1 - var3; var5 <= var1 + var3; var5++) {
         for (int var6 = var2 - var3; var6 <= var2 + var3; var6++) {
            ChunkPos var7 = new ChunkPos(var5, var6);
            if (ScarQueue.inRange(var7, var0)) {
               long var8 = (long)(NuclearPrep.horizontal(var7, var0) * 16.0);
               var4.add(var8 << 32 | (long)(var5 - var1 + 32768) << 16 | var6 - var2 + 32768);
            }
         }
      }

      long[] var10 = var4.toLongArray();
      Arrays.sort(var10);

      for (int var11 = 0; var11 < var10.length; var11++) {
         var10[var11] = ChunkPos.asLong(var1 + (int)(var10[var11] >> 16 & 65535L) - 32768, var2 + (int)(var10[var11] & 65535L) - 32768);
      }

      return var10;
   }

   private long total() {
      return this.order.length;
   }

   private static double externalMillis(ServerLevel var0) {
      MinecraftServer var1 = var0.getServer();
      int var2 = var1.getTickCount();
      return Math.max(0.0, var1.getAverageTickTime() - WorkScheduler.ownNanos(var2 - 1) / 1000000.0);
   }

   private static CompletableFuture<RuinSettle.Header> read(ServerLevel var0, ChunkPos var1) {
      return var0.getChunkSource().chunkMap.read(var1).thenApply(var0x -> {
         CompoundTag var1x = (CompoundTag)var0x.orElseGet(CompoundTag::new);
         return new RuinSettle.Header(DiskStatus.of(var1x).blocksFinal(), var1x.getCompound("inbound_attachments").getInt("chunk_scar"));
      });
   }

   private AreaLoader.Area area(RuinSettle.Entry var1) {
      return new AreaLoader.Area(TYPE, var1.pos, 0, new UUID(this.detonation.id(), var1.pos.toLong()), false);
   }

   private void release(ServerLevel var1, RuinSettle.Entry var2) {
      if (var2.held) {
         StrikeWorld.get(var1).areas().release(var1, this.area(var2));
      }

      var2.held = false;
   }

   void clear(ServerLevel var1) {
      for (RuinSettle.Entry var3 : this.entries.values()) {
         this.release(var1, var3);
      }

      this.entries.clear();
      this.detonation = null;
      this.pass = null;
      this.order = null;
      if (this.layout != null) {
         this.layout.cancel(false);
      }

      this.layout = null;
      this.busy = false;
      this.checkAt = 0L;
   }

   int held() {
      return (int)this.entries.values().stream().filter(var0 -> var0.held).count();
   }

   int reads() {
      return (int)this.entries.values().stream().filter(var0 -> var0.read != null).count();
   }

   private void report(long var1, boolean var3) {
      Inbound.LOG
         .info(
            "Ruin settlement #{}: {} of {} positions scanned, {} saved chunks confirmed, {} loads, {} pending ({} held, admission {}, {} reads), {} ticks{}",
            new Object[]{
               this.detonation.id(),
               this.pass.cursor,
               this.total(),
               this.settled,
               this.loaded,
               this.entries.size(),
               this.held(),
               this.loadingLimit,
               this.reads(),
               var1 - this.began,
               var3 ? "; complete" : ""
            }
         );
   }

   private static final class Entry {
      final ChunkPos pos;
      CompletableFuture<RuinSettle.Header> read;
      boolean held;
      boolean applied;
      boolean finalBlocks;
      long retryAt;
      long heldAt;

      Entry(long var1) {
         this.pos = new ChunkPos(var1);
      }
   }

   private record Header(boolean finalBlocks, int scar) {
   }
}
