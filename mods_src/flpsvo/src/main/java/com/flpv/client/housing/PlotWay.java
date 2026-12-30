package com.flpv.client.housing;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.world.level.ChunkPos;

final class PlotWay {
   private static final float ROAD = 0.72F;
   private static final float SNOW = 1.15F;
   private static final float YARD = 3.5F;
   private static final int CLIMB = 19;
   private static final int DROP = 52;

   private PlotWay() {
   }

   static float[] find(Map<Long, PlotGround.Top> var0, Set<Long> var1, int var2, int var3, int var4, int var5) {
      int var6 = Integer.MAX_VALUE;
      int var7 = Integer.MAX_VALUE;
      int var8 = Integer.MIN_VALUE;
      int var9 = Integer.MIN_VALUE;

      for (long var11 : var0.keySet()) {
         var6 = Math.min(var6, ChunkPos.getX(var11));
         var8 = Math.max(var8, ChunkPos.getX(var11));
         var7 = Math.min(var7, ChunkPos.getZ(var11));
         var9 = Math.max(var9, ChunkPos.getZ(var11));
      }

      if (!var0.isEmpty()
         && var0.containsKey(ChunkPos.asLong(var2 >> 4, var3 >> 4))
         && var0.containsKey(ChunkPos.asLong(var4, var5))
         && var8 - var6 <= 63
         && var9 - var7 <= 63) {
         int var38 = (var8 - var6 + 1) * 16;
         int var39 = (var9 - var7 + 1) * 16;
         int var12 = var6 * 16;
         int var13 = var7 * 16;
         short[] var14 = new short[var38 * var39];
         float[] var15 = new float[var38 * var39];
         Arrays.fill(var14, (short)-32768);

         for (Entry var17 : var0.entrySet()) {
            int var18 = ChunkPos.getX((Long)var17.getKey()) * 16 - var12;
            int var19 = ChunkPos.getZ((Long)var17.getKey()) * 16 - var13;
            boolean var20 = var1.contains(var17.getKey());

            for (int var21 = 0; var21 < 256; var21++) {
               int var22 = (var19 + var21 / 16) * var38 + var18 + var21 % 16;
               var14[var22] = ((PlotGround.Top)var17.getValue()).walk[var21];
               var15[var22] = var20 ? 3.5F : (((PlotGround.Top)var17.getValue()).road[var21] ? 0.72F : 1.15F);
            }
         }

         int var40 = var4 * 16 - var12;
         int var41 = var5 * 16 - var13;
         int var42 = var40 + 15;
         int var43 = var41 + 15;
         int var44 = (var3 - var13) * var38 + var2 - var12;
         float[] var45 = new float[var38 * var39];
         Arrays.fill(var45, Float.MAX_VALUE);
         int[] var46 = new int[var38 * var39];
         boolean[] var23 = new boolean[var38 * var39];
         PlotWay.Heap var24 = new PlotWay.Heap();
         var45[var44] = 0.0F;
         var46[var44] = -1;
         var24.add(var44, 0.0F);
         int var25 = -1;

         while (var24.size > 0) {
            int var26 = var24.take();
            if (!var23[var26]) {
               var23[var26] = true;
               int var27 = var26 % var38;
               int var28 = var26 / var38;
               if (var27 >= var40 - 1 && var27 <= var42 + 1 && var28 >= var41 - 1 && var28 <= var43 + 1) {
                  var25 = var26;
                  break;
               }

               for (int var29 = -1; var29 <= 1; var29++) {
                  for (int var30 = -1; var30 <= 1; var30++) {
                     int var31 = var27 + var30;
                     int var32 = var28 + var29;
                     int var33 = var32 * var38 + var31;
                     if ((var30 != 0 || var29 != 0) && var31 >= 0 && var32 >= 0 && var31 < var38 && var32 < var39 && !var23[var33] && var14[var33] != -32768) {
                        int var34 = var14[var33] - var14[var26];
                        if (var34 <= 19
                           && (
                              var30 == 0
                                 || var29 == 0
                                 || var14[var28 * var38 + var31] - var14[var26] <= 19 && var14[var32 * var38 + var27] - var14[var26] <= 19
                           )) {
                           float var35 = var45[var26]
                              + (var30 != 0 && var29 != 0 ? 1.414F : 1.0F) * var15[var33]
                              + (var34 < -52 ? 6.0F : 0.0F)
                              + Math.abs(var34) * 0.02F;
                           if (!(var35 >= var45[var33])) {
                              var45[var33] = var35;
                              var46[var33] = var26;
                              float var36 = Math.max(0, Math.max(var40 - var31, var31 - var42));
                              float var37 = Math.max(0, Math.max(var41 - var32, var32 - var43));
                              var24.add(var33, var35 + 0.72F * (Math.max(var36, var37) + 0.414F * Math.min(var36, var37)));
                           }
                        }
                     }
                  }
               }
            }
         }

         if (var25 < 0) {
            return null;
         } else {
            int var47 = 0;

            for (int var48 = var25; var48 >= 0; var48 = var46[var48]) {
               var47++;
            }

            float[] var49 = new float[var47 * 2];
            int var50 = var25;

            for (int var52 = var47 - 1; var50 >= 0; var52--) {
               var49[var52 * 2] = var12 + var50 % var38 + 0.5F;
               var49[var52 * 2 + 1] = var13 + var50 / var38 + 0.5F;
               var50 = var46[var50];
            }

            for (int var51 = 0; var51 < 6; var51++) {
               float[] var53 = (float[])var49.clone();

               for (int var54 = 1; var54 < var47 - 1; var54++) {
                  for (int var55 = 0; var55 < 2; var55++) {
                     var53[var54 * 2 + var55] = (var49[var54 * 2 - 2 + var55] + 2.0F * var49[var54 * 2 + var55] + var49[var54 * 2 + 2 + var55]) / 4.0F;
                  }
               }

               var49 = var53;
            }

            return var49;
         }
      } else {
         return null;
      }
   }

   private static final class Heap {
      int[] cell = new int[1024];
      float[] key = new float[1024];
      int size;

      void add(int var1, float var2) {
         if (this.size == this.cell.length) {
            this.cell = Arrays.copyOf(this.cell, this.size * 2);
            this.key = Arrays.copyOf(this.key, this.size * 2);
         }

         int var3;
         for (var3 = this.size++; var3 > 0 && this.key[var3 - 1 >> 1] > var2; var3 = var3 - 1 >> 1) {
            this.cell[var3] = this.cell[var3 - 1 >> 1];
            this.key[var3] = this.key[var3 - 1 >> 1];
         }

         this.cell[var3] = var1;
         this.key[var3] = var2;
      }

      int take() {
         int var1 = this.cell[0];
         int var2 = this.cell[--this.size];
         float var3 = this.key[this.size];
         int var4 = 0;

         while (true) {
            int var5 = var4 * 2 + 1;
            if (var5 >= this.size) {
               break;
            }

            if (var5 + 1 < this.size && this.key[var5 + 1] < this.key[var5]) {
               var5++;
            }

            if (this.key[var5] >= var3) {
               break;
            }

            this.cell[var4] = this.cell[var5];
            this.key[var4] = this.key[var5];
            var4 = var5;
         }

         this.cell[var4] = var2;
         this.key[var4] = var3;
         return var1;
      }
   }
}
