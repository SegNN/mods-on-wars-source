package com.flpv.inbound.warhead;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.model.FuelPool;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Terrain;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ChunkWatchEvent.Watch;

public final class FuelFires {
   static final int FALL = 64;
   static final int SEARCH = 24;
   static final int RELIGHT = 5;
   static final int QUICK = 5;
   static final int RELIGHT_MAX = 200;
   final List<FuelFires.Pool> pools;
   private int nextId;
   private long relights;
   private long nanos;
   private long ticks;
   public static final Codec<FuelFires> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.INT.fieldOf("next").forGetter(var0x -> var0x.nextId), FuelFires.Pool.CODEC.listOf().fieldOf("pools").forGetter(var0x -> var0x.pools)
         )
         .apply(var0, FuelFires::new)
   );

   public FuelFires() {
      this(0, new ArrayList<>());
   }

   private FuelFires(int var1, List<FuelFires.Pool> var2) {
      this.nextId = var1;
      this.pools = new ArrayList<>(var2);
   }

   public boolean isEmpty() {
      return this.pools.isEmpty();
   }

   public static FuelFires get(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.FUEL_FIRES);
   }

   static FuelPool law(int var0, int var1) {
      return WeaponType.byId(var0).spec().pool(var1);
   }

   static int pour(ServerLevel var0, Vec3 var1, WeaponType var2, long var3, double var5) {
      if (!(Boolean)InboundConfig.SERVER.fire.get()) {
         return 0;
      } else {
         int var7 = var2.spec().pool().cells();
         if (var7 > 0 && var7 <= 64) {
            ArrayList var8 = new ArrayList(var7);

            for (BlockPos var10 : cells(var0, var1, var7)) {
               if (var0.getBlockState(var10).getBlock() instanceof BaseFireBlock || Warheads.igniteIn(var0, var10)) {
                  var8.add(var10.asLong());
               }
            }

            if (var8.isEmpty()) {
               return 0;
            } else {
               FuelFires var11 = get(var0);
               FuelFires.Pool var12 = new FuelFires.Pool(var11.nextId++, var2.id(), var3, var5, var8, 0L, 0L);
               var11.pools.add(var12);
               send(var0, var12);
               return var8.size();
            }
         } else {
            return 0;
         }
      }
   }

   public static int testPour(ServerLevel var0, Vec3 var1, WeaponType var2) {
      return testPour(var0, var1, var2, 0L);
   }

   public static int testPour(ServerLevel var0, Vec3 var1, WeaponType var2, long var3) {
      return testPour(var0, var1, var2, var3, 0.0);
   }

   public static int testPour(ServerLevel var0, Vec3 var1, WeaponType var2, long var3, double var5) {
      return pour(var0, var1, var2, var0.getGameTime() - var3, var5);
   }

   private static void send(ServerLevel var0, FuelFires.Pool var1) {
      if (!(var1.reach <= 0.0)) {
         BlockPos var2 = var1.cells[0];
         InboundNetwork.sendToPlayersNear(var0, (ServerPlayer)null, var2.getX() + 0.5, var2.getY(), var2.getZ() + 0.5, var1.reach, var1.packet());
      }
   }

   public static void onChunkSent(Watch var0) {
      FuelFires var1 = ModAttachments.existingOrNull(var0.getLevel(), ModAttachments.FUEL_FIRES);
      if (var1 != null && !var1.pools.isEmpty()) {
         long var2 = var0.getPos().toLong();

         for (FuelFires.Pool var5 : var1.pools) {
            if (var5.reach > 0.0 && ChunkPos.asLong(var5.cells[0]) == var2) {
               InboundNetwork.sendToPlayer(var0.getPlayer(), var5.packet());
            }
         }
      }
   }

   static List<BlockPos> cells(ServerLevel var0, Vec3 var1, int var2) {
      BlockPos var3 = BlockPos.containing(var1);
      if (!Terrain.ready(var0, var3)) {
         return List.of();
      } else {
         if (!open(var0, var3)) {
            var3 = var3.above();
         }

         if (!open(var0, var3)) {
            return List.of();
         } else {
            BlockPos var4 = land(var0, var3);
            if (var4 == null) {
               return List.of();
            } else {
               Comparator var5 = Comparator.<BlockPos>comparingInt(Vec3i::getY)
                  .thenComparingInt(var1x -> horizontal(var1x, var4))
                  .thenComparingLong(BlockPos::asLong);
               PriorityQueue var6 = new PriorityQueue(var5);
               LongOpenHashSet var7 = new LongOpenHashSet();
               var6.add(var4);
               var7.add(var4.asLong());
               ArrayList var8 = new ArrayList(var2);

               for (int var9 = 0; !var6.isEmpty() && var8.size() < var2 && var9 < 24 * var2; var9++) {
                  BlockPos var10 = (BlockPos)var6.poll();
                  if (holds(var0, var10)) {
                     var8.add(var10);
                  }

                  for (Direction var12 : Plane.HORIZONTAL) {
                     BlockPos var13 = var10.relative(var12);
                     if (Terrain.ready(var0, var13)) {
                        BlockPos var14 = open(var0, var13) ? land(var0, var13) : step(var0, var13);
                        if (var14 != null && var7.add(var14.asLong())) {
                           var6.add(var14);
                        }
                     }
                  }
               }

               var8.sort(Comparator.comparingInt(Vec3i::getY));
               return var8;
            }
         }
      }
   }

   private static BlockPos step(ServerLevel var0, BlockPos var1) {
      BlockPos var2 = var1.above();
      return !var0.getBlockState(var1).getCollisionShape(var0, var1).isEmpty() && var0.isInWorldBounds(var2) && open(var0, var2) ? var2 : null;
   }

   private static int horizontal(BlockPos var0, BlockPos var1) {
      int var2 = var0.getX() - var1.getX();
      int var3 = var0.getZ() - var1.getZ();
      return var2 * var2 + var3 * var3;
   }

   static BlockPos land(ServerLevel var0, BlockPos var1) {
      MutableBlockPos var2 = var1.mutable();

      for (int var3 = 0; var3 <= 64; var3++) {
         BlockPos var4 = var2.below();
         if (!var0.isInWorldBounds(var4)) {
            return null;
         }

         BlockState var5 = var0.getBlockState(var4);
         if (!var5.getFluidState().isEmpty()) {
            return null;
         }

         if (!var5.getCollisionShape(var0, var4).isEmpty()) {
            return var2.immutable();
         }

         var2.move(Direction.DOWN);
      }

      return null;
   }

   static boolean open(ServerLevel var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      return var2.isAir() || var2.getFluidState().isEmpty() && var2.getCollisionShape(var0, var1).isEmpty();
   }

   static boolean holds(ServerLevel var0, BlockPos var1) {
      return Terrain.neighbourhoodReady(var0, var1.getX() >> 4, var1.getZ() >> 4) && BaseFireBlock.getState(var0, var1).canSurvive(var0, var1);
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         FuelFires var3 = ModAttachments.existingOrNull(var2, ModAttachments.FUEL_FIRES);
         if (var3 != null && !var3.pools.isEmpty()) {
            long var4 = System.nanoTime();
            long var6 = var2.getGameTime();
            var3.pools.removeIf(var4x -> {
               boolean var5 = false;

               for (int var6x = 0; var6x < var4x.cells.length; var6x++) {
                  if (!var4x.done(var6x)) {
                     var5 |= var3.hold(var2, var4x, var6x, var6);
                  }
               }

               if (var5) {
                  send(var2, var4x);
               }

               return var4x.finished();
            });
            var3.nanos = var3.nanos + (System.nanoTime() - var4);
            var3.ticks++;
         }
      }
   }

   private boolean hold(ServerLevel var1, FuelFires.Pool var2, int var3, long var4) {
      BlockPos var6 = var2.cells[var3];
      if (!Terrain.neighbourhoodReady(var1, var6.getX() >> 4, var6.getZ() >> 4)) {
         return false;
      } else if (var4 >= var2.out[var3]) {
         burnOut(var1, var6);
         var2.finish(var3, false);
         return false;
      } else {
         BlockPos var7 = var6.below();
         boolean var8 = false;
         if (var1.getBlockState(var7).getCollisionShape(var1, var7).isEmpty()) {
            BlockPos var9 = land(var1, var6);
            if (var9 == null) {
               var2.finish(var3, true);
               return true;
            }

            var6 = var9;
            var2.cells[var3] = var9;
            var2.relight[var3] = var4;
            var2.backoff[var3] = 5;
            var8 = true;
         }

         BlockState var12 = var1.getBlockState(var6);
         if (var12.getBlock() instanceof BaseFireBlock) {
            var2.seen[var3] = var4;
            if (var12.hasProperty(FireBlock.AGE) && (Integer)var12.getValue(FireBlock.AGE) > 0 && !FLPVHousing.blastKeeps(var1, var6)) {
               var1.setBlock(var6, (BlockState)var12.setValue(FireBlock.AGE, 0), 4);
            }

            return var8;
         } else if (!open(var1, var6)) {
            var2.finish(var3, true);
            return true;
         } else {
            if (var4 >= var2.relight[var3]) {
               long var10 = Math.max(0L, var2.seen[var3] - var2.relitAt[var3]);
               var2.backoff[var3] = !var8 && var10 < 5L ? Math.min(200, 2 * var2.backoff[var3]) : 5;
               var2.relight[var3] = var4 + var2.backoff[var3];
               var2.relitAt[var3] = var4;
               if (Warheads.igniteIn(var1, var6)) {
                  this.relights++;
               }
            }

            return var8;
         }
      }
   }

   private static void burnOut(ServerLevel var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      if (var2.getBlock() instanceof BaseFireBlock) {
         BlockPos var3 = var1.below();
         if (!var0.getBlockState(var3).isFireSource(var0, var3, Direction.UP)) {
            for (Direction var7 : Direction.values()) {
               BlockPos var8 = var1.relative(var7);
               if (var0.getBlockState(var8).isFlammable(var0, var8, var7.getOpposite())) {
                  return;
               }
            }

            if (!FLPVHousing.blastKeeps(var0, var1)) {
               var0.removeBlock(var1, false);
            }
         }
      }
   }

   public List<BlockPos> cells() {
      ArrayList var1 = new ArrayList();

      for (FuelFires.Pool var3 : this.pools) {
         for (int var4 = 0; var4 < var3.cells.length; var4++) {
            if (!var3.done(var4)) {
               var1.add(var3.cells[var4]);
            }
         }
      }

      return var1;
   }

   public String stats() {
      return String.format(
         Locale.ROOT,
         "pools %d cells %d relights %d ticks %d mean %.4f ms",
         this.pools.size(),
         this.cells().size(),
         this.relights,
         this.ticks,
         this.ticks == 0L ? 0.0 : this.nanos / 1000000.0 / this.ticks
      );
   }

   public List<S2C.FuelFire> state() {
      return this.pools.stream().map(FuelFires.Pool::packet).toList();
   }

   public long relights() {
      return this.relights;
   }

   static final class Pool {
      static final Codec<FuelFires.Pool> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.INT.fieldOf("id").forGetter(var0x -> var0x.id),
               Codec.INT.fieldOf("weapon").forGetter(var0x -> var0x.weapon),
               Codec.LONG.fieldOf("blast").forGetter(var0x -> var0x.blastTick),
               Codec.DOUBLE.fieldOf("reach").forGetter(var0x -> var0x.reach),
               Codec.LONG.listOf().fieldOf("cells").forGetter(var0x -> Arrays.stream(var0x.cells).map(BlockPos::asLong).toList()),
               Codec.LONG.fieldOf("smothered").forGetter(var0x -> var0x.smothered),
               Codec.LONG.fieldOf("done").forGetter(var0x -> var0x.done)
            )
            .apply(var0, FuelFires.Pool::new)
      );
      final int id;
      final int weapon;
      final long blastTick;
      final double reach;
      final BlockPos[] cells;
      final long[] out;
      final long[] relight;
      final long[] relitAt;
      final long[] seen;
      final int[] backoff;
      long smothered;
      long done;

      Pool(int var1, int var2, long var3, double var5, List<Long> var7, long var8, long var10) {
         this.id = var1;
         this.weapon = var2;
         this.blastTick = var3;
         this.reach = var5;
         int var12 = var7.size();
         this.cells = new BlockPos[var12];

         for (int var13 = 0; var13 < var12; var13++) {
            this.cells[var13] = BlockPos.of((Long)var7.get(var13));
         }

         this.smothered = var8;
         this.done = var10;
         FuelPool var15 = FuelFires.law(var2, var12);
         this.out = new long[var12];
         this.relight = new long[var12];
         this.relitAt = new long[var12];
         this.seen = new long[var12];
         this.backoff = new int[var12];

         for (int var14 = 0; var14 < var12; var14++) {
            this.out[var14] = var3 + Math.round(20.0 * var15.cellSeconds(var14, var12));
            this.relitAt[var14] = var3;
            this.backoff[var14] = 5;
         }
      }

      boolean done(int var1) {
         return (this.done >>> var1 & 1L) != 0L;
      }

      void finish(int var1, boolean var2) {
         this.done |= 1L << var1;
         if (var2) {
            this.smothered |= 1L << var1;
         }
      }

      boolean finished() {
         return Long.bitCount(this.done) >= this.cells.length;
      }

      S2C.FuelFire packet() {
         return new S2C.FuelFire(this.id, List.of(this.cells), this.smothered, this.weapon, this.blastTick);
      }
   }
}
