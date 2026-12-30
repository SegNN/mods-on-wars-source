package com.flpv.inbound.client.map;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

final class LssColumns {
   static final int MAX_WATER_DEPTH = 16;
   static final int MAX_COLORLESS = 8;
   static final int FULL = 256;
   static final int COARSE = 16;
   private static final int PRESENT = 8388608;
   private static final int HEIGHT_BIAS = 2048;
   private static final Predicate<BlockState> MOTION_BLOCKING = Types.MOTION_BLOCKING.isOpaque();

   private LssColumns() {
   }

   static int pack(int var0, int var1, int var2) {
      int var3 = Math.max(0, Math.min(4095, var0 + 2048));
      return 8388608 | var3 | (var1 & 63) << 12 | Math.min(16, Math.max(0, var2)) << 18;
   }

   static boolean present(int var0) {
      return (var0 & 8388608) != 0;
   }

   static int height(int var0) {
      return (var0 & 4095) - 2048;
   }

   static int color(int var0) {
      return var0 >>> 12 & 63;
   }

   static int waterDepth(int var0) {
      return var0 >>> 18 & 31;
   }

   @Nullable
   static TerrainSource.Column column(int var0) {
      return present(var0) ? new TerrainSource.Column(height(var0), MapColor.byId(color(var0)), waterDepth(var0)) : null;
   }

   static int[] summarize(int var0, @Nullable LssColumns.Section[] var1) {
      int[] var2 = new int[256];
      int var3 = var1.length * 16 - 1;

      while (var3 >= 0 && (var1[var3 >> 4] == null || var1[var3 >> 4].empty())) {
         var3 = (var3 & -16) - 1;
      }

      if (var3 < 0) {
         return var2;
      } else {
         int var4 = var0 * 16;

         for (int var5 = 0; var5 < 16; var5++) {
            for (int var6 = 0; var6 < 16; var6++) {
               var2[var5 * 16 + var6] = column(var1, var3, var4, var6, var5);
            }
         }

         return var2;
      }
   }

   private static int column(@Nullable LssColumns.Section[] var0, int var1, int var2, int var3, int var4) {
      int var5;
      for (var5 = var1; var5 >= 0; var5--) {
         LssColumns.Section var6 = var0[var5 >> 4];
         if (var6 != null && !var6.empty()) {
            if (MOTION_BLOCKING.test(var6.block(var3, var5 & 15, var4))) {
               break;
            }
         } else {
            var5 &= -16;
         }
      }

      if (var5 < 0) {
         return 0;
      } else {
         for (int var9 = Math.max(0, var5 + 1 - 8); var5 >= var9; var5--) {
            BlockState var7 = block(var0, var3, var5, var4);
            MapColor var8 = var7 == null ? MapColor.NONE : var7.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (var8 != MapColor.NONE) {
               return pack(var2 + var5 + 1, var8.id, water(var7.getFluidState()) ? waterDepth(var0, var3, var5, var4) : 0);
            }
         }

         return 0;
      }
   }

   @Nullable
   private static BlockState block(@Nullable LssColumns.Section[] var0, int var1, int var2, int var3) {
      LssColumns.Section var4 = var0[var2 >> 4];
      return var4 != null && !var4.empty() ? var4.block(var1, var2 & 15, var3) : null;
   }

   private static boolean water(FluidState var0) {
      return var0.is(FluidTags.WATER) || var0.getType().isSame(Fluids.WATER);
   }

   private static int waterDepth(@Nullable LssColumns.Section[] var0, int var1, int var2, int var3) {
      int var4;
      for (var4 = 1; var4 < 16 && var2 - var4 >= 0; var4++) {
         BlockState var5 = block(var0, var1, var2 - var4, var3);
         if (var5 == null || !water(var5.getFluidState())) {
            break;
         }
      }

      return var4;
   }

