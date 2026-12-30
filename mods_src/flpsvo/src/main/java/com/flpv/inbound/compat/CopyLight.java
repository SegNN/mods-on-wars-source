package com.flpv.inbound.compat;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import java.util.IdentityHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

public final class CopyLight {
   final byte[][] block;
   final byte[][] sky;
   private final int sections;
   private static final int[] DX = new int[]{1, -1, 0, 0, 0, 0};
   private static final int[] DY = new int[]{0, 0, 1, -1, 0, 0};
   private static final int[] DZ = new int[]{0, 0, 0, 0, 1, -1};

   private CopyLight(int var1) {
      this.sections = var1;
      this.block = new byte[var1][4096];
      this.sky = new byte[var1][4096];
   }

   public static CopyLight of(LevelChunkSection[] var0, boolean var1) {
      CopyLight var2 = new CopyLight(var0.length);
      int var3 = var0.length * 4096;
      byte[] var4 = new byte[var3];
      byte[] var5 = new byte[var3];
      IdentityHashMap<BlockState, Integer> var6 = new IdentityHashMap<>();

      for (int var7 = 0; var7 < var0.length; var7++) {
         LevelChunkSection var8 = var0[var7];
         if (var8 != null && !var8.hasOnlyAir()) {
            for (int var9 = 0; var9 < 4096; var9++) {
               BlockState var10 = var8.getBlockState(var9 & 15, var9 >> 8, var9 >> 4 & 15);
               int var11 = var6.computeIfAbsent(var10, CopyLight::properties);
               var4[var7 * 4096 + var9] = (byte)(var11 & 15);
               var5[var7 * 4096 + var9] = (byte)(var11 >> 4 & 15);
            }
         }
      }

      int[] var12 = new int[var3];
      if (var1) {
         var2.skyLight(var4, var12);
      }

      var2.blockLight(var4, var5, var12);
      return var2;
   }

   private static int properties(BlockState var0) {
      int var1 = Math.max(0, Math.min(15, var0.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)));
      int var2 = Math.max(0, Math.min(15, var0.getLightEmission(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)));
      return var1 | var2 << 4;
   }

   private int get(byte[][] var1, int var2) {
      return var1[var2 >> 12][var2 & 4095];
   }

   private void skyLight(byte[] var1, int[] var2) {
      int var3 = this.sections * 16;
      int var4 = 0;

      for (int var5 = 0; var5 < 16; var5++) {
         for (int var6 = 0; var6 < 16; var6++) {
            int var7 = 15;

            for (int var8 = var3 - 1; var8 >= 0; var8--) {
               int var9 = cell(var6, var8, var5);
               byte var10 = var1[var9];
               var7 = var7 == 15 && var10 == 0 ? 15 : Math.max(0, var7 - Math.max(1, var10));
               if (var7 == 0) {
                  break;
               }

               this.sky[var9 >> 12][var9 & 4095] = (byte)var7;
               var2[var4++] = var9;
            }
         }
      }

      this.spread(this.sky, var1, var2, var4);
   }

   private void blockLight(byte[] var1, byte[] var2, int[] var3) {
      int var4 = 0;

      for (int var5 = 0; var5 < var2.length; var5++) {
         if (var2[var5] > 0) {
            this.block[var5 >> 12][var5 & 4095] = var2[var5];
            var3[var4++] = var5;
         }
      }

      this.spread(this.block, var1, var3, var4);
   }

   private void spread(byte[][] var1, byte[] var2, int[] var3, int var4) {
      int var5 = this.sections * 16;
      IntArrayFIFOQueue var6 = new IntArrayFIFOQueue(Math.max(16, var4));

      for (int var7 = 0; var7 < var4; var7++) {
         var6.enqueue(var3[var7]);
      }

      while (!var6.isEmpty()) {
         int var18 = var6.dequeueInt();
         int var8 = this.get(var1, var18);
         if (var8 > 1) {
            int var9 = var18 & 15;
            int var10 = var18 >> 4 & 15;
            int var11 = var18 >> 8;

            for (int var12 = 0; var12 < 6; var12++) {
               int var13 = var9 + DX[var12];
               int var14 = var11 + DY[var12];
               int var15 = var10 + DZ[var12];
               if (var13 >= 0 && var13 <= 15 && var15 >= 0 && var15 <= 15 && var14 >= 0 && var14 < var5) {
                  int var16 = cell(var13, var14, var15);
                  int var17 = var8 - Math.max(1, var2[var16]);
                  if (var17 > this.get(var1, var16)) {
                     var1[var16 >> 12][var16 & 4095] = (byte)var17;
                     var6.enqueue(var16);
                  }
               }
            }
         }
      }
   }

   static int cell(int var0, int var1, int var2) {
      return var1 >> 4 << 12 | (var1 & 15) << 8 | var2 << 4 | var0;
   }

   int block(int var1, int var2, int var3) {
      return this.get(this.block, cell(var1, var2, var3));
   }

   int sky(int var1, int var2, int var3) {
      return this.get(this.sky, cell(var1, var2, var3));
   }

   @Nullable
   public DataLayer blockLayer(int var1) {
      return layer(this.block[var1]);
   }

   @Nullable
   public DataLayer skyLayer(int var1) {
      return layer(this.sky[var1]);
   }

   public boolean fullSky(int var1) {
      for (byte var5 : this.sky[var1]) {
         if (var5 != 15) {
            return false;
         }
      }

      return true;
   }

   @Nullable
   private static DataLayer layer(byte[] var0) {
      boolean var1 = false;

      for (byte var5 : var0) {
         if (var5 != 0) {
            var1 = true;
            break;
         }
      }

      if (!var1) {
         return null;
      } else {
         DataLayer var6 = new DataLayer();

         for (int var7 = 0; var7 < 4096; var7++) {
            if (var0[var7] != 0) {
               var6.set(var7 & 15, var7 >> 8, var7 >> 4 & 15, var0[var7]);
            }
         }

         return var6;
      }
   }
}
