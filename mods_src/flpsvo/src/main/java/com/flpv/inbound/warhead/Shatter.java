package com.flpv.inbound.warhead;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.world.BlockResponse;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.strike.ImpactCost;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.util.Palettes;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.work.UnitQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Shatter implements UnitQueue.Job {
   private static final int SKIPPED = -1;
   static final int PORTION = 32;
   private static final int SKIPS = 1024;
   static final int SKY_DEPTH = 4;
   private static final Predicate<BlockState> SOLID = Types.MOTION_BLOCKING_NO_LEAVES.isOpaque();
   private static final Direction[] DIRECTIONS = Direction.values();
   @Nullable
   private final BlastArea area;
   private final List<StagedExplosion> after;
   private final Vec3 centre;
   private final Shatter.Zone zone;
   private final BlockPos min;
   private final BlockPos max;
   @Nullable
   private long[] sections;
   private final LongOpenHashSet touched = new LongOpenHashSet();
   private final LongOpenHashSet visited = new LongOpenHashSet();
   private LongArrayList layer = new LongArrayList();
   private LongArrayList nextLayer = new LongArrayList();
   private final MutableBlockPos probe = new MutableBlockPos();
   private int index;
   private long current;
   private int cursor = -1;
   @Nullable
   private BlockState pane;
   private int x0;
   private int y0;
   private int z0;
   private int x1;
   private int y1;
   private int z1;
   static final int PANE_PARTICLES = 16;
   static final int BURST_PARTICLES = 64;

   Shatter(@Nullable BlastArea var1, List<StagedExplosion> var2, Vec3 var3, Shatter.Zone var4) {
      this.area = var1;
      this.after = var2;
      this.centre = var3;
      this.zone = var4;
      this.min = var4.min();
      this.max = var4.max();
   }

   static int now(ServerLevel var0, Vec3 var1, Shatter.Zone var2) {
      Shatter var3 = new Shatter((BlastArea)null, List.of(), var1, var2);
      int var4 = 0;

      while (var3.hasNext(var0)) {
         int var5 = var3.nextPortion(var0, 32);
         if (var5 > 0 && var3.pane != null) {
            var3.burst(var0, var5);
         }

         var4 += Math.max(0, var5);
      }

      return var4;
   }

   static void queue(ServerLevel var0, BlastArea var1, List<StagedExplosion> var2, Vec3 var3, Shatter.Zone var4) {
      StrikeWorld.get(var0).impacts().add(var0, new Shatter(var1.retain(), var2, var3, var4));
   }

   private long[] sections(ServerLevel var1) {
      if (this.sections != null) {
         return this.sections;
      } else {
         int var2 = SectionPos.blockToSectionCoord(this.min.getX());
         int var3 = SectionPos.blockToSectionCoord(this.max.getX());
         int var4 = Math.max(var1.getMinSection(), SectionPos.blockToSectionCoord(this.min.getY()));
         int var5 = Math.min(var1.getMaxSection() - 1, SectionPos.blockToSectionCoord(this.max.getY()));
         int var6 = SectionPos.blockToSectionCoord(this.min.getZ());
         int var7 = SectionPos.blockToSectionCoord(this.max.getZ());
         int var8 = Math.max(0, var5 - var4 + 1);
         int var9 = var7 - var6 + 1;
         long[] var10 = new long[(var3 - var2 + 1) * var8 * var9];
         int var11 = 0;

         for (int var12 = var2; var12 <= var3; var12++) {
            for (int var13 = var4; var13 <= var5; var13++) {
               for (int var14 = var6; var14 <= var7; var14++) {
                  if (this.zone.reaches(var12, var13, var14)) {
                     double var15 = this.centre.distanceToSqr(SectionPos.sectionToBlockCoord(var12, 8), SectionPos.sectionToBlockCoord(var13, 8), SectionPos.sectionToBlockCoord(var14, 8));
                     var10[var11++] = (long)var15 << 32 | ((var12 - var2) * var8 + (var13 - var4)) * var9 + (var14 - var6);
                  }
               }
            }
         }

         Arrays.sort(var10, 0, var11);
         this.sections = new long[var11];

         for (int var17 = 0; var17 < var11; var17++) {
            int var18 = (int)var10[var17];
            this.sections[var17] = SectionPos.asLong(var2 + var18 / (var8 * var9), var4 + var18 / var9 % var8, var6 + var18 % var9);
         }

         return this.sections;
      }
   }

   boolean hasNext(ServerLevel var1) {
      return this.cursor >= 0 || this.index < this.sections(var1).length;
   }

   int nextPortion(ServerLevel var1, int var2) {
      TagKey var3 = this.zone.tag();
      this.pane = null;
      if (this.cursor < 0) {
         this.current = this.sections(var1)[this.index++];
         LevelChunkSection var4 = this.section(var1);
         if (var4 == null || var4.hasOnlyAir() || !var4.maybeHas(var1x -> var1x.is(var3))) {
            return -1;
         }

         if (!Palettes.contains(var4.getStates(), var1x -> var1x.is(var3))) {
            return 0;
         }

         this.cursor = 0;
      }

      LevelChunkSection var19 = this.section(var1);
      if (var19 == null) {
         this.cursor = -1;
         return 0;
      } else {
         int var5 = SectionPos.x(this.current);
         int var6 = SectionPos.z(this.current);
         int var7 = SectionPos.sectionToBlockCoord(var5);
         int var8 = SectionPos.sectionToBlockCoord(SectionPos.y(this.current));
         int var9 = SectionPos.sectionToBlockCoord(var6);
         boolean var10 = Terrain.neighbourhoodReady(var1, var5, var6);
         int var11 = 0;
         int var12 = 0;
         MutableBlockPos var13 = new MutableBlockPos();

         for (int var14 = this.cursor; var14 < 4096; var14++) {
            int var15 = var7 + (var14 & 15);
            int var16 = var8 + (var14 >> 8);
            int var17 = var9 + (var14 >> 4 & 15);
            if (var15 >= this.min.getX()
               && var15 <= this.max.getX()
               && var16 >= this.min.getY()
               && var16 <= this.max.getY()
               && var17 >= this.min.getZ()
               && var17 <= this.max.getZ()) {
               BlockState var18 = var19.getBlockState(var14 & 15, var14 >> 8, var14 >> 4 & 15);
               if (var18.is(var3) && this.zone.breaks(var18, var15, var16, var17)) {
                  var13.set(var15, var16, var17);
                  if ((!this.zone.airborne() || this.open(var1, var15, var16, var17, var3)) && (var10 || Terrain.readyAround(var1, Vec3.atCenterOf(var13), 2.0))) {
                     if (!FLPVHousing.blastKeeps(var1, var13)) {
                        var1.setBlock(var13, Blocks.AIR.defaultBlockState(), var10 ? 3 : 18);
                     }

                     this.touched.add(ChunkPos.asLong(var5, var6));
                     var11++;
                     if (this.pane == null) {
                        this.pane = var18;
                        this.x0 = this.x1 = var15;
                        this.y0 = this.y1 = var16;
                        this.z0 = this.z1 = var17;
                     } else {
                        this.x0 = Math.min(this.x0, var15);
                        this.y0 = Math.min(this.y0, var16);
                        this.z0 = Math.min(this.z0, var17);
                        this.x1 = Math.max(this.x1, var15);
                        this.y1 = Math.max(this.y1, var16);
                        this.z1 = Math.max(this.z1, var17);
                     }
                  }

                  if (++var12 == var2) {
                     this.cursor = var14 + 1;
                     return var11;
                  }
               }
            }
         }

         this.cursor = -1;
         return var11;
      }
   }

   private boolean open(ServerLevel var1, int var2, int var3, int var4, TagKey<Block> var5) {
      this.visited.clear();
      this.layer.clear();
      long var6 = BlockPos.asLong(var2, var3, var4);
      this.visited.add(var6);
      this.layer.add(var6);

      for (int var8 = 1; var8 <= 5 && !this.layer.isEmpty(); var8++) {
         this.nextLayer.clear();

         for (int var9 = 0; var9 < this.layer.size(); var9++) {
            long var10 = this.layer.getLong(var9);

            for (Direction var15 : DIRECTIONS) {
               long var16 = BlockPos.offset(var10, var15);
               if (this.visited.add(var16)) {
                  int var18 = BlockPos.getX(var16);
                  int var19 = BlockPos.getY(var16);
                  int var20 = BlockPos.getZ(var16);
                  if (var19 >= var1.getMaxBuildHeight()) {
                     return true;
                  }

                  if (var19 >= var1.getMinBuildHeight()) {
                     LevelChunk var21 = var1.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(var18), SectionPos.blockToSectionCoord(var20));
                     if (var21 != null) {
                        BlockState var22 = var21.getBlockState(this.probe.set(var18, var19, var20));
                        boolean var23 = !SOLID.test(var22);
                        if (var23 && var19 > var21.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var18, var20)) {
                           return true;
                        }

                        if (var8 <= 4 && (var23 || var22.is(var5))) {
                           this.nextLayer.add(var16);
                        }
                     }
                  }
               }
            }
         }

         LongArrayList var24 = this.layer;
         this.layer = this.nextLayer;
         this.nextLayer = var24;
      }

      return false;
   }

   private void burst(ServerLevel var1, int var2) {
      BlockState var3 = this.pane;
      double var4 = 0.5 * (this.x0 + this.x1) + 0.5;
      double var6 = 0.5 * (this.y0 + this.y1) + 0.5;
      double var8 = 0.5 * (this.z0 + this.z1) + 0.5;
      SoundType var10 = var3.getSoundType(var1, BlockPos.containing(var4, var6, var8), (Entity)null);
      var1.playSound(
         (Player)null,
         var4,
         var6,
         var8,
         var10.getBreakSound(),
         SoundSource.BLOCKS,
         (float)Math.sqrt(var2),
         var10.getPitch() * (0.9F + 0.2F * var1.random.nextFloat())
      );
      var1.sendParticles(
         new BlockParticleOption(ParticleTypes.BLOCK, var3),
         var4,
         var6,
         var8,
         Math.min(64, 16 * var2),
         0.25 * (this.x1 - this.x0 + 1),
         0.25 * (this.y1 - this.y0 + 1),
         0.25 * (this.z1 - this.z0 + 1),
         0.15
      );
   }

   @Nullable
   private LevelChunkSection section(ServerLevel var1) {
      LevelChunk var2 = var1.getChunkSource().getChunkNow(SectionPos.x(this.current), SectionPos.z(this.current));
      if (var2 == null) {
         return null;
      } else {
         int var3 = var2.getSectionIndexFromSectionY(SectionPos.y(this.current));
         return var3 >= 0 && var3 < var2.getSectionsCount() ? var2.getSection(var3) : null;
      }
   }

   @Override
   public boolean ready(ServerLevel var1) {
      return this.area == null || this.area.ready(var1);
   }

   @Override
   public boolean blocked() {
      return Warheads.pending(this.after);
   }

   @Override
   public int unitKind() {
      return ImpactCost.Kind.GLASS.ordinal();
   }

   @Override
   public boolean step(ServerLevel var1) {
      long var2 = System.nanoTime();
      int var4 = -1;

      for (int var5 = 0; this.hasNext(var1) && var4 == -1 && var5 < 1024; var5++) {
         var4 = this.nextPortion(var1, 32);
      }

      var4 = Math.max(0, var4);
      if (var4 > 0 && this.pane != null) {
         this.burst(var1, var4);
      }

      long var8 = System.nanoTime() - var2;
      if (this.area != null) {
         this.area.record(var1, ImpactCost.Kind.GLASS, var8, var4);
      } else {
         StrikeWorld.get(var1).impactCost().add(ImpactCost.Kind.GLASS, var8, var4);
      }

      return this.hasNext(var1);
   }

   @Override
   public void end(ServerLevel var1) {
      long var2 = var1.getGameTime() + 10L;
      this.touched.forEach(var3 -> DhUpdates.mark(var1, new ChunkPos(var3), var2));
      if (this.area != null) {
         this.area.release(var1);
      }
   }

   @Override
   public String describe() {
      return "Glass at " + Mth.floor(this.centre.x) + " " + Mth.floor(this.centre.y) + " " + Mth.floor(this.centre.z);
   }

   record Box(TagKey<Block> tag, BlockPos min, BlockPos max) implements Shatter.Zone {
      static Shatter.Box around(Vec3 var0, int var1, int var2, int var3, TagKey<Block> var4) {
         BlockPos var5 = BlockPos.containing(var0);
         return new Shatter.Box(var4, var5.offset(-var1, -var2, -var1), var5.offset(var1, var3, var1));
      }

      @Override
      public boolean reaches(int var1, int var2, int var3) {
         return true;
      }

      @Override
      public boolean breaks(BlockState var1, int var2, int var3, int var4) {
         return true;
      }

      @Override
      public boolean airborne() {
         return false;
      }
   }

   record Wave(Vec3 centre, double tntKg, double radius) implements Shatter.Zone {
      static Shatter.Wave of(Vec3 var0, double var1) {
         double var3 = BlastModel.kpa(0.68F);
         return new Shatter.Wave(var0, var1, BlastModel.rangeForSurfaceOverpressure(var3, var1));
      }

      @Override
      public TagKey<Block> tag() {
         return ModTags.SHATTERS;
      }

      @Override
      public BlockPos min() {
         return BlockPos.containing(this.centre.subtract(this.radius, this.radius, this.radius));
      }

      @Override
      public BlockPos max() {
         return BlockPos.containing(this.centre.add(this.radius, this.radius, this.radius));
      }

      @Override
      public boolean reaches(int var1, int var2, int var3) {
         double var4 = Mth.clamp(this.centre.x, var1 << 4, (var1 << 4) + 16) - this.centre.x;
         double var6 = Mth.clamp(this.centre.y, var2 << 4, (var2 << 4) + 16) - this.centre.y;
         double var8 = Mth.clamp(this.centre.z, var3 << 4, (var3 << 4) + 16) - this.centre.z;
         return var4 * var4 + var6 * var6 + var8 * var8 <= this.radius * this.radius;
      }

      @Override
      public boolean breaks(BlockState var1, int var2, int var3, int var4) {
         double var5 = Math.sqrt(this.centre.distanceToSqr(var2 + 0.5, var3 + 0.5, var4 + 0.5));
         if (var5 > this.radius) {
            return false;
         } else {
            double var7 = BlastModel.psi(BlastModel.surfaceOverpressureKpa(var5, this.tntKg));
            return BlockResponse.of(var1).breaksAt(var7, Mth.murmurHash3Mixer(Long.hashCode(BlockPos.asLong(var2, var3, var4))));
         }
      }

      @Override
      public boolean airborne() {
         return true;
      }
   }

   sealed interface Zone permits Shatter.Box, Shatter.Wave {
      TagKey<Block> tag();

      BlockPos min();

      BlockPos max();

      boolean reaches(int var1, int var2, int var3);

      boolean breaks(BlockState var1, int var2, int var3, int var4);

      boolean airborne();
   }
}
