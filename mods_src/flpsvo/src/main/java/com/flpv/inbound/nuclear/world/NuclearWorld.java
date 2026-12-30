package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.flash.FlashShadows;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.radiation.MobFallout;
import com.flpv.inbound.registry.ModAttachments;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class NuclearWorld {
   private static final int SLOW_LOG_PERIOD = 100;
   private final ScarQueue scars = new ScarQueue();
   private final Int2ObjectOpenHashMap<RuinContext> ruins = new Int2ObjectOpenHashMap();
   private static final int RUINS_SWEEP = 100;
   private static final int RUINS_IDLE = 600;
   private final NuclearPrep prep = new NuclearPrep();
   private final RuinSettle settle = new RuinSettle();
   private final List<PulseJob> pulses = new ArrayList<>();
   private final List<FlashShadows> shadows = new ArrayList<>();
   private final List<FlashScorch> scorches = new ArrayList<>();
   private final List<CraterJob> craters = new ArrayList<>();
   private final MobFallout mobFallout = new MobFallout();
   private final LateExposure late = new LateExposure();
   private final BlastFront blast = new BlastFront();
   private long lastFrontNanos;
   private long lastPulseNanos;
   private long lastScorchNanos;
   private long lastCraterNanos;
   private long lastScarNanos;
   private long lastPrepNanos;
   private long lastFalloutNanos;
   private long lastSettleNanos;
   private final LongOpenHashSet unburnt = new LongOpenHashSet();
   private boolean restored;
   private long lastSlowLog = -4611686018427387904L;

   public ScarQueue scars() {
      return this.scars;
   }

   void beforeRuins(ServerLevel var1, Detonation var2, LevelChunk var3) {
      this.blast.remember(var1, var2, var3);
   }

   void buried(Detonation var1, LivingEntity var2) {
      this.blast.bury(var1, var2);
   }

   public Detonation planned(Detonation var1) {
      return this.prep.planned(var1);
   }

   @Nullable
   public long[] frontLodStats(int var1) {
      return this.prep.frontStats(var1);
   }

   NuclearPrep prep() {
      return this.prep;
   }

   public static NuclearWorld get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.NUCLEAR_WORLD);
   }

   RuinContext ruins(ServerLevel var1, Detonation var2, long var3) {
      RuinContext var5 = (RuinContext)this.ruins.get(var2.id());
      if (var5 == null) {
         this.ruins.put(var2.id(), var5 = new RuinContext(var1, var2));
      }

      var5.used = var3;
      return var5;
   }

   @Nullable
   RuinContext ruinsIfKept(int var1) {
      return (RuinContext)this.ruins.get(var1);
   }

   public void forgetRuinsForTest(int var1) {
      RuinContext var2 = (RuinContext)this.ruins.remove(var1);
      if (var2 != null) {
         var2.cancelTasks();
      }
   }

   private void sweepRuins(long var1) {
      if (var1 % 100L == 0L) {
         this.ruins.int2ObjectEntrySet().removeIf(var3 -> {
            if (var1 - ((RuinContext)var3.getValue()).used > 600L && !this.scars.pending(var3.getIntKey())) {
               ((RuinContext)var3.getValue()).cancelTasks();
               return true;
            } else {
               return false;
            }
         });
         if (this.ruins.isEmpty() && this.prep.idle()) {
            releaseBuffers();
         }
      }
   }

   private static void releaseBuffers() {
      Collapse.releaseBuffers();
      Blast.releaseBuffers();
   }

   public boolean busy() {
      return !this.pulses.isEmpty()
         || this.late.busy()
         || !this.shadows.isEmpty()
         || !this.scorches.isEmpty()
         || !this.craters.isEmpty()
         || this.scars.size() > 0
         || !this.prep.idle()
         || this.blast.busy()
         || this.settle.busy();
   }

   long settleMemoryRoom(int var1) {
      long var2 = RuinWorkers.residentBufferBytes(var1);
      ObjectIterator var5 = this.ruins.values().iterator();

      while (var5.hasNext()) {
         RuinContext var4 = (RuinContext)var5.next();
         var2 += var4.retainedBytes();
      }

      return Math.max(0L, 268435456L - var2);
   }

   boolean settleCanAdmit() {
      return this.prep.idle();
   }

   void trimSettleCache(int var1, WorkClock var2) {
      RuinContext var3 = (RuinContext)this.ruins.get(var1);
      if (var3 != null) {
         var3.trimShots(67108864L, var2);
      }
   }

   public int scarInspectedLastTick() {
      return this.scars.inspectedLastTick();
   }

   public int queuedChunks() {
      return this.scars.size();
   }

   public int plannedChunks() {
      return this.prep.plannedChunks();
   }

   public int prepTiles() {
      return this.prep.heldTiles();
   }

   public void stopPrepForHeap() {
      this.prep.stopAllForHeap();
   }

   public int[] ruinStats() {
      return this.scars.ruinStats();
   }

   public long[] scarHolds() {
      return this.scars.heldChunks();
   }

   public int craterJobs() {
      return this.craters.size();
   }

   public int pulseJobs() {
      return this.pulses.size();
   }

   public long[] lastNanos() {
      return new long[]{
         this.lastFrontNanos,
         this.lastPulseNanos,
         this.lastScorchNanos,
         this.lastCraterNanos,
         this.lastScarNanos,
         this.lastPrepNanos,
         this.lastFalloutNanos,
         this.lastSettleNanos
      };
   }

   public String scarSummary() {
      return this.scars.tickSummary();
   }

   public static WorkClock clock(MinecraftServer var0) {
      return ModAttachments.get(var0.overworld(), ModAttachments.NUCLEAR_CLOCK);
   }

   public static void useClock(MinecraftServer var0, WorkClock var1) {
      ModAttachments.set(var0.overworld(), ModAttachments.NUCLEAR_CLOCK, var1);
   }

   public boolean slowLogDue(long var1) {
      if (var1 - this.lastSlowLog < 100L) {
         return false;
      } else {
         this.lastSlowLog = var1;
         return true;
      }
   }

   public void onDetonation(ServerLevel var1, Detonation var2, @Nullable UUID var3) {
      this.pulses.add(new PulseJob(var1, var2, var3));
      FlashShadows var4 = FlashShadows.of(var1, var2);
      if (var4 != null) {
         this.shadows.add(var4);
      }

      this.scorches.add(new FlashScorch(var2));
      this.blast.onDetonation(var2, var3);
      NuclearPrep.Handoff var5 = this.prep.handOff(var1, var2, var1.getGameTime());
      if (var5 != null) {
         var5.ruins().used = var1.getGameTime();
         this.ruins.put(var2.id(), var5.ruins());
         this.scars.scanLoaded(var2, var5.plans(), var5.order());
      } else {
         this.scars.scanLoaded(var2);
      }

      FarLods.scorch(var1, var2, var5 != null);
      if (var2.surface()
         && (Boolean)InboundConfig.SERVER.nukeCrater.get()
         && (Boolean)InboundConfig.SERVER.nukeBlockDamage.get()
         && CraterModel.formsCrater(var2.hobMetres(), var2.yieldKt())) {
         this.craters.add(new CraterJob(var2, 0));
         NuclearEvents.get(var1).craterProgress(var2.id(), 0, false);
      }
   }

   public void onEntityJoin(ServerLevel var1, LivingEntity var2, boolean var3) {
      this.late.joined(var1, var2, var3, this.pulses);
   }

   public void onChunkLoad(ServerLevel var1, LevelChunk var2) {
      this.prep.loaded(var2.getPos().toLong());
      NuclearEvents var3 = NuclearEvents.get(var1);

      for (Detonation var5 : var3.past()) {
         this.scars.offer(var2, var5);
      }

      for (Detonation var7 : var3.detonations()) {
         this.scars.offer(var2, var7);
      }

      if (FlashScorch.forgotten(var2, var3)) {
         this.unburnt.add(var2.getPos().toLong());
      }
   }

   public void onChunkUnload(ServerLevel var1, LevelChunk var2) {
      this.scars.drop(var1, var2.getPos());
      this.unburnt.remove(var2.getPos().toLong());
      ObjectIterator var3 = this.ruins.values().iterator();

      while (var3.hasNext()) {
         RuinContext var4 = (RuinContext)var3.next();
         var4.forget(var2.getPos().toLong());
      }

      this.prep.forget(var2.getPos().toLong());
   }

   public void onChunkSent(ServerLevel var1, LevelChunk var2) {
      this.scars.sent(var2.getPos().toLong(), var1.getGameTime());
   }

   public boolean withholds(ServerLevel var1, long var2) {
      return this.scars.withholds(var2, var1.getGameTime());
   }

   public boolean mayWithhold() {
      return this.scars.mayWithhold();
   }

   public static boolean onServerStopping(MinecraftServer var0) {
      for (ServerLevel var2 : var0.getAllLevels()) {
         if (ModAttachments.has(var2, ModAttachments.NUCLEAR_WORLD)) {
            try {
               get(var2).clear(var2);
            } catch (RuntimeException var4) {
               Inbound.LOG.error("Ruins: shutdown in {} failed with an exception", var2.dimension().location(), var4);
            }
         }
      }

      return RuinWorkers.shutdown();
   }

   public void clear(ServerLevel var1) {
      this.settle.clear(var1);
      this.prep.clear(var1, this.scars);
      FarLods.get(var1).clear(var1);
      this.scars.clear(var1);
      this.ruins.values().forEach(RuinContext::cancelTasks);
      this.ruins.clear();
      this.pulses.clear();
      this.late.clear();
      this.shadows.clear();
      this.scorches.forEach(FlashScorch::cancel);
      this.scorches.clear();
      this.unburnt.clear();
      this.craters.forEach(var1x -> var1x.release(var1));
      this.craters.clear();
      this.blast.clear();
      this.mobFallout.clear();
      releaseBuffers();
   }

   private void burnOut(ServerLevel var1) {
      LongIterator var2 = this.unburnt.longIterator();

      while (var2.hasNext()) {
         long var3 = var2.nextLong();
         LevelChunk var5 = var1.getChunkSource().getChunkNow(ChunkPos.getX(var3), ChunkPos.getZ(var3));
         if (var5 != null) {
            var2.remove();

            try {
               FlashScorch.burnOut(var1, var5);
            } catch (RuntimeException var7) {
               Inbound.LOG.error("Flash scorch: fires of chunk {} could not be scheduled", new ChunkPos(var3), var7);
            }
         }
      }
   }

   public void tick(ServerLevel var1, WorkClock var2) {
      long var3 = var1.getGameTime();
      NuclearEvents var5 = NuclearEvents.get(var1);
      if (!this.restored) {
         this.restore(var5);
      }

      this.sweepRuins(var3);
      ObjectIterator var6 = this.ruins.values().iterator();

      while (var6.hasNext()) {
         RuinContext var7 = (RuinContext)var6.next();
         var7.expire(var3);
      }

      RuinWorkers.adapt(var1.getServer());
      long var31 = System.nanoTime();

      try {
         this.blast.advance(var1, var5.detonations(), var3);
         this.blast.work(var1, var2);
      } catch (RuntimeException var28) {
         Inbound.LOG.error("Blast wave on entities failed with an exception; queued hits dropped", var28);
         this.blast.dropHits();
      }

      this.lastFrontNanos = System.nanoTime() - var31;

      long var9;
      for (var9 = System.nanoTime(); !this.pulses.isEmpty(); this.pulses.remove(0)) {
         PulseJob var11 = this.pulses.get(0);

         try {
            if (!var11.work(var1, var2)) {
               break;
            }
         } catch (RuntimeException var30) {
            Inbound.LOG.error("Thermal pulse of detonation #{} failed with an exception; dropped", var11.detonation().id(), var30);
         }
      }

      try {
         this.late.work(var1, var2, this.pulses);
      } catch (RuntimeException var27) {
         Inbound.LOG.error("Late nuclear exposure failed with an exception; queue dropped", var27);
         this.late.clear();
      }

      for (; !this.shadows.isEmpty(); this.shadows.remove(0)) {
         FlashShadows var32 = this.shadows.get(0);

         try {
            if (!var32.work(var1, var2)) {
               break;
            }
         } catch (RuntimeException var29) {
            Inbound.LOG.error("Flash shadows of detonation #{} failed with an exception; dropped", var32.detonation().id(), var29);
         }
      }

      this.lastPulseNanos = System.nanoTime() - var9;
      if (var3 % 1200L == 0L) {
         this.scars.retainBudgets(var5.detonations().stream().map(Detonation::id).collect(Collectors.toSet()));
      }

      long var33 = System.nanoTime();
      this.digCraters(var1, var5, var2);
      long var13 = System.nanoTime();
      this.lastCraterNanos = var13 - var33;
      this.scars.work(var1, var3, var2);
      long var15 = System.nanoTime();
      this.lastScarNanos = var15 - var13;
      Iterator var17 = this.scorches.iterator();

      while (var17.hasNext()) {
         FlashScorch var18 = (FlashScorch)var17.next();

         try {
            if (var18.work(var1, var3, var2)) {
               var17.remove();
            }
         } catch (RuntimeException var26) {
            Inbound.LOG
               .error("Flash scorch of detonation #{} failed with an exception; dropped (the wave brings it with the ruins)", var18.detonation().id(), var26);
            var18.cancel();
            var17.remove();
         }
      }

      if (!this.unburnt.isEmpty()) {
         this.burnOut(var1);
      }

      long var34 = System.nanoTime();
      this.lastScorchNanos = var34 - var15;

      try {
         this.prep.tick(var1, var5, this.scars, var2);
      } catch (RuntimeException var25) {
         Inbound.LOG.error("Ruin preparation failed with an exception; dropped", var25);
         this.prep.clear(var1, this.scars);
      }

      long var20 = System.nanoTime();
      this.lastPrepNanos = var20 - var34;

      try {
         this.mobFallout.work(var1, var5.detonations(), var2);
      } catch (RuntimeException var24) {
         Inbound.LOG.error("Mob fallout failed with an exception; pass reset", var24);
         this.mobFallout.clear();
      }

      long var22 = System.nanoTime();
      this.lastFalloutNanos = var22 - var20;
      this.settle.work(var1, var5, var2);
      this.lastSettleNanos = System.nanoTime() - var22;
   }

   private void digCraters(ServerLevel var1, NuclearEvents var2, WorkClock var3) {
      while (!this.craters.isEmpty() && var3.canStart()) {
         CraterJob var4 = this.craters.get(0);
         long var5 = var3.begin();

         CraterJob.Step var7;
         try {
            var7 = var4.step(var1, var1.random);
         } catch (RuntimeException var12) {
            Inbound.LOG.error("Crater of detonation #{} failed with an exception; dropped", var4.detonation().id(), var12);
            var4.release(var1);
            this.craters.remove(0);
            continue;
         } finally {
            var3.end(var5);
         }

         var2.craterProgress(var4.detonation().id(), var4.progress(), var7 == CraterJob.Step.DONE);
         if (var7 == CraterJob.Step.DONE) {
            this.craters.remove(0);
         } else {
            if (var7 != CraterJob.Step.WAIT) {
               continue;
            }
            break;
         }
      }
   }

   private void restore(NuclearEvents var1) {
      this.restored = true;
      var1.craters()
         .forEach(
            (var2, var3) -> var1.detonations()
               .stream()
               .filter(var1xx -> var1xx.id() == var2)
               .findFirst()
               .ifPresent(var2x -> this.craters.add(new CraterJob(var2x, var3)))
         );
   }
}
