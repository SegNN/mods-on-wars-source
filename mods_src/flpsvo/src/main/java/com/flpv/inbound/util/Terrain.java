package com.flpv.inbound.util;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Terrain {
   private static final double EDGE = 0.01;

   private Terrain() {
   }

   public static boolean ready(Level var0, int var1, int var2) {
      return var0 instanceof ServerLevel var3 ? var3.getChunkSource().getChunkNow(var1, var2) != null : var0.hasChunk(var1, var2);
   }

   public static boolean ready(Level var0, BlockPos var1) {
      return ready(var0, var1.getX() >> 4, var1.getZ() >> 4);
   }

   @Nullable
   public static LevelChunk inMemory(ServerLevel var0, long var1) {
      ChunkMap var3 = var0.getChunkSource().chunkMap;
      ChunkHolder var4 = var3.getVisibleChunkIfPresent(var1);
      if (var4 == null) {
         var4 = (ChunkHolder)var3.pendingUnloads.get(var1);
      }

      return var4 == null ? null : (LevelChunk)var4.getFullChunkFuture().getNow(ChunkHolder.UNLOADED_LEVEL_CHUNK).left().orElse(null);
   }

   public static boolean neighbourhoodReady(Level var0, int var1, int var2) {
      for (int var3 = -1; var3 <= 1; var3++) {
         for (int var4 = -1; var4 <= 1; var4++) {
            if (!ready(var0, var1 + var3, var2 + var4)) {
               return false;
            }
         }
      }

      return true;
   }

   public static boolean readyAround(Level var0, Vec3 var1, double var2) {
      for (int var4 = Mth.floor(var1.x - var2) >> 4; var4 <= Mth.floor(var1.x + var2) >> 4; var4++) {
         for (int var5 = Mth.floor(var1.z - var2) >> 4; var5 <= Mth.floor(var1.z + var2) >> 4; var5++) {
            if (!ready(var0, var4, var5)) {
               return false;
            }
         }
      }

      return true;
   }

   public static Vec3 readyUntil(Level var0, Vec3 var1, Vec3 var2) {
      if (!(var0 instanceof ServerLevel)) {
         return var2;
      } else {
         double var3 = readyFraction(var1.x, var1.z, var2.x, var2.z, (var1x, var2x) -> ready(var0, var1x, var2x));
         return var3 >= 1.0 ? var2 : var1.lerp(var2, var3);
      }
   }

   public static boolean readyAlong(Level var0, Vec3 var1, Vec3 var2) {
      return !(var0 instanceof ServerLevel)
         || readyFraction(var1.x, var1.z, var2.x, var2.z, (var1x, var2x) -> ready(var0, var1x, var2x)) >= 1.0;
   }

   public static double readyFraction(double var0, double var2, double var4, double var6, Terrain.ChunkReady var8) {
      double var9 = GridWalk.walk(var0, var2, var4, var6, 16.0, var8::test);
      return var9 >= 1.0 ? 1.0 : Math.max(0.0, var9 - 0.01 / Math.max(1.0E-9, Math.hypot(var4 - var0, var6 - var2)));
   }

   public static double underRelief(Level var0, Vec3 var1, Vec3 var2, Terrain.Allowed var3) {
      double var4 = var2.y - var1.y;
      double[] var6 = new double[]{1.0};
      GridWalk.walk(var1.x, var1.z, var2.x, var2.z, 1.0, (var6x, var7, var8, var10) -> {
         double var12 = var1.y + var4 * (var4 < 0.0 ? var10 : var8);
         if (estimate(var0, Types.MOTION_BLOCKING, var6x, var7, var3).y() > var12) {
            var6[0] = var8;
            return false;
         } else {
            return true;
         }
      });
      return var6[0];
   }

   public static int height(Level var0, Types var1, int var2, int var3) {
      if (var0 instanceof ServerLevel var4) {
         LevelChunk var5 = var4.getChunkSource().getChunkNow(var2 >> 4, var3 >> 4);
         return var5 == null ? var0.getMinBuildHeight() : var5.getHeight(var1, var2 & 15, var3 & 15) + 1;
      } else {
         return var0.getHeight(var1, var2, var3);
      }
   }

   public static Terrain.Surface estimate(Level var0, Types var1, int var2, int var3, Terrain.Allowed var4) {
      return choose(new Terrain.LevelColumn(var0, var1, var2 >> 4, var3 >> 4), var4).at(var2, var3);
   }

   public static Relief relief(Level var0, Terrain.Allowed var1) {
      if (var1 != Terrain.Allowed.RELIEF && var1 != Terrain.Allowed.VIRTUAL_RELIEF) {
         throw new IllegalArgumentException("Relief survey requires a relief source set");
      } else {
         return new Relief.Survey((var2, var3) -> choose(new Terrain.LevelColumn(var0, Types.MOTION_BLOCKING, var2, var3), var1).height());
      }
   }

   static Terrain.View choose(Terrain.Column var0, Terrain.Allowed var1) {
      if (var0.ready()) {
         Terrain.Source var2 = var0.ceiling() ? Terrain.Source.CEILING : Terrain.Source.CHUNK;
         if (var1.permits(var2)) {
            return new Terrain.View(var0::chunkHeight, var2);
         }
      }

      if (var1.survey()) {
         Terrain.View var3 = var0.surveyed();
         if (var3 != null && var1.permits(var3.source())) {
            return var3;
         }
      }

      if (var1.permits(Terrain.Source.CLIENT_MAP)) {
         int var4 = var1.map().orElseThrow();
         if (!var0.outside(var4 - 1)) {
            return Terrain.View.constant(var4, Terrain.Source.CLIENT_MAP);
         }
      }

      if (var0.hasGenerator()) {
         if (var1.permits(Terrain.Source.GENERATOR) && !var1.survey()) {
            return new Terrain.View((var1x, var2x) -> Math.max(var0.sea(), var0.generatorBase(var1x, var2x)), Terrain.Source.GENERATOR);
         }

         if (var1.permits(Terrain.Source.SEA)) {
            return Terrain.View.constant(var0.sea(), Terrain.Source.SEA);
         }
      }

      return Terrain.View.constant(var0.bottom(), Terrain.Source.UNKNOWN);
   }

   public static final class Allowed {
      public static final Terrain.Allowed CHUNK = new Terrain.Allowed(Set.of(Terrain.Source.CHUNK, Terrain.Source.CEILING), Optional.empty(), false);
      public static final Terrain.Allowed FLIGHT = new Terrain.Allowed(Set.of(Terrain.Source.CHUNK, Terrain.Source.SEA), Optional.empty(), false);
      public static final Terrain.Allowed ORDER = new Terrain.Allowed(
         Set.of(Terrain.Source.CHUNK, Terrain.Source.CEILING, Terrain.Source.GENERATOR), Optional.empty(), false
      );
      public static final Terrain.Allowed RELIEF = new Terrain.Allowed(
         Set.of(Terrain.Source.CHUNK, Terrain.Source.CEILING, Terrain.Source.DISK, Terrain.Source.GENERATOR), Optional.empty(), true
      );
      public static final Terrain.Allowed VIRTUAL_RELIEF = new Terrain.Allowed(
         Set.of(Terrain.Source.CHUNK, Terrain.Source.DISK, Terrain.Source.GENERATOR), Optional.empty(), true
      );
      private final Set<Terrain.Source> sources;
      private final Optional<Integer> map;
      private final boolean survey;

      Allowed(Set<Terrain.Source> var1, Optional<Integer> var2, boolean var3) {
         if (var1.contains(Terrain.Source.CLIENT_MAP) != var2.isPresent()) {
            throw new IllegalArgumentException("CLIENT_MAP only with a map hint");
         } else if (var1.contains(Terrain.Source.DISK) && !var3) {
            throw new IllegalArgumentException("DISK only from the background survey");
         } else {
            this.sources = Set.copyOf(var1);
            this.map = var2;
            this.survey = var3;
         }
      }

      public Terrain.Allowed withMap(Optional<Integer> var1) {
         if (var1.isEmpty()) {
            return this;
         } else {
            EnumSet var2 = EnumSet.of(Terrain.Source.CLIENT_MAP);
            var2.addAll(this.sources);
            return new Terrain.Allowed(var2, var1, this.survey);
         }
      }

      boolean permits(Terrain.Source var1) {
         return this.sources.contains(var1);
      }

      boolean survey() {
         return this.survey;
      }

      Optional<Integer> map() {
         return this.map;
      }
   }

   @FunctionalInterface
   public interface ChunkReady {
      boolean test(int var1, int var2);
   }

   interface Column {
      boolean ready();

      int chunkHeight(int var1, int var2);

      boolean ceiling();

      boolean hasGenerator();

      int sea();

      int generatorBase(int var1, int var2);

      boolean outside(int var1);

      int bottom();

      @Nullable
      default Terrain.View surveyed() {
         return null;
      }
   }

   private static final class LevelColumn implements Terrain.Column {
      private final Level level;
      private final Types type;
      private final int cx;
      private final int cz;
      @Nullable
      private LevelChunk readyChunk;

      LevelColumn(Level var1, Types var2, int var3, int var4) {
         this.level = var1;
         this.type = var2;
         this.cx = var3;
         this.cz = var4;
      }

      @Override
      public boolean ready() {
         if (this.level instanceof ServerLevel var2) {
            this.readyChunk = var2.getChunkSource().getChunkNow(this.cx, this.cz);
            return this.readyChunk != null;
         } else {
            return this.level.hasChunk(this.cx, this.cz);
         }
      }

      @Override
      public int chunkHeight(int var1, int var2) {
         if (this.level instanceof ServerLevel) {
            return this.readyChunk == null ? this.level.getMinBuildHeight() : this.readyChunk.getHeight(this.type, var1 & 15, var2 & 15) + 1;
         } else {
            return this.level.getHeight(this.type, var1, var2);
         }
      }

      @Override
      public boolean ceiling() {
         return this.level.dimensionType().hasCeiling();
      }

      @Override
      public boolean hasGenerator() {
         return this.level instanceof ServerLevel;
      }

      @Override
      public int sea() {
         return this.generator().getSeaLevel();
      }

      @Override
      public int generatorBase(int var1, int var2) {
         ServerLevel var3 = (ServerLevel)this.level;
         return this.generator().getBaseHeight(var1, var2, Types.WORLD_SURFACE_WG, var3, var3.getChunkSource().randomState());
      }

      @Nullable
      @Override
      public Terrain.View surveyed() {
         return this.level instanceof ServerLevel var2 && !this.ceiling() ? TerrainSurvey.get(var2).view(var2, this.type, this.cx, this.cz) : null;
      }

      @Override
      public boolean outside(int var1) {
         return this.level.isOutsideBuildHeight(var1);
      }

      @Override
      public int bottom() {
         return this.level.getMinBuildHeight();
      }

      private ChunkGenerator generator() {
         return ((ServerLevel)this.level).getChunkSource().getGenerator();
      }
   }

   public static enum Source {
      CHUNK,
      CEILING,
      DISK,
      CLIENT_MAP,
      GENERATOR,
      SEA,
      UNKNOWN;
   }

   public record Surface(int y, Terrain.Source source) {
      public boolean known() {
         return this.source != Terrain.Source.UNKNOWN;
      }
   }

   record View(IntBinaryOperator height, Terrain.Source source) {
      Terrain.Surface at(int var1, int var2) {
         return new Terrain.Surface(this.height.applyAsInt(var1, var2), this.source);
      }

      static Terrain.View constant(int var0, Terrain.Source var1) {
         return new Terrain.View((var1x, var2) -> var0, var1);
      }
   }
}