   static int[] coarse(int[] var0) {
      int[] var1 = new int[16];

      for (int var2 = 0; var2 < 4; var2++) {
         for (int var3 = 0; var3 < 4; var3++) {
            var1[var2 * 4 + var3] = var0[(4 * var2 + 2) * 16 + 4 * var3 + 2];
         }
      }

      return var1;
   }

   static int at(int[] var0, int var1, int var2) {
      return var0.length == 256 ? var0[(var2 & 15) * 16 + (var1 & 15)] : var0[((var2 & 15) >> 2) * 4 + ((var1 & 15) >> 2)];
   }

   interface Section {
      boolean empty();

      BlockState block(int var1, int var2, int var3);
   }

   static final class Store {
      private static final int FORMAT = 1;
      private static final int MAGIC = 1229738835;
      private final Map<Long, AtomicReferenceArray<int[]>> regions = new ConcurrentHashMap<>();
      private final AtomicInteger chunks = new AtomicInteger();
      private final AtomicInteger full = new AtomicInteger();

      private static long region(int var0, int var1) {
         return ChunkPos.asLong(var0 >> 5, var1 >> 5);
      }

      private static int slot(int var0, int var1) {
         return (var1 & 31) << 5 | var0 & 31;
      }

      void put(int var1, int var2, int[] var3) {
         int[] var4 = this.regions.computeIfAbsent(region(var1, var2), var0 -> new AtomicReferenceArray<>(1024)).getAndSet(slot(var1, var2), var3);
         this.count(var4, var3);
      }

      boolean putIfAbsent(int var1, int var2, int[] var3) {
         boolean var4 = this.regions
            .computeIfAbsent(region(var1, var2), var0 -> new AtomicReferenceArray<>(1024))
            .compareAndSet(slot(var1, var2), (int[])null, var3);
         if (var4) {
            this.count((int[])null, var3);
         }

         return var4;
      }

      private void count(@Nullable int[] var1, int[] var2) {
         if (var1 == null) {
            this.chunks.incrementAndGet();
         }

         this.full.addAndGet((var2.length == 256 ? 1 : 0) - (var1 != null && var1.length == 256 ? 1 : 0));
      }

      @Nullable
      int[] chunk(int var1, int var2) {
         AtomicReferenceArray var3 = this.regions.get(region(var1, var2));
         return var3 == null ? null : (int[])var3.get(slot(var1, var2));
      }

      int get(int var1, int var2) {
         int[] var3 = this.chunk(var1 >> 4, var2 >> 4);
         return var3 == null ? 0 : LssColumns.at(var3, var1, var2);
      }

      int chunks() {
         return this.chunks.get();
      }

      int fullChunks() {
         return this.full.get();
      }

      int coarsen(double var1, double var3, int var5, int var6) {
         if (this.full.get() <= var5) {
            return 0;
         } else {
            ArrayList<long[]> var7 = new ArrayList<>();

            for (Entry var9 : this.regions.entrySet()) {
               int var10 = ChunkPos.getX((Long)var9.getKey());
               int var11 = ChunkPos.getZ((Long)var9.getKey());
               AtomicReferenceArray var12 = (AtomicReferenceArray)var9.getValue();

               for (int var13 = 0; var13 < 1024; var13++) {
                  int[] var14 = (int[])var12.get(var13);
                  if (var14 != null && var14.length == 256) {
                     int var15 = var10 << 5 | var13 & 31;
                     int var16 = var11 << 5 | var13 >> 5;
                     double var17 = var15 * 16 + 8 - var1;
                     double var19 = var16 * 16 + 8 - var3;
                     var7.add(new long[]{ChunkPos.asLong(var15, var16), (long)(var17 * var17 + var19 * var19)});
                  }
               }
            }

            var7.sort(Comparator.<long[]>comparingLong(var0 -> var0[1]).reversed());
            int var21 = 0;

            for (long[] var23 : var7) {
               if (this.full.get() <= var6) {
                  break;
               }

               int var24 = ChunkPos.getX(var23[0]);
               int var25 = ChunkPos.getZ(var23[0]);
               AtomicReferenceArray var26 = this.regions.get(region(var24, var25));
               int[] var27 = (int[])var26.get(slot(var24, var25));
               if (var27 != null && var27.length == 256) {
                  int[] var28 = LssColumns.coarse(var27);
                  if (var26.compareAndSet(slot(var24, var25), var27, var28)) {
                     this.count(var27, var28);
                     var21++;
                  }
               }
            }

            return var21;
         }
      }

