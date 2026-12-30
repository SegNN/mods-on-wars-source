package com.flpv.inbound.util;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import java.util.function.IntBinaryOperator;

@FunctionalInterface
public interface Relief {
   double at(int var1, int var2);

   @FunctionalInterface
   public interface Chunks {
      IntBinaryOperator at(int var1, int var2);
   }

   public static final class Survey implements Relief {
      private static final int UNREAD = Integer.MIN_VALUE;
      private final Relief.Chunks source;
      private final Long2ObjectOpenHashMap<Relief.Survey.Columns> chunks = new Long2ObjectOpenHashMap();

      public Survey(Relief.Chunks var1) {
         this.source = var1;
      }

      @Override
      public double at(int var1, int var2) {
         int var3 = var1 >> 4;
         int var4 = var2 >> 4;
         long var5 = var3 & 4294967295L | (long)var4 << 32;
         Relief.Survey.Columns var7 = (Relief.Survey.Columns)this.chunks.get(var5);
         if (var7 == null) {
            var7 = new Relief.Survey.Columns(this.source.at(var3, var4));
            this.chunks.put(var5, var7);
         }

         int var8 = (var1 & 15) + (var2 & 15) * 16;
         if (var7.y[var8] == Integer.MIN_VALUE) {
            var7.y[var8] = var7.source.applyAsInt(var1, var2);
         }

         return var7.y[var8];
      }

      private static final class Columns {
         final IntBinaryOperator source;
         final int[] y = new int[256];

         Columns(IntBinaryOperator var1) {
            this.source = var1;
            Arrays.fill(this.y, Integer.MIN_VALUE);
         }
      }
   }
}
