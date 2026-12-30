package com.flpv.inbound.client.far;

import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;

final class DustHeightCache {
   private static final Map<Object, DustHeightCache> WORLDS = new WeakHashMap<>();
   private static final int SIZE = 4096;
   private final long[] keys = new long[4096];
   private final long[] until = new long[4096];
   private final double[] heights = new double[4096];
   private final boolean[] occupied = new boolean[4096];
   private final int[] lifetimes = new int[4096];
   private long lastTick = Long.MIN_VALUE;

   static DustHeightCache forWorld(Object var0) {
      return WORLDS.computeIfAbsent(var0, var0x -> new DustHeightCache());
   }

   double at(int var1, int var2, long var3, int var5, Sightline.Heights var6) {
      if (var3 < this.lastTick) {
         Arrays.fill(this.occupied, false);
      }

      this.lastTick = var3;
      long var7 = (long)var1 << 32 ^ var2 & 4294967295L;
      long var9 = (var7 ^ var7 >>> 33) * -49064778989728563L;
      var9 = (var9 ^ var9 >>> 33) * -4265267296055464877L;
      int var11 = (int)(var9 ^ var9 >>> 33) & 4095;
      if (!this.occupied[var11] || this.keys[var11] != var7 || var3 >= this.until[var11] || this.lifetimes[var11] != var5) {
         this.heights[var11] = var6.at(var1, var2);
         this.keys[var11] = var7;
         this.until[var11] = var3 + var5;
         this.lifetimes[var11] = var5;
         this.occupied[var11] = true;
      }

      return this.heights[var11];
   }
}