      int trim(double var1, double var3, int var5, int var6) {
         if (this.chunks.get() <= var5) {
            return 0;
         } else {
            ArrayList<long[]> var7 = new ArrayList<>();

            for (Entry var9 : this.regions.entrySet()) {
               int var10 = ChunkPos.getX((Long)var9.getKey());
               int var11 = ChunkPos.getZ((Long)var9.getKey());
               AtomicReferenceArray var12 = (AtomicReferenceArray)var9.getValue();

               for (int var13 = 0; var13 < 1024; var13++) {
                  if (var12.get(var13) != null) {
                     int var14 = var10 << 5 | var13 & 31;
                     int var15 = var11 << 5 | var13 >> 5;
                     double var16 = var14 * 16 + 8 - var1;
                     double var18 = var15 * 16 + 8 - var3;
                     var7.add(new long[]{ChunkPos.asLong(var14, var15), (long)(var16 * var16 + var18 * var18)});
                  }
               }
            }

            var7.sort(Comparator.<long[]>comparingLong(var0 -> var0[1]).reversed());
            int var20 = 0;

            for (long[] var22 : var7) {
               if (this.chunks.get() <= var6) {
                  break;
               }

               int var23 = ChunkPos.getX(var22[0]);
               int var24 = ChunkPos.getZ(var22[0]);
               AtomicReferenceArray var25 = this.regions.get(region(var23, var24));
               int[] var26 = (int[])var25.get(slot(var23, var24));
               if (var26 != null && var25.compareAndSet(slot(var23, var24), var26, (int[])null)) {
                  this.chunks.decrementAndGet();
                  if (var26.length == 256) {
                     this.full.decrementAndGet();
                  }

                  var20++;
               }
            }

            return var20;
         }
      }

      void write(DataOutputStream var1) throws IOException {
         var1.writeInt(1229738835);
         var1.writeInt(1);

         for (Entry var3 : this.regions.entrySet()) {
            int var4 = ChunkPos.getX((Long)var3.getKey());
            int var5 = ChunkPos.getZ((Long)var3.getKey());
            AtomicReferenceArray var6 = (AtomicReferenceArray)var3.getValue();

            for (int var7 = 0; var7 < 1024; var7++) {
               int[] var8 = (int[])var6.get(var7);
               if (var8 != null) {
                  var1.writeBoolean(true);
                  var1.writeInt(var4 << 5 | var7 & 31);
                  var1.writeInt(var5 << 5 | var7 >> 5);
                  var1.writeBoolean(var8.length == 256);

                  for (int var12 : var8) {
                     var1.writeInt(var12);
                  }
               }
            }
         }

         var1.writeBoolean(false);
      }

      int read(DataInputStream var1) throws IOException {
         if (var1.readInt() != 1229738835) {
            throw new IOException("not an Inbound LSS terrain file");
         } else {
            int var2 = var1.readInt();
            if (var2 != 1) {
               throw new IOException("format " + var2 + ", expected 1");
            } else {
               int var3;
               for (var3 = 0; var1.readBoolean(); var3++) {
                  int var4 = var1.readInt();
                  int var5 = var1.readInt();
                  int[] var6 = new int[var1.readBoolean() ? 256 : 16];

                  for (int var7 = 0; var7 < var6.length; var7++) {
                     var6[var7] = var1.readInt();
                  }

                  this.putIfAbsent(var4, var5, var6);
               }

               return var3;
            }
         }
      }
   }
}
