package com.flpv.inbound.util;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.registry.ModAttachments;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntBinaryOperator;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.util.SimpleBitStorage.InitializationException;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.event.level.ChunkEvent.Unload;
import org.jetbrains.annotations.Nullable;

public final class TerrainSurvey {
   public static final int GENERATOR_STEP = 8;
   public static final int MAX_READS = 64;
   static final int MAX_QUEUED = 8192;
   static final int GENERATOR_WORKERS = 1;
   static final int MAX_KNOWN = 8192;
   static final int RETRY_TICKS = 200;
   static final int FORGET_TICKS = 6000;
   static final int MAX_POINTS = 65536;
   private final Map<Types, Map<Long, TerrainSurvey.Heights>> known = new EnumMap<>(Types.class);
   private final Map<Types, Map<Long, TerrainSurvey.Order>> pending = new EnumMap<>(Types.class);
   private final Queue<CompletableFuture<?>> reads = new ConcurrentLinkedQueue<>();
   private final TerrainSurvey.Orders toGenerate = new TerrainSurvey.Orders();
   private final Queue<CompletableFuture<?>> generating = new ConcurrentLinkedQueue<>();
   private final AtomicInteger workers = new AtomicInteger();
   private final AtomicInteger reading = new AtomicInteger();
   private final TerrainSurvey.Orders toRead = new TerrainSurvey.Orders();
   private final Set<Types> asked = EnumSet.of(Types.MOTION_BLOCKING);
   private final Map<Long, Integer> points = new ConcurrentHashMap<>();
   private final Queue<TerrainSurvey.Answer> answers = new ConcurrentLinkedQueue<>();
   private static final String HEIGHTMAPS = "Heightmaps";

   public TerrainSurvey() {
      for (Types var4 : Types.values()) {
         this.known.put(var4, new LinkedHashMap<>(16, 0.75F, true));
         this.pending.put(var4, new ConcurrentHashMap<>());
      }
   }

