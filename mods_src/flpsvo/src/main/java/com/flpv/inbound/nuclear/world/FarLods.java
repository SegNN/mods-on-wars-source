package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.compat.VoxyLods;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.grid.ChunkLights;
import com.flpv.inbound.grid.PowerGrid;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.util.DiskStatus;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.blending.BlendingData;
import net.minecraft.world.ticks.ProtoChunkTicks;
import org.jetbrains.annotations.Nullable;

public final class FarLods {
   public static final int FAR_CHUNKS = 256;
   static final int READS = 16;
   static final int PER_TICK = 8;
   static final int PLAN_WAIT = 1200;
   public static final int VISITS = 256;
   static final int SCANS = 32;
   private static final byte SCANNING = 1;
   private static final byte WHOLE = 2;
   private static final byte FINAL = 3;
   private static final byte PARTIAL = 4;
   private static final byte RUINS = 1;
   private static final byte LIGHTS = 2;
   private static final byte SCORCH = 4;
   static final int SCORCH_QUEUE = 512;
   static final int SHOTS_PER_TICK = 16;
   static final long SHOT_NANOS = 2000000L;
   static final int FEED_PER_TICK = 1024;
   private final ArrayDeque<FarLods.Request> ruinQueue = new ArrayDeque<>();
   private final ArrayDeque<FarLods.Request> lightQueue = new ArrayDeque<>();
   private final ArrayDeque<FarLods.Request> scorchQueue = new ArrayDeque<>();
   private final List<FarLods.Ring> rings = new ArrayList<>();
   private final ConcurrentLinkedQueue<FarLods.Read> shots = new ConcurrentLinkedQueue<>();
   private final Long2ByteOpenHashMap queued = new Long2ByteOpenHashMap();
   private final LongOpenHashSet reading = new LongOpenHashSet();
   private final LongOpenHashSet scorchReading = new LongOpenHashSet();
   private final Long2ByteOpenHashMap again = new Long2ByteOpenHashMap();
   private final Long2ObjectOpenHashMap<Set<UUID>> refreshFor = new Long2ObjectOpenHashMap();
   private final ConcurrentLinkedQueue<FarLods.Built> built = new ConcurrentLinkedQueue<>();
   private final Long2ByteOpenHashMap disk = new Long2ByteOpenHashMap();
   private final ConcurrentLinkedQueue<long[]> scanned = new ConcurrentLinkedQueue<>();
   private int scanning;
   private final FarZone zone = new FarZone();
   @Nullable
   private DiskShots.Format format;
   private long sent;
   private long sentRuins;
   private long sentScorch;
   private long unchanged;
   private long stale;
   private long unread;
   private long noPlan;
   private long partial;
   private int visitsMax;
   private long nextReport;
   private boolean shotFailed;
   @Nullable
   private ChunkPos viewer;

   private static long[] layout(Detonation var0, double var1, double var3) {
      int var5 = Mth.floor(var0.burst().x) >> 4;
      int var6 = Mth.floor(var0.burst().z) >> 4;
      int var7 = Mth.ceil(var3 / 16.0) + 1;
      LongArrayList var8 = new LongArrayList();

      for (int var9 = var5 - var7; var9 <= var5 + var7; var9++) {
         for (int var10 = var6 - var7; var10 <= var6 + var7; var10++) {
            double var11 = NuclearPrep.horizontal(new ChunkPos(var9, var10), var0);
            if (var11 > var1 && var11 <= var3) {
               var8.add((long)(var11 * 16.0) << 32 | (long)(var9 - var5 + 32768) << 16 | var10 - var6 + 32768);
            }
         }
      }

      long[] var13 = var8.toLongArray();
      Arrays.sort(var13);

      for (int var14 = 0; var14 < var13.length; var14++) {
         var13[var14] = ChunkPos.asLong(var5 + (int)(var13[var14] >> 16 & 65535L) - 32768, var6 + (int)(var13[var14] & 65535L) - 32768);
      }

      return var13;
   }

