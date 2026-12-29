package me.cortex.voxy.client.core.util;

public class ExpansionUgly {
   private static int parallelSuffix(int maskCount) {
      int maskPrefix = maskCount ^ maskCount << 1;
      maskPrefix ^= maskPrefix << 2;
      maskPrefix ^= maskPrefix << 4;
      maskPrefix ^= maskPrefix << 8;
      return maskPrefix ^ maskPrefix << 16;
   }

   public static int expand(int i, int mask) {
      int maskCount = ~mask << 1;
      int maskPrefix = parallelSuffix(maskCount);
      int maskMove1 = maskPrefix & mask;
      int var16 = mask ^ maskMove1 | maskMove1 >>> 1;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove2 = maskPrefix & var16;
      int var17 = var16 ^ maskMove2 | maskMove2 >>> 2;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove3 = maskPrefix & var17;
      int var18 = var17 ^ maskMove3 | maskMove3 >>> 4;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove4 = maskPrefix & var18;
      int var19 = var18 ^ maskMove4 | maskMove4 >>> 8;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove5 = maskPrefix & var19;
      int t = i << 16;
      i = i & ~maskMove5 | t & maskMove5;
      t = i << 8;
      i = i & ~maskMove4 | t & maskMove4;
      t = i << 4;
      i = i & ~maskMove3 | t & maskMove3;
      t = i << 2;
      i = i & ~maskMove2 | t & maskMove2;
      t = i << 1;
      i = i & ~maskMove1 | t & maskMove1;
      return i & mask;
   }

   public static int compress(int i, int mask) {
      i &= mask;
      int maskCount = ~mask << 1;

      for (int j = 0; j < 5; j++) {
         int maskPrefix = parallelSuffix(maskCount);
         int maskMove = maskPrefix & mask;
         mask = mask ^ maskMove | maskMove >>> (1 << j);
         int t = i & maskMove;
         i = i ^ t | t >>> (1 << j);
         maskCount &= ~maskPrefix;
      }

      return i;
   }

   private static long parallelSuffix(long maskCount) {
      long maskPrefix = maskCount ^ maskCount << 1;
      maskPrefix ^= maskPrefix << 2;
      maskPrefix ^= maskPrefix << 4;
      maskPrefix ^= maskPrefix << 8;
      maskPrefix ^= maskPrefix << 16;
      return maskPrefix ^ maskPrefix << 32;
   }

   public static long expand(long i, long mask) {
      long maskCount = ~mask << 1;
      long maskPrefix = parallelSuffix(maskCount);
      long maskMove1 = maskPrefix & mask;
      long var30 = mask ^ maskMove1 | maskMove1 >>> 1;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove2 = maskPrefix & var30;
      long var31 = var30 ^ maskMove2 | maskMove2 >>> 2;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove3 = maskPrefix & var31;
      long var32 = var31 ^ maskMove3 | maskMove3 >>> 4;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove4 = maskPrefix & var32;
      long var33 = var32 ^ maskMove4 | maskMove4 >>> 8;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove5 = maskPrefix & var33;
      long var34 = var33 ^ maskMove5 | maskMove5 >>> 16;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove6 = maskPrefix & var34;
      long t = i << 32;
      i = i & ~maskMove6 | t & maskMove6;
      t = i << 16;
      i = i & ~maskMove5 | t & maskMove5;
      t = i << 8;
      i = i & ~maskMove4 | t & maskMove4;
      t = i << 4;
      i = i & ~maskMove3 | t & maskMove3;
      t = i << 2;
      i = i & ~maskMove2 | t & maskMove2;
      t = i << 1;
      i = i & ~maskMove1 | t & maskMove1;
      return i & mask;
   }

   public static long compress(long i, long mask) {
      i &= mask;
      long maskCount = ~mask << 1;

      for (int j = 0; j < 6; j++) {
         long maskPrefix = parallelSuffix(maskCount);
         long maskMove = maskPrefix & mask;
         mask = mask ^ maskMove | maskMove >>> (1 << j);
         long t = i & maskMove;
         i = i ^ t | t >>> (1 << j);
         maskCount &= ~maskPrefix;
      }

      return i;
   }
}
