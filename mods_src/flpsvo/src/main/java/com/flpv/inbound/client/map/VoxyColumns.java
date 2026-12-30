package com.flpv.inbound.client.map;

import java.util.function.IntUnaryOperator;
import java.util.function.LongToIntFunction;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

final class VoxyColumns {
   static final int SIDE = 32;
   static final int AREA = 1024;
   static final int VOLUME = 32768;
   static final int KNOWN = 256;
   static final int MOTION = 512;
   static final int WATER = 1024;
   private static final Predicate<BlockState> MOTION_BLOCKING = Types.MOTION_BLOCKING.isOpaque();
   private static final byte TOP = 0;
   private static final byte COLOR = 1;
   private static final byte DEPTH = 2;
   private static final byte DONE = 3;

   private VoxyColumns() {
   }

   static int info(BlockState var0) {
      MapColor var1 = var0.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      FluidState var2 = var0.getFluidState();
      boolean var3 = var2.is(FluidTags.WATER) || var2.getType().isSame(Fluids.WATER);
      return 256 | var1.id & 63 | (MOTION_BLOCKING.test(var0) ? 512 : 0) | (var3 ? 1024 : 0);
   }

   static int height(int var0, int var1) {
      return var1 + ((1 << var0) + 1) / 2;
   }

   static final class Summary {
      final int level;
      private final int scale;
      private final int colorless;
      private final int[] out = new int[1024];
      private final byte[] state = new byte[1024];
      private final int[] budget = new int[1024];
      private final int[] depth = new int[1024];
      private final int[] color = new int[1024];
      private final int[] top = new int[1024];
      private int open = 1024;
      private int lastY = Integer.MAX_VALUE;

      Summary(int var1) {
         this.level = var1;
         this.scale = 1 << var1;
         this.colorless = Math.max(1, 8 >> var1);
      }

      boolean done() {
         return this.open == 0;
      }

      void section(int var1, @Nullable long[] var2, LongToIntFunction var3, IntUnaryOperator var4) {
         if (var1 >= this.lastY) {
            throw new IllegalArgumentException("sections go top down: " + var1 + " after " + this.lastY);
         } else {
            this.lastY = var1;

            for (int var5 = 0; var5 < 1024 && this.open > 0; var5++) {
               if (this.state[var5] != 3) {
                  for (int var6 = 31; var6 >= 0 && this.state[var5] != 3; var6--) {
                     int var7 = (var1 << 5) + var6 << this.level;
                     int var8 = var2 == null ? 0 : var3.applyAsInt(var2[var6 << 10 | var5]);
                     int var9 = var8 == 0 ? 0 : var4.applyAsInt(var8);
                     this.step(var5, var9, var7);
                  }
               }
            }
         }
      }

      private void step(int var1, int var2, int var3) {
         switch (this.state[var1]) {
            case 0:
               if ((var2 & 512) == 0) {
                  return;
               }

               this.state[var1] = 1;
               this.budget[var1] = this.colorless;
               this.colour(var1, var2, var3);
               break;
            case 1:
               this.colour(var1, var2, var3);
               break;
            case 2:
               if ((var2 & 1024) == 0) {
                  this.close(var1);
                  return;
               }

               if (++this.depth[var1] * this.scale >= 16) {
                  this.close(var1);
               }
         }
      }

      private void colour(int var1, int var2, int var3) {
         int var4 = var2 & 63;
         if ((var2 & 256) != 0 && var4 != MapColor.NONE.id) {
            this.color[var1] = var4;
            this.top[var1] = VoxyColumns.height(this.level, var3);
            if ((var2 & 1024) != 0) {
               this.depth[var1] = 1;
               this.state[var1] = 2;
               if (this.scale >= 16) {
                  this.close(var1);
               }
            } else {
               this.close(var1);
            }
         } else if (--this.budget[var1] <= 0) {
            this.state[var1] = 3;
            this.open--;
         }
      }

      private void close(int var1) {
         this.out[var1] = LssColumns.pack(this.top[var1], this.color[var1], this.depth[var1] * this.scale);
         this.state[var1] = 3;
         this.open--;
      }

      int[] finish() {
         for (int var1 = 0; var1 < 1024; var1++) {
            if (this.state[var1] == 2) {
               this.close(var1);
            }
         }

         return this.out;
      }
   }
}
