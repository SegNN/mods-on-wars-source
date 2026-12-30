package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.SableTerrain;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.flash.FlashChar;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.util.Palettes;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FlashScorch {
   final Detonation d;
   @Nullable
   private final long[] only;
   @Nullable
   private final ColumnScar.Budget fixedBudget;
   @Nullable
   private long[] order;
   private long[] due;
   private boolean[] seen;
   private int next;
   private int seenCount;
   private final Map<Integer, FlashScorch.Build> building = new LinkedHashMap<>();
   private int applied;
   private int stale;
   private int late;
   private int gone;
   private int waiting;
   private int skipped;
   private int failures;
   private int blocks;
   private int fires;
   private long nanos;
   private long lastApplied = -1L;
   private final HeapWatch.Tracker heap = new HeapWatch.Tracker();

   FlashScorch(Detonation var1) {
      this(var1, (long[])null, (ColumnScar.Budget)null);
   }

   private FlashScorch(Detonation var1, @Nullable long[] var2, @Nullable ColumnScar.Budget var3) {
      this.d = var1;
      this.only = var2;
      this.fixedBudget = var3;
   }

   public static FlashScorch forTest(Detonation var0, long[] var1, ColumnScar.Budget var2) {
      return new FlashScorch(var0, (long[])var1.clone(), var2);
   }

   public Detonation detonation() {
      return this.d;
   }

   public int appliedChunks() {
      return this.applied;
   }

   public int waitingChunks() {
      return this.waiting;
   }

   static void mark(LevelChunk var0, int var1) {
      ModAttachments.set(var0, ModAttachments.FLASH_LAYER, var1);
      var0.setUnsaved(true);
   }

   public static boolean marked(LevelChunk var0, int var1) {
      return marks(ModAttachments.existing(var0, ModAttachments.FLASH_LAYER).orElse(0), var1);
   }

   static boolean marks(int var0, int var1) {
      return var1 > 0 && var0 == var1;
   }

   static void unmark(LevelChunk var0, int var1) {
      int var2 = ModAttachments.existing(var0, ModAttachments.FLASH_LAYER).orElse(0);
      if (var2 != 0 && var2 <= var1) {
         ModAttachments.remove(var0, ModAttachments.FLASH_LAYER);
         var0.setUnsaved(true);
      }
   }

   static boolean forgotten(LevelChunk var0, NuclearEvents var1) {
      int var2 = ModAttachments.existing(var0, ModAttachments.FLASH_LAYER).orElse(0);
      if (var2 == 0) {
         return false;
      } else if (ModAttachments.existing(var0, ModAttachments.CHUNK_SCAR).orElse(0) >= var2) {
         unmark(var0, var2);
         return false;
      } else {
         return var1.detonations().stream().noneMatch(var1x -> var1x.id() == var2) && var1.past().stream().noneMatch(var1x -> var1x.id() == var2);
      }
   }

   static void burnOut(ServerLevel var0, LevelChunk var1) {
      LevelChunkSection[] var2 = var1.getSections();
      MutableBlockPos var3 = new MutableBlockPos();
      ChunkPos var4 = var1.getPos();

      for (int var5 = 0; var5 < var2.length; var5++) {
         LevelChunkSection var6 = var2[var5];
         if (!var6.hasOnlyAir() && Palettes.contains(var6.getStates(), var0x -> var0x.getBlock() instanceof BaseFireBlock)) {
            int var7 = var1.getSectionYFromSectionIndex(var5) << 4;

            for (int var8 = 0; var8 < 4096; var8++) {
               BlockState var9 = var6.getBlockState(var8 & 15, var8 >> 8, var8 >> 4 & 15);
               if (var9.getBlock() instanceof BaseFireBlock) {
                  var3.set(var4.getMinBlockX() + (var8 & 15), var7 + (var8 >> 8), var4.getMinBlockZ() + (var8 >> 4 & 15));
                  var0.scheduleTick(var3.immutable(), var9.getBlock(), 30 + (int)(RuinPlanner.hash(var3.getX(), var3.getY(), var3.getZ(), 31) * 10.0));
               }
            }
         }
      }

      ModAttachments.remove(var1, ModAttachments.FLASH_LAYER);
      var1.setUnsaved(true);
   }

   public static boolean burnOutForTest(ServerLevel var0, LevelChunk var1) {
      if (!forgotten(var1, NuclearEvents.get(var0))) {
         return false;
      } else {
         burnOut(var0, var1);
         return true;
      }
   }

   static double reach(Detonation var0) {
      double var1 = 0.0;
      double var3 = var0.ruinRadius();

      for (int var5 = 0; var5 < 40; var5++) {
         double var6 = (var1 + var3) / 2.0;
         Vec3 var8 = new Vec3(var0.burst().x + var6, var0.groundY() + 1.0, var0.burst().z);
         Vec3 var9 = new Vec3(var0.burst().x + var6, var0.burst().y, var0.burst().z);
         double var10 = var0.fluence(var8) * 2.5;
         if (!(var10 >= 5.0) && !FlashChar.possible(var0.fluence(var9), 1) && !FlashChar.possible(var0.fluence(var9), 2)) {
            var3 = var6;
         } else {
            var1 = var6;
         }
      }

      return Math.max(var1, RuinPlanner.scorchReach(var0));
   }

   public boolean work(ServerLevel var1, long var2, WorkClock var4) {
      RuinContext var5 = NuclearWorld.get(var1).ruins(var1, this.d, var2);
      if (this.order == null) {
         if (!var4.canStart()) {
            return false;
         }

         long var6 = var4.begin();
         this.list(var1);
         this.nanos = this.nanos + var4.end(var6);
      }

      ScarQueue var31 = NuclearWorld.get(var1).scars();
      ColumnScar.Budget var7 = this.fixedBudget != null ? this.fixedBudget : var31.budget(var1, this.d);
      Iterator var8 = this.building.entrySet().iterator();

      while (var8.hasNext()) {
         Entry var9 = (Entry)var8.next();
         int var10 = (Integer)var9.getKey();
         FlashScorch.Build var11 = (FlashScorch.Build)var9.getValue();
         if (var11.task.isDone()) {
            if (this.due[var10] <= var2) {
               if (this.seen[var10] ? !var4.canStartVisible(6000000L) : !var4.canStart()) {
                  return false;
               }

               var8.remove();
               long var12 = var4.begin();

               try {
                  this.place(var1, var5, var31, var10, var11.task, var7, var2);
               } catch (RuntimeException var29) {
                  this.failed(var10, var29);
               } finally {
                  this.nanos = this.nanos + var4.end(var12);
               }
            }
         } else if (this.abandoned(var11, var10, var2)) {
            var8.remove();
         }
      }

      while (this.next < this.order.length) {
         int var32 = this.next;
         RuinWorkers.Priority var33 = this.seen[var32] ? RuinWorkers.Priority.SEEN : RuinWorkers.Priority.NEAR;
         if (!RuinWorkers.admit(var33) || (this.seen[var32] ? !var4.canStartVisible(6000000L) : !var4.canStart())) {
            return false;
         }

         this.next++;
         long var34 = this.order[var32];
         LevelChunk var13 = var1.getChunkSource().getChunkNow(ChunkPos.getX(var34), ChunkPos.getZ(var34));
         if (var13 == null) {
            this.gone++;
         } else if (this.ruined(var5, var13)) {
            this.late++;
         } else if (SableTerrain.watched(var1, var13) && !NuclearTickets.neighbourhoodLoaded(var1, var13.getPos(), 1)) {
            this.waiting++;
         } else if (var5.shotBytes() < 536870912L && !this.heap.tight()) {
            long var14 = var4.begin();

            try {
               RuinContext.Grid var16 = var5.flashGrid(var1, var13.getPos(), true);
               this.building.put(var32, new FlashScorch.Build(RuinWorkers.submit(() -> {
                  RuinWorkers.checkStop();
                  return RuinPlanner.flash(var16);
               }, var33)));
            } catch (RuntimeException var27) {
               this.failed(var32, var27);
            } finally {
               this.nanos = this.nanos + var4.end(var14);
            }
         } else {
            this.skipped++;
         }
      }

      if (!this.building.isEmpty()) {
         return false;
      } else {
         Inbound.LOG
            .info(
               "Nuclear detonation #{}: flash scorch — {} of {} chunks ({} seen by players) in {} ticks (pulse {} ticks), {} ms on the server thread; {} blocks, {} fires lit; {} stale, {} after the wave, {} unloaded, {} at aircraft without neighbours, {} over the memory limit{}",
               new Object[]{
                  this.d.id(),
                  this.applied,
                  this.order.length,
                  this.seenCount,
                  this.lastApplied < 0L ? 0L : this.lastApplied - this.d.gameTime(),
                  String.format(Locale.ROOT, "%.1f", this.d.pulseTicks()),
                  this.nanos / 1000000L,
                  this.blocks,
                  this.fires,
                  this.stale,
                  this.late,
                  this.gone,
                  this.waiting,
                  this.skipped,
                  this.failures > 0 ? ", " + this.failures + " failed" : ""
               }
            );
         return true;
      }
   }

   void cancel() {
      for (FlashScorch.Build var2 : this.building.values()) {
         var2.task.cancel(false);
      }

      this.building.clear();
   }

   private boolean abandoned(FlashScorch.Build var1, int var2, long var3) {
      if (!RuinWorkers.started(var1.task)) {
         var1.since = -1L;
         return false;
      } else {
         if (var1.since < 0L) {
            var1.since = var3;
         }

         if (var3 - var1.since < 600L) {
            return false;
         } else {
            var1.task.cancel(true);
            RuinWorkers.expired();
            if (this.failures++ < 3) {
               Inbound.LOG
                  .warn(
                     "Nuclear detonation #{}: flash scorch of chunk {} not ready in {} ticks — abandoned (the wave brings it with the ruins)",
                     new Object[]{this.d.id(), new ChunkPos(this.order[var2]), 600}
                  );
            }

            return true;
         }
      }
   }

   private void failed(int var1, Throwable var2) {
      if (this.failures++ < 3) {
         Inbound.LOG.error("Nuclear detonation #{}: flash scorch of chunk {} failed", new Object[]{this.d.id(), new ChunkPos(this.order[var1]), var2});
      }
   }

   private boolean ruined(RuinContext var1, LevelChunk var2) {
      return var1.applied(var2.getPos().toLong()) != null || ModAttachments.existing(var2, ModAttachments.CHUNK_SCAR).orElse(0) >= this.d.id();
   }

   private void place(ServerLevel var1, RuinContext var2, ScarQueue var3, int var4, Future<RuinPlan> var5, ColumnScar.Budget var6, long var7) {
      long var9 = this.order[var4];

      RuinPlan var11;
      try {
         var11 = (RuinPlan)var5.get();
      } catch (ExecutionException var14) {
         this.failed(var4, var14.getCause());
         return;
      } catch (InterruptedException | CancellationException var15) {
         return;
      }

      LevelChunk var12 = var1.getChunkSource().getChunkNow(ChunkPos.getX(var9), ChunkPos.getZ(var9));
      if (var12 == null) {
         this.gone++;
      } else if (this.ruined(var2, var12)) {
         this.late++;
      } else if (var11.waitsNeighbours(var1, var12) > 0) {
         this.waiting++;
      } else {
         int var13 = var11.applyFlash(var1, var12, this.d, var6);
         if (var13 < 0) {
            this.stale++;
         } else {
            this.applied++;
            this.blocks = this.blocks + var11.changedBlocks();
            this.fires += var13;
            this.lastApplied = var7;
            if (var3.hasPlan(var2, this.d, var9)) {
               var2.dropShot(var9);
            }
         }
      }
   }

   private void list(ServerLevel var1) {
      LongArrayList var2 = new LongArrayList();
      if (this.only != null) {
         var2.addElements(0, this.only);
      } else {
         double var3 = reach(this.d);

         for (ChunkHolder var6 : var1.getChunkSource().chunkMap.getChunks()) {
            ChunkPos var7 = var6.getPos();
            if (NuclearPrep.horizontal(var7, this.d) <= var3 && ScarQueue.inRange(var7, this.d) && var1.getChunkSource().getChunkNow(var7.x, var7.z) != null
               )
             {
               var2.add(var7.toLong());
            }
         }
      }

      List<ServerPlayer> var15 = var1.players();
      int var4 = var2.size();
      double[] var16 = new double[var4];
      boolean[] var17 = new boolean[var4];

      for (int var18 = 0; var18 < var4; var18++) {
         ChunkPos var8 = new ChunkPos(var2.getLong(var18));
         double var9 = Double.MAX_VALUE;

         for (ServerPlayer var12 : var15) {
            if (var1.getChunkSource().chunkMap.getPlayers(var8, false).contains(var12)) {
               var9 = Math.min(var9, Math.hypot(var8.getMiddleBlockX() + 0.5 - var12.getX(), var8.getMiddleBlockZ() + 0.5 - var12.getZ()));
            }
         }

         var17[var18] = var9 < Double.MAX_VALUE || ScarQueue.seenInTest(var8.toLong());
         var16[var18] = var17[var18] ? (var9 < Double.MAX_VALUE ? var9 : 0.0) : 1.0E9 + NuclearPrep.horizontal(var8, this.d);
      }

      Integer[] var19 = new Integer[var4];

      for (int var20 = 0; var20 < var4; var20++) {
         var19[var20] = var20;
      }

      Arrays.sort(var19, (var1x, var2x) -> Double.compare(var16[var1x], var16[var2x]));
      this.order = new long[var4];
      this.due = new long[var4];
      this.seen = new boolean[var4];

      for (int var21 = 0; var21 < var4; var21++) {
         int var22 = var19[var21];
         ChunkPos var10 = new ChunkPos(var2.getLong(var22));
         this.order[var21] = var10.toLong();
         this.seen[var21] = var17[var22];
         if (this.seen[var21]) {
            this.seenCount++;
         }

         double var23 = Mth.clamp(this.d.burst().x, var10.getMinBlockX(), var10.getMaxBlockX() + 1);
         double var13 = Mth.clamp(this.d.burst().z, var10.getMinBlockZ(), var10.getMaxBlockZ() + 1);
         this.due[var21] = this.d.gameTime() + (long)Math.ceil(this.d.flashTicks(this.d.fluence(new Vec3(var23, this.d.groundY() + 1.0, var13)), 5.0));
      }
   }

   private static final class Build {
      final Future<RuinPlan> task;
      long since = -1L;

      Build(Future<RuinPlan> var1) {
         this.task = var1;
      }
   }
}
