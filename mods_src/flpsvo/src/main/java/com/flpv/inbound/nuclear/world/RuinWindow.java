package com.flpv.inbound.nuclear.world;

import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class RuinWindow {
   static final int SIDE = 48;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   static final BlockState MASS = Blocks.BEDROCK.defaultBlockState();
   final ChunkPos centre;
   final int minY;
   final int maxY;
   final int x0;
   final int z0;
   final Blast.PropsView view;
   private final Blast.Props airProps;
   private final Blast.Props massProps;
   private final ChunkShot[] shots;
   private final ChunkShot.Sec[] props;
   private final int sections;
   private final int[] top = new int[2304];
   private final int[] solid = new int[2304];

   RuinWindow(ChunkPos var1, int var2, int var3, ChunkShot[] var4, Blast.PropsView var5) {
      this.centre = var1;
      this.x0 = var1.getMinBlockX() - 16;
      this.z0 = var1.getMinBlockZ() - 16;
      this.minY = var2;
      this.maxY = var3;
      this.shots = var4;
      this.view = var5;
      this.airProps = var5.get(AIR);
      this.massProps = var5.get(MASS);
      this.sections = var3 - var2 >> 4;
      this.props = new ChunkShot.Sec[9 * this.sections];

      for (int var6 = 0; var6 < 9; var6++) {
         ChunkShot var7 = var4[var6];
         int var8 = var6 % 3 << 4;
         int var9 = var6 / 3 << 4;

         for (int var10 = 0; var10 < 16; var10++) {
            for (int var11 = 0; var11 < 16; var11++) {
               int var12 = (var9 + var10) * 48 + var8 + var11;
               if (var7 == null) {
                  this.top[var12] = this.solid[var12] = var3 - 1;
               } else {
                  int var13 = var7.surface[var10 << 4 | var11];
                  int var14 = var7.solid[var10 << 4 | var11];
                  if (var7.ruined) {
                     if (var7.oldTops != null) {
                        var13 = Math.max(var13, var7.oldTops[var10 << 4 | var11]);
                        var14 = Math.max(var14, var7.oldTops[256 + (var10 << 4 | var11)]);
                     }

                     int var15 = var8 + var11;
                     int var16 = var9 + var10;

                     while (var13 >= var2 && this.get(var15, var13, var16).isAir()) {
                        var13--;
                     }

                     while (var14 >= var2 && !Types.MOTION_BLOCKING_NO_LEAVES.isOpaque().test(this.get(var15, var14, var16))) {
                        var14--;
                     }
                  }

                  this.top[var12] = var13 < var2 ? Integer.MIN_VALUE : var13;
                  this.solid[var12] = var14 < var2 ? Integer.MIN_VALUE : var14;
               }
            }
         }
      }
   }

   BlockState get(int var1, int var2, int var3) {
      if (var2 < this.minY || var2 >= this.maxY) {
         return AIR;
      } else if (var1 >= 0 && var1 < 48 && var3 >= 0 && var3 < 48) {
         ChunkShot var4 = this.shots[(var3 >> 4) * 3 + (var1 >> 4)];
         return var4 == null ? MASS : var4.get(var1 & 15, var2, var3 & 15);
      } else {
         return MASS;
      }
   }

   Blast.Props props(int var1, int var2, int var3) {
      if (var2 < this.minY || var2 >= this.maxY) {
         return this.airProps;
      } else if (var1 >= 0 && var1 < 48 && var3 >= 0 && var3 < 48) {
         int var4 = (var3 >> 4) * 3 + (var1 >> 4);
         ChunkShot var5 = this.shots[var4];
         if (var5 == null) {
            return this.massProps;
         } else {
            int var6 = var2 - this.minY >> 4;
            int var7 = var4 * this.sections + var6;
            ChunkShot.Sec var8 = this.props[var7];
            if (var8 == null) {
               var8 = this.props[var7] = var5.props(var6, this.view);
            }

            return var8.get((var2 & 15) << 8 | (var3 & 15) << 4 | var1 & 15);
         }
      } else {
         return this.massProps;
      }
   }

   boolean air(int var1, int var2, int var3) {
      return this.props(var1, var2, var3).air();
   }

   boolean mayHave(int var1, int var2, Predicate<BlockState> var3) {
      ChunkShot var4 = this.shots[var1];
      return var4 != null && var4.mayHave(var2, var3);
   }

   boolean has(int var1, int var2) {
      return var1 >= 0 && var1 < 48 && var2 >= 0 && var2 < 48 && this.shots[(var2 >> 4) * 3 + (var1 >> 4)] != null;
   }

   int top(int var1, int var2) {
      return var1 >= 0 && var1 < 48 && var2 >= 0 && var2 < 48 ? this.top[var2 * 48 + var1] : this.maxY - 1;
   }

   int solid(int var1, int var2) {
      return this.solid[var2 * 48 + var1];
   }

   boolean present(int var1) {
      return this.shots[var1] != null;
   }

   RuinWindow.Stamp stamp() {
      return RuinWindow.Stamp.of(this.shots);
   }

   record Stamp(long[] serials) {
      static RuinWindow.Stamp of(ChunkShot[] var0) {
         long[] var1 = new long[9];

         for (int var2 = 0; var2 < 9; var2++) {
            if (var0[var2] != null) {
               var1[var2] = var0[var2].serial;
            }
         }

         return new RuinWindow.Stamp(var1);
      }

      boolean same(RuinWindow.Stamp var1) {
         return Arrays.equals(this.serials, var1.serials);
      }
   }
}