   public static TerrainSurvey get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.TERRAIN_SURVEY);
   }

   @Nullable
   public Terrain.Surface at(ServerLevel var1, Types var2, int var3, int var4) {
      Terrain.View var5 = this.view(var1, var2, var3 >> 4, var4 >> 4);
      return var5 == null ? null : var5.at(var3, var4);
   }

   @Nullable
   Terrain.View view(ServerLevel var1, Types var2, int var3, int var4) {
      long var5 = ChunkPos.asLong(var3, var4);
      if (var1.dimensionType().hasCeiling()) {
         return null;
      } else {
         this.asked.add(var2);
         LevelChunk var7 = Terrain.inMemory(var1, var5);
         if (var7 != null) {
            return new Terrain.View((var2x, var3x) -> var7.getHeight(var2, var2x & 15, var3x & 15) + 1, Terrain.Source.DISK);
         } else {
            TerrainSurvey.Heights var8 = this.cached(var2, var5, var1.getGameTime());
            if (var8 != null) {
               var8.used = var1.getGameTime();
               return var8.y == null ? null : new Terrain.View((var1x, var2x) -> var8.y[(var1x & 15) + (var2x & 15) * 16], var8.source);
            } else {
               this.request(var1, var2, var5, true);
               return null;
            }
         }
      }
   }

   public void ahead(ServerLevel var1, Types var2, Vec3 var3, Vec3 var4) {
      if (!var1.dimensionType().hasCeiling()) {
         GridWalk.walk(var3.x, var3.z, var4.x, var4.z, 16.0, (var3x, var4x) -> {
            for (int var5 = -1; var5 <= 1; var5++) {
               for (int var6 = -1; var6 <= 1; var6++) {
                  long var7 = ChunkPos.asLong(var3x + var5, var4x + var6);
                  if (!Terrain.ready(var1, var3x + var5, var4x + var6) && Terrain.inMemory(var1, var7) == null && !this.known.get(var2).containsKey(var7)) {
                     this.request(var1, var2, var7, false);
                  }
               }
            }

            return true;
         });
      }
   }

   private void request(ServerLevel var1, Types var2, long var3, boolean var5) {
      this.order(var2, var3, var5);
      this.submit(var1, 64);
   }

   @Nullable
   TerrainSurvey.Order order(Types var1, long var2, boolean var4) {
      Map var5 = this.pending.get(var1);
      TerrainSurvey.Order var6 = (TerrainSurvey.Order)var5.get(var2);
      if (var6 != null) {
         if (var4) {
            this.toRead.promote(var6);
            this.toGenerate.promote(var6);
         }

         return var6;
      } else if (this.pendingCount() >= (var4 ? 8192 : 4096)) {
         return null;
      } else {
         TerrainSurvey.Order var7 = new TerrainSurvey.Order(var1, var2, var4);
         var5.put(var2, var7);
         this.toRead.add(var7);
         return var7;
      }
   }

   @Nullable
   TerrainSurvey.Heights cached(Types var1, long var2, long var4) {
      TerrainSurvey.Heights var6 = this.known.get(var1).get(var2);
      if (var6 != null && var4 >= var6.retryAt) {
         this.forget(var2);
         return null;
      } else {
         return var6;
      }
   }

   private boolean current(TerrainSurvey.Order var1) {
      return this.pending.get(var1.type).get(var1.chunk) == var1;
   }

   private void submit(ServerLevel var1, int var2) {
      while (this.reading.get() < var2) {
         TerrainSurvey.Order var3 = this.toRead.poll();
         if (var3 == null) {
            return;
         }

         if (this.current(var3)) {
            this.read(var1, var3);
         }
      }
   }

   private void read(ServerLevel var1, TerrainSurvey.Order var2) {
      this.reading.incrementAndGet();
      CollectFields var3 = DiskStatus.fields(new FieldSelector("Heightmaps", LongArrayTag.TYPE, var2.type.getSerializationKey()));
      int var4 = var1.getMinBuildHeight();
      int var5 = var1.getHeight();
      this.reads.add(var1.getChunkSource().chunkMap.chunkScanner().scanChunk(new ChunkPos(var2.chunk), var3).handle((var6, var7) -> {
         this.reading.decrementAndGet();
         CompoundTag var8;
         if (var7 == null && var3.getResult() instanceof CompoundTag var10) {
            var8 = var10;
         } else {
            var8 = null;
         }

         int[] var11 = var8 == null ? null : decode(var8, var2.type, var4, var5);
         if (var11 != null) {
            this.finish(var2, var11, Terrain.Source.DISK, false);
         } else if (var7 != null) {
            this.finish(var2, (int[])null, Terrain.Source.UNKNOWN, true);
            Inbound.LOG.warn("Terrain survey: reading chunk {} failed", new ChunkPos(var2.chunk), var7);
         } else if (var8 != null && DiskStatus.of(var8).blocksFinal()) {
            this.finish(var2, (int[])null, Terrain.Source.UNKNOWN, false);
         } else if (this.current(var2)) {
            if (this.toGenerate.add(var2)) {
               this.pump(var1);
            } else {
               this.finish(var2, (int[])null, Terrain.Source.UNKNOWN, true);
            }
         }

         return null;
      }));
   }

   void finish(TerrainSurvey.Order var1, @Nullable int[] var2, Terrain.Source var3, boolean var4) {
      this.answers.add(new TerrainSurvey.Answer(var1, var2, var3, var4));
   }

   void publish(long var1) {
      TerrainSurvey.Answer var3;
      while ((var3 = this.answers.poll()) != null) {
         TerrainSurvey.Order var4 = var3.order;
         if (this.pending.get(var4.type).remove(var4.chunk, var4)) {
            this.remember(var4.type, var4.chunk, new TerrainSurvey.Heights(var3.y, var3.source, var1, var3.retry ? var1 + 200L : Long.MAX_VALUE));
         }
      }
   }

   void remember(Types var1, long var2, TerrainSurvey.Heights var4) {
      Map var5 = this.known.get(var1);
      var5.remove(var2);
      var5.put(var2, var4);
      if (var5.size() > 8192) {
         Iterator var6 = var5.keySet().iterator();
         var6.next();
         var6.remove();
      }
   }

   @Nullable
   static int[] decode(CompoundTag var0, Types var1, int var2, int var3) {
      if (DiskStatus.of(var0).blocksFinal() && !var0.contains("Level", 10)) {
         CompoundTag var4 = var0.getCompound("Heightmaps");
         if (!var4.contains(var1.getSerializationKey(), 12)) {
            return null;
         } else {
            SimpleBitStorage var5;
            try {
               var5 = new SimpleBitStorage(Mth.ceillog2(var3 + 1), 256, var4.getLongArray(var1.getSerializationKey()));
            } catch (InitializationException var8) {
               return null;
            }

            int[] var6 = new int[256];

            for (int var7 = 0; var7 < 256; var7++) {
               var6[var7] = var5.get(var7) + var2;
            }

            return var6;
         }
      } else {
         return null;
      }
   }

   private void pump(ServerLevel var1) {
      while (!this.toGenerate.isEmpty()) {
         int var2 = this.workers.get();
         if (var2 >= 1) {
            return;
         }

         if (this.workers.compareAndSet(var2, var2 + 1)) {
            TerrainSurvey.Order var3 = this.toGenerate.poll();
            if (var3 == null) {
               this.workers.decrementAndGet();
               return;
            }

            if (!this.current(var3)) {
               this.workers.decrementAndGet();
            } else {
               this.generating
                  .add(
                     CompletableFuture.<int[]>supplyAsync(() -> this.generate(var1, var3.chunk), Util.backgroundExecutor())
                        .handle(
                           (var3x, var4) -> {
                              if (this.current(var3)) {
                                 if (var3x != null) {
                                    this.finish(var3, var3x, Terrain.Source.GENERATOR, false);
                                 } else {
                                    this.finish(var3, (int[])null, Terrain.Source.UNKNOWN, true);
                                    Inbound.LOG
                                       .warn(
                                          "Terrain survey: generator relief for chunk {} failed; retry in {} ticks",
                                          new Object[]{new ChunkPos(var3.chunk), 200, var4}
                                       );
                                 }
                              }

                              this.workers.decrementAndGet();
                              this.pump(var1);
                              return null;
                           }
                        )
                  );
            }
         }
      }
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.TERRAIN_SURVEY)) {
         TerrainSurvey var3 = get(var2);
         var3.reads.removeIf(CompletableFuture::isDone);
         var3.generating.removeIf(CompletableFuture::isDone);
         long var4 = var2.getGameTime();
         var3.publish(var4);
         var3.submit(var2, 64);
         if (var4 % 1200L == 0L) {
            for (Map<Long, TerrainSurvey.Heights> var7 : var3.known.values()) {
               var7.values().removeIf(var2x -> var4 - var2x.used > 6000L);
            }

            if (var3.points.size() > 65536) {
               var3.points.clear();
            }
         }
      }
   }

   int[] generate(ServerLevel var1, long var2) {
      return cells(ChunkPos.getX(var2) << 4, ChunkPos.getZ(var2) << 4, (var2x, var3) -> this.point(var1, var2x, var3));
   }

   static int[] cells(int var0, int var1, IntBinaryOperator var2) {
      byte var3 = 3;
      int[] var4 = new int[var3 * var3];

      for (int var5 = 0; var5 < var3; var5++) {
         for (int var6 = 0; var6 < var3; var6++) {
            var4[var5 + var6 * var3] = var2.applyAsInt(var0 + var5 * 8, var1 + var6 * 8);
         }
      }

      int[] var10 = new int[256];

      for (int var11 = 0; var11 < 16; var11++) {
         for (int var7 = 0; var7 < 16; var7++) {
            int var8 = var11 / 8;
            int var9 = var7 / 8;
            var10[var11 + var7 * 16] = Math.max(
               Math.max(var4[var8 + var9 * var3], var4[var8 + 1 + var9 * var3]), Math.max(var4[var8 + (var9 + 1) * var3], var4[var8 + 1 + (var9 + 1) * var3])
            );
         }
      }

      return var10;
   }

   private int point(ServerLevel var1, int var2, int var3) {
      long var4 = ChunkPos.asLong(Math.floorDiv(var2, 8), Math.floorDiv(var3, 8));
      Integer var6 = this.points.get(var4);
      if (var6 != null) {
         return var6;
      } else {
         ChunkGenerator var7 = var1.getChunkSource().getGenerator();
         int var8 = Math.max(var7.getSeaLevel(), var7.getBaseHeight(var2, var3, Types.WORLD_SURFACE_WG, var1, var1.getChunkSource().randomState()));
         this.points.put(var4, var8);
         return var8;
      }
   }

   public static void onChunkUnload(Unload var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         TerrainSurvey var3 = get(var2);
         ChunkAccess var4 = var0.getChunk();
         long var5 = var2.getGameTime();
         long var7 = var4.getPos().toLong();
         var3.invalidate(var7);
         if (!var2.dimensionType().hasCeiling() && var4 instanceof LevelChunk) {
            for (Types var10 : var3.asked) {
               if (var4.hasPrimedHeightmap(var10)) {
                  int[] var11 = new int[256];

                  for (int var12 = 0; var12 < 16; var12++) {
                     for (int var13 = 0; var13 < 16; var13++) {
                        var11[var12 + var13 * 16] = var4.getHeight(var10, var12, var13) + 1;
                     }
                  }

                  var3.remember(var10, var7, new TerrainSurvey.Heights(var11, Terrain.Source.DISK, var5));
               }
            }
         }
      }
   }

   public static void onChunkLoad(Load var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.TERRAIN_SURVEY)) {
         get(var2).invalidate(var0.getChunk().getPos().toLong());
      }
   }

   void invalidate(long var1) {
      this.forget(var1);

      for (Map var4 : this.pending.values()) {
         TerrainSurvey.Order var5 = (TerrainSurvey.Order)var4.remove(var1);
         if (var5 != null) {
            this.toRead.remove(var5);
            this.toGenerate.remove(var5);
         }
      }
   }

   public static void settle(ServerLevel var0) {
      if (ModAttachments.has(var0, ModAttachments.TERRAIN_SURVEY)) {
         TerrainSurvey var1 = get(var0);

         while (true) {
            var1.submit(var0, Integer.MAX_VALUE);
            ArrayList<CompletableFuture<?>> var2 = new ArrayList<>(var1.reads);
            var2.addAll(var1.generating);

            for (CompletableFuture<?> var4 : var2) {
               var4.join();
            }

            var1.reads.removeAll(var2);
            var1.generating.removeAll(var2);
            TerrainSurvey.Order var6 = var1.toGenerate.poll();
            if (var6 == null && var1.reads.isEmpty() && var1.generating.isEmpty() && var1.toRead.isEmpty() && var1.workers.get() == 0) {
               var1.publish(var0.getGameTime());
               return;
            }

            if (var6 != null && var1.current(var6)) {
               try {
                  var1.finish(var6, var1.generate(var0, var6.chunk), Terrain.Source.GENERATOR, false);
               } catch (RuntimeException var5) {
                  var1.finish(var6, (int[])null, Terrain.Source.UNKNOWN, true);
               }
            }
         }
      }
   }

   public void forget(long var1) {
      for (Map var4 : this.known.values()) {
         var4.remove(var1);
      }
   }

   public int pendingCount() {
      int var1 = 0;

      for (Map var3 : this.pending.values()) {
         var1 += var3.size();
      }

      return var1;
   }

   private record Answer(TerrainSurvey.Order order, @Nullable int[] y, Terrain.Source source, boolean retry) {
   }

   static final class Heights {
      @Nullable
      final int[] y;
      final Terrain.Source source;
      long used;
      final long retryAt;

      Heights(@Nullable int[] var1, Terrain.Source var2, long var3) {
         this(var1, var2, var3, Long.MAX_VALUE);
      }

      Heights(@Nullable int[] var1, Terrain.Source var2, long var3, long var5) {
         this.y = var1;
         this.source = var2;
         this.used = var3;
         this.retryAt = var5;
      }
   }

   static final class Order {
      final Types type;
      final long chunk;
      volatile boolean urgent;

      Order(Types var1, long var2, boolean var4) {
         this.type = var1;
         this.chunk = var2;
         this.urgent = var4;
      }
   }

   static final class Orders {
      private final Map<TerrainSurvey.Order, TerrainSurvey.Order> urgent = new LinkedHashMap<>();
      private final Map<TerrainSurvey.Order, TerrainSurvey.Order> later = new LinkedHashMap<>();

      synchronized boolean add(TerrainSurvey.Order var1) {
         if (!this.urgent.containsKey(var1) && !this.later.containsKey(var1)) {
            if (this.size() >= 8192) {
               return false;
            } else {
               (var1.urgent ? this.urgent : this.later).put(var1, var1);
               return true;
            }
         } else {
            return true;
         }
      }

      synchronized void promote(TerrainSurvey.Order var1) {
         var1.urgent = true;
         if (this.later.remove(var1) != null) {
            this.urgent.put(var1, var1);
         }
      }

      synchronized void remove(TerrainSurvey.Order var1) {
         this.urgent.remove(var1);
         this.later.remove(var1);
      }

      synchronized TerrainSurvey.Order poll() {
         Map var1 = this.urgent.isEmpty() ? this.later : this.urgent;
         Iterator var2 = var1.keySet().iterator();
         if (!var2.hasNext()) {
            return null;
         } else {
            TerrainSurvey.Order var3 = (TerrainSurvey.Order)var2.next();
            var2.remove();
            return var3;
         }
      }

      synchronized int size() {
         return this.urgent.size() + this.later.size();
      }

      synchronized boolean isEmpty() {
         return this.size() == 0;
      }
   }
}