   public static FarLods get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.FAR_LODS);
   }

   public static void request(ServerLevel var0, long var1, boolean var3) {
      get(var0).request(var0, var1, (byte)(var3 ? 1 : 2));
   }

   public static void refresh(ServerLevel var0, long var1, UUID var3) {
      if (DhUpdates.enabled(var0)) {
         if (inWorld(var0, var1)) {
            LevelChunk var4 = var0.getChunkSource().getChunkNow(ChunkPos.getX(var1), ChunkPos.getZ(var1));
            if (var4 != null) {
               VoxyLods.sendTo(var0, var4, var3);
            }
         } else {
            FarLods var9 = get(var0);
            long var5 = var0.getGameTime();
            Set var7 = (Set)var9.refreshFor.get(var1);
            if (var7 != null) {
               var7.add(var3);
            } else if (!var9.queued.containsKey(var1) && !var9.reading.contains(var1)) {
               byte var8;
               if (NuclearWorld.get(var0).prep().arrivedPlan(var0, NuclearEvents.get(var0), var1, var5) != null) {
                  var8 = 1;
               } else if (var9.ringOf(var1, var5) != null && !var9.inHeavyZone(var1, var5)) {
                  var8 = 4;
               } else {
                  if (!PowerGrid.get(var0).dark(ChunkPos.getX(var1), ChunkPos.getZ(var1), var5)) {
                     return;
                  }

                  var8 = 2;
               }

               ((Set)var9.refreshFor.computeIfAbsent(var1, var0x -> new HashSet())).add(var3);
               var9.queue(var0, var1, var8);
            }
         }
      }
   }

   private boolean inHeavyZone(long var1, long var3) {
      FarLods.Ring var5 = this.ringOf(var1, var3);
      return var5 != null && NuclearPrep.horizontal(new ChunkPos(var1), var5.d) <= Math.max(var5.skip, NuclearPrep.heavyRadius(var5.d) + 16.0);
   }

   private void request(ServerLevel var1, long var2, byte var4) {
      if (DhUpdates.enabled(var1) && nearPlayer(var1, var2)) {
         this.refreshFor.remove(var2);
         if (var4 == 4 || !this.front(var1, var2, var4 == 2)) {
            this.queue(var1, var2, var4);
         }
      }
   }

   private boolean front(ServerLevel var1, long var2, boolean var4) {
      int var5 = NuclearWorld.get(var1).prep().frontClaim(var1, var2, var4, var1.getGameTime());
      if (var5 == 2) {
         this.queue(var1, var2, (byte)1);
         this.queue(var1, var2, (byte)2);
      }

      return var5 != 0;
   }

   private void queue(ServerLevel var1, long var2, byte var4) {
      if (this.reading.contains(var2)) {
         this.again.put(var2, (byte)(this.again.get(var2) | var4));
      } else {
         byte var5 = this.queued.get(var2);
         if ((var5 & var4) == 0) {
            this.queued.put(var2, (byte)(var5 | var4));
            long var6 = var1.getGameTime();
            if (var4 == 1) {
               this.ruinQueue.add(new FarLods.Request(var2, var6));
            } else if (var4 == 4 && (var5 & 1) == 0) {
               this.scorchQueue.add(new FarLods.Request(var2, var6));
            } else if (var4 == 2 && var5 == 0) {
               this.lightQueue.add(new FarLods.Request(var2, var6));
            }
         }
      }
   }

   public static void scorch(ServerLevel var0, Detonation var1, boolean var2) {
      if (DhUpdates.enabled(var0)) {
         get(var0).rings.add(new FarLods.Ring(var0, var1, var2 ? NuclearPrep.heavyRadius(var1) + 16.0 : -1.0));
      }
   }

   private void feedRings(ServerLevel var1, long var2) {
      for (FarLods.Ring var5 : this.rings) {
         long[] var6 = var5.order.getNow((long[])null);
         if (var6 != null && !var5.done()) {
            for (int var7 = 1024;
               var7 > 0 && var5.next < var6.length && this.scorchQueue.size() < 512 && ScarQueue.due(var5.d, new ChunkPos(var6[var5.next])) <= var2;
               var5.next++
            ) {
               this.request(var1, var6[var5.next], (byte)4);
               var7--;
            }

            if (var5.next >= var6.length) {
               Inbound.LOG
                  .info(
                     "Far scorch of detonation #{}: all {} chunks to {} m handed to the LOD queue",
                     new Object[]{var5.d.id(), var6.length, Math.round(var5.reach)}
                  );
               var5.order = CompletableFuture.completedFuture(new long[0]);
               var5.next = 0;
            }
         }
      }
   }

   @Nullable
   private FarLods.Ring ringOf(long var1, long var3) {
      for (int var5 = this.rings.size() - 1; var5 >= 0; var5--) {
         if (this.rings.get(var5).covers(var1, var3)) {
            return this.rings.get(var5);
         }
      }

      return null;
   }

   static boolean nearPlayer(ServerLevel var0, long var1) {
      int var3 = ChunkPos.getX(var1);
      int var4 = ChunkPos.getZ(var1);
      ChunkPos var5 = get(var0).viewer;
      if (var5 != null && Math.max(Math.abs(var5.x - var3), Math.abs(var5.z - var4)) <= 256) {
         return true;
      } else {
         for (ServerPlayer var7 : var0.players()) {
            ChunkPos var8 = var7.chunkPosition();
            if (Math.max(Math.abs(var8.x - var3), Math.abs(var8.z - var4)) <= 256) {
               return true;
            }
         }

         return false;
      }
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.FAR_LODS)) {
         get(var2).tick(var2);
      }
   }

   private void tick(ServerLevel var1) {
      if (this.queued.isEmpty()) {
         this.ruinQueue.clear();
         this.lightQueue.clear();
         this.scorchQueue.clear();
      }

      if (!this.refreshFor.isEmpty() && var1.getGameTime() % 20L == 0L) {
         this.refreshFor.keySet().removeIf(var1x -> !this.queued.containsKey(var1x) && !this.reading.contains(var1x));
      }

      if (!this.queued.isEmpty() || !this.reading.isEmpty() || this.scanning != 0 || this.zone.busy() || this.ringsFeeding()) {
         long var2 = var1.getGameTime();

         FarLods.Built var4;
         while ((var4 = this.built.poll()) != null) {
            this.harvest(var1, var4);
         }

         this.shoot(var1);

         long[] var5;
         while ((var5 = this.scanned.poll()) != null) {
            this.scanning--;
            if (this.queued.containsKey(var5[0])) {
               this.disk.put(var5[0], (byte)var5[1]);
            } else {
               this.disk.remove(var5[0]);
            }
         }

         if (!DhUpdates.enabled(var1)) {
            this.clear(var1);
         } else {
            this.feedRings(var1, var2);
            int var6 = DhUpdates.room(var1) - this.reading.size();
            NuclearWorld var7 = NuclearWorld.get(var1);
            NuclearEvents var8 = NuclearEvents.get(var1);
            int var9 = 0;
            int var10 = 0;
            int var11 = Math.min(this.ruinQueue.size(), this.lightQueue.isEmpty() ? 256 : 192);

            for (int var12 = var11; var12 > 0 && var9 < 8 && this.reading.size() < 16 && var6 > 0; var12--) {
               var10++;
               if (this.visit(var1, this.ruinQueue, var7, var8, var2)) {
                  var9++;
                  var6--;
               }
            }

            int var14 = this.lightQueue.isEmpty() ? 8 : 6;

            for (int var13 = Math.min(this.scorchQueue.size(), (this.lightQueue.isEmpty() ? 256 : 192) - var10);
               var13 > 0 && var9 < var14 && this.reading.size() < 16 && this.scorchReading.size() < 8 && var6 > 0;
               var13--
            ) {
               var10++;
               if (this.visit(var1, this.scorchQueue, var7, var8, var2)) {
                  var9++;
                  var6--;
               }
            }

            for (int var15 = Math.min(this.lightQueue.size(), 256 - var10); var15 > 0 && var9 < 8 && this.reading.size() < 16 && var6 > 0; var15--) {
               var10++;
               if (this.visit(var1, this.lightQueue, var7, var8, var2)) {
                  var9++;
                  var6--;
               }
            }

            this.visitsMax = Math.max(this.visitsMax, var10);
            if ((Boolean)InboundConfig.SERVER.nukeFarZone.get()) {
               this.zone.tick(var1);
            } else {
               this.zone.clear(var1);
            }

            if (var2 >= this.nextReport && this.sent + this.unchanged + this.stale + this.unread + this.noPlan + this.partial > 0L) {
               this.nextReport = var2 + 600L;
               Inbound.LOG
                  .info(
                     "Far Distant Horizons LODs ({}): sent {} chunks ({} with ruins, {} scorched), unchanged {}, stale plan {}, unread {}, no plan in time {}, incomplete on disk {} (into the world: {}); queued {} (ruins {}, scorch {}), reading {}{}",
                     new Object[]{
                        var1.dimension().location(),
                        this.sent,
                        this.sentRuins,
                        this.sentScorch,
                        this.unchanged,
                        this.stale,
                        this.unread,
                        this.noPlan,
                        this.partial,
                        this.zone.summary(),
                        this.queued.size(),
                        this.ruinQueue.size(),
                        this.scorchQueue.size(),
                        this.reading.size(),
                        this.ringSummary()
                     }
                  );
            }
         }
      }
   }

   private boolean ringsFeeding() {
      for (FarLods.Ring var2 : this.rings) {
         if (!var2.done()) {
            return true;
         }
      }

      return !this.shots.isEmpty();
   }

   private String ringSummary() {
      StringBuilder var1 = new StringBuilder();

      for (FarLods.Ring var3 : this.rings) {
         long[] var4 = var3.order.getNow((long[])null);
         if (var4 != null && var3.next < var4.length) {
            var1.append(String.format(Locale.ROOT, "; scorch of detonation #%d: %d of %d chunks to %.0f m", var3.d.id(), var3.next, var4.length, var3.reach));
         }
      }

      return var1.toString();
   }

   private void shoot(ServerLevel var1) {
      if (!this.shots.isEmpty()) {
         ArrayList var2 = new ArrayList();
         ArrayList var3 = new ArrayList();
         int var4 = 0;
         long var5 = System.nanoTime() + 2000000L;

         FarLods.Read var7;
         while ((var7 = this.shots.peek()) != null) {
            String var8 = var7.scorch.read().skip();
            if (var8 == null && (var4 >= 16 || !var2.isEmpty() && System.nanoTime() >= var5 || RuinWorkers.inFlight() + var2.size() >= RuinWorkers.capacity())) {
               break;
            }

            this.shots.poll();
            if (var8 != null) {
               this.built.add(new FarLods.Built(var7.chunk, (ProtoChunk)null, false, var7.lights, var8));
            } else {
               DiskShots.Read var9 = var7.scorch.read();
               var4 += var9.cost();

               try {
                  var3.add(ChunkShot.fromDisk(var9.primed(Blast.SERVER), (RuinContext.Applied)null, (RuinPlan)null, false));
                  var2.add(var7);
               } catch (RuntimeException var14) {
                  if (!this.shotFailed) {
                     Inbound.LOG
                        .warn(
                           "Far Distant Horizons LODs: snapshot of chunk {} failed, it stays without the scorch (further failures are counted as unread)",
                           new ChunkPos(var7.chunk),
                           var14
                        );
                  }

                  this.shotFailed = true;
                  this.built.add(new FarLods.Built(var7.chunk, (ProtoChunk)null, false, var7.lights, "snapshot error: " + var14));
               }
            }
         }

         if (!var2.isEmpty()) {
            RuinPlanner.ensureOwnStates();
            Blast.PropsView var15 = Blast.publish();
            boolean var16 = false;
            DiskShots.Format var10 = this.format;

            for (int var11 = 0; var11 < var2.size(); var11++) {
               FarLods.Read var12 = (FarLods.Read)var2.get(var11);
               RuinContext.Grid var13 = var12.ring.ruins.scorchGrid(var1, (ChunkShot)var3.get(var11), var15);
               CompletableFuture.<FarLods.Built>supplyAsync(
                     () -> build(var10, var12.scorch.sections(), RuinPlanner.scorch(var13), var16, var12.lights, true),
                     RuinWorkers.executor(RuinWorkers.Priority.FAR)
                  )
                  .exceptionally(var1x -> new FarLods.Built(var12.chunk, (ProtoChunk)null, false, var12.lights, "error: " + var1x))
                  .thenAccept(this.built::add);
            }
         }
      }
   }

   private boolean visit(ServerLevel var1, ArrayDeque<FarLods.Request> var2, NuclearWorld var3, NuclearEvents var4, long var5) {
      FarLods.Request var7 = (FarLods.Request)var2.poll();
      byte var8 = this.queued.get(var7.chunk);
      if (var8 != 0 && (var2 == this.ruinQueue || (var8 & 1) == 0) && (var2 != this.lightQueue || (var8 & 4) == 0)) {
         if (var8 == 2) {
            int var9 = var3.prep().frontClaim(var1, var7.chunk, true, var5);
            if (var9 == 1) {
               this.done(var7.chunk);
               return false;
            }

            if (var9 == 2) {
               this.queued.put(var7.chunk, (byte)3);
               this.ruinQueue.add(new FarLods.Request(var7.chunk, var5));
               return false;
            }
         }

         boolean var16 = (var8 & 1) != 0;
         ChunkPos var10 = new ChunkPos(var7.chunk);
         if (inWorld(var1, var7.chunk)) {
            this.done(var7.chunk);
            return false;
         } else {
            RuinPlan var11 = var3.prep().arrivedPlan(var1, var4, var7.chunk, var5);
            if (var11 == null && var16) {
               byte var12 = this.disk.get(var7.chunk);
               if (var12 == 0 && this.scanning < 32) {
                  this.scan(var1, var7.chunk);
                  var12 = 1;
               }

               if (var12 == 4) {
                  this.done(var7.chunk);
                  if ((Boolean)InboundConfig.SERVER.nukeFarZone.get()) {
                     this.zone.offer(var7.chunk);
                  }

                  this.partial++;
                  return false;
               }

               if (var12 != 2 && var12 != 3 || var5 - var7.since < 1200L) {
                  var2.add(var7);
                  return false;
               }

               this.noPlan++;
               if (var12 == 3) {
                  this.done(var7.chunk);
                  if ((Boolean)InboundConfig.SERVER.nukeFarZone.get()) {
                     this.zone.offer(var7.chunk);
                  }

                  return false;
               }

               if ((var8 & 2) == 0 && this.ringOf(var7.chunk, var5) == null) {
                  this.done(var7.chunk);
                  return false;
               }
            }

            this.done(var7.chunk);
            if (this.format == null) {
               this.format = DiskShots.Format.of(var1);
            }

            this.reading.add(var7.chunk);
            DiskShots.Format var17 = this.format;
            boolean var13 = false;
            boolean var14 = (var8 & 2) != 0 && !this.refreshFor.containsKey(var7.chunk);
            FarLods.Ring var15 = var11 == null ? this.ringOf(var7.chunk, var5) : null;
            if (var15 != null) {
               this.scorchReading.add(var7.chunk);
               DiskShots.readScorch(var17, var10).thenAccept(var4x -> this.shots.add(new FarLods.Read(var7.chunk, var15, var4x, var14)));
               return true;
            } else {
               DiskShots.readSections(var17, var10)
                  .thenApply(var4x -> build(var17, var4x, var11, var13, var14, false))
                  .exceptionally(var1x -> new FarLods.Built(var7.chunk, (ProtoChunk)null, false, false, "error: " + var1x))
                  .thenAccept(this.built::add);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void done(long var1) {
      this.queued.remove(var1);
      if (this.disk.get(var1) != 1) {
         this.disk.remove(var1);
      }
   }

   private void scan(ServerLevel var1, long var2) {
      this.disk.put(var2, (byte)1);
      this.scanning++;
      ConcurrentLinkedQueue var4 = this.scanned;
      DiskStatus.scan(var1, new ChunkPos(var2)).thenAccept(var3 -> {
         long[] var4x = new long[]{var2, 0L};

         var4x[1] = switch (var3) {
            case WHOLE -> 2L;
            case FINAL -> 3L;
            case PARTIAL -> 4L;
         };
         var4.add(var4x);
      });
   }

   static FarLods.Built build(DiskShots.Format var0, DiskShots.Sections var1, @Nullable RuinPlan var2, boolean var3, boolean var4, boolean var5) {
      long var6 = var1.pos().toLong();
      if (var1.skip() != null) {
         return new FarLods.Built(var6, (ProtoChunk)null, false, var4, var1.skip());
      } else {
         int var8 = var2 == null ? 0 : var2.applyToCopy(var1.sections(), var3, var0.biomes(), var0.minSection());
         if (var8 < 0) {
            return new FarLods.Built(var6, (ProtoChunk)null, false, var4, "stale plan");
         } else {
            ProtoChunk var9 = new ProtoChunk(
               var1.pos(),
               UpgradeData.EMPTY,
               var1.sections(),
               new ProtoChunkTicks(),
               new ProtoChunkTicks(),
               LevelHeightAccessor.create(var0.minY(), var0.height()),
               var0.biomes(),
               (BlendingData)null
            );
            return new FarLods.Built(var6, var9, var2 != null && var2.changedBlocks() + var2.fireCount() + var8 > 0, var4, (String)null, var5);
         }
      }
   }

   private void harvest(ServerLevel var1, FarLods.Built var2) {
      this.reading.remove(var2.chunk);
      this.scorchReading.remove(var2.chunk);
      byte var3 = this.again.remove(var2.chunk);

      for (byte var7 : new byte[]{1, 4, 2}) {
         if ((var3 & var7) != 0) {
            this.queue(var1, var2.chunk, var7);
         }
      }

      if (var2.copy == null) {
         if ("stale plan".equals(var2.skip)) {
            this.stale++;
         } else {
            this.unread++;
         }
      } else if (!inWorld(var1, var2.chunk) && (var2.ruined || !this.front(var1, var2.chunk, true))) {
         boolean var9 = PowerGrid.get(var1).dark(ChunkPos.getX(var2.chunk), ChunkPos.getZ(var2.chunk), var1.getGameTime());
         int var10 = var9 ? ChunkLights.applyToCopy(var2.copy.getSections(), true) : 0;
         Set<UUID> var11 = (Set<UUID>)this.refreshFor.remove(var2.chunk);
         if (!var2.ruined && var10 == 0 && !var2.lights) {
            this.unchanged++;
         } else if (var11 != null) {
            for (UUID var8 : var11) {
               VoxyLods.sendTo(var1, var2.copy, var8);
            }
         } else {
            DhUpdates.offer(var1, var2.copy);
            this.sent++;
            if (var2.ruined && var2.scorched) {
               this.sentScorch++;
            } else if (var2.ruined) {
               this.sentRuins++;
            }
         }
      }
   }

   public static CompletableFuture<ChunkAccess> savedCopy(ServerLevel var0, long var1) {
      DiskShots.Format var3 = DiskShots.Format.of(var0);
      return DiskShots.readSections(var3, new ChunkPos(var1)).thenApply(var1x -> {
         if (var1x.skip() != null && var1x.skip().startsWith("read error:")) {
            throw new IllegalStateException(var1x.skip());
         } else {
            return build(var3, var1x, (RuinPlan)null, false, false, false).copy();
         }
      });
   }

   @Nullable
   public static ProtoChunk testCopy(ServerLevel var0, LevelChunk var1, @Nullable RuinPlan var2, boolean var3) {
      DiskShots.Format var4 = DiskShots.Format.of(var0);
      CompoundTag var5 = ChunkSerializer.write(var0, var1);
      FarLods.Built var6 = build(var4, DiskShots.parseSections(var4, var1.getPos(), var5), var2, var3, false, false);
      if (var6.copy == null) {
         return null;
      } else {
         if (PowerGrid.get(var0).dark(var1.getPos().x, var1.getPos().z, var0.getGameTime())) {
            ChunkLights.applyToCopy(var6.copy.getSections(), true);
         }

         return var6.copy;
      }
   }

   static boolean inWorld(ServerLevel var0, long var1) {
      ChunkHolder var3 = var0.getChunkSource().chunkMap.getVisibleChunkIfPresent(var1);
      return var3 != null && var3.getFullChunkFuture().getNow(ChunkHolder.UNLOADED_LEVEL_CHUNK).left().orElse(null) != null;
   }

   public void clear(ServerLevel var1) {
      this.ruinQueue.clear();
      this.lightQueue.clear();
      this.scorchQueue.clear();
      this.rings.clear();
      this.queued.clear();
      this.again.clear();
      this.refreshFor.clear();
      this.disk.long2ByteEntrySet().removeIf(var0 -> var0.getByteValue() != 1);
      this.zone.clear(var1);
   }

   public static void testViewer(ServerLevel var0, @Nullable ChunkPos var1) {
      get(var0).viewer = var1;
   }

   public static void testZoneLoadLimit(ServerLevel var0, int var1) {
      get(var0).zone.loadLimit(var1 >= 0 ? var1 : 2400);
   }

   public int visitsMax() {
      return this.visitsMax;
   }

   public long[] stats() {
      return new long[]{
         this.sent,
         this.sentRuins,
         this.unchanged,
         this.stale,
         this.unread,
         this.noPlan,
         this.partial,
         this.queued.size(),
         this.reading.size(),
         this.sentScorch
      };
   }

   public long[] zoneStats() {
      return this.zone.stats();
   }

   public boolean busy() {
      return !this.queued.isEmpty() || !this.reading.isEmpty() || this.scanning > 0 || this.zone.busy() || this.ringsFeeding();
   }

   record Built(long chunk, @Nullable ProtoChunk copy, boolean ruined, boolean lights, @Nullable String skip, boolean scorched) {
      Built(long var1, @Nullable ProtoChunk var3, boolean var4, boolean var5, @Nullable String var6) {
         this(var1, var3, var4, var5, var6, false);
      }
   }

   private record Read(long chunk, FarLods.Ring ring, DiskShots.Scorch scorch, boolean lights) {
   }

   private record Request(long chunk, long since) {
   }

   private static final class Ring {
      final Detonation d;
      final RuinContext ruins;
      final double skip;
      final double reach;
      CompletableFuture<long[]> order;
      int next;

      Ring(ServerLevel var1, Detonation var2, double var3) {
         this.d = var2;
         this.ruins = new RuinContext(var1, var2);
         this.skip = var3;
         this.reach = RuinPlanner.scorchReach(var2);
         this.order = CompletableFuture.<long[]>supplyAsync(() -> FarLods.layout(var2, var3, this.reach), RuinWorkers.executor(RuinWorkers.Priority.FAR))
            .exceptionally(var1x -> {
               Inbound.LOG.error("Far scorch of detonation #{}: ring layout failed", var2.id(), var1x);
               return new long[0];
            });
      }

      boolean covers(long var1, long var3) {
         ChunkPos var5 = new ChunkPos(var1);
         return NuclearPrep.horizontal(var5, this.d) <= this.reach && ScarQueue.due(this.d, var5) <= var3;
      }

      boolean done() {
         long[] var1 = this.order.getNow((long[])null);
         return var1 != null && this.next >= var1.length;
      }
   }
}
