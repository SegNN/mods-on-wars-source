package me.cortex.voxy.client.core.util;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public class ExpansionUtil {
   private static final MethodHandle INT_COMPRESS = getMethodHandle(Integer.class, "compress", MethodType.methodType(int.class, int.class, int.class));
   private static final MethodHandle INT_EXPAND = getMethodHandle(Integer.class, "expand", MethodType.methodType(int.class, int.class, int.class));
   private static final MethodHandle LONG_COMPRESS = getMethodHandle(Long.class, "compress", MethodType.methodType(long.class, long.class, long.class));
   private static final MethodHandle LONG_EXPAND = getMethodHandle(Long.class, "expand", MethodType.methodType(long.class, long.class, long.class));

   private static MethodHandle getMethodHandle(Class<?> clazz, String name, MethodType methodType) {
      try {
         return MethodHandles.lookup().findStatic(clazz, name, methodType);
      } catch (Throwable var4) {
         return null;
      }
   }

   private static int parallelSuffix(int maskCount) {
      int maskPrefix = maskCount ^ maskCount << 1;
      maskPrefix ^= maskPrefix << 2;
      maskPrefix ^= maskPrefix << 4;
      maskPrefix ^= maskPrefix << 8;
      return maskPrefix ^ maskPrefix << 16;
   }

   public static int expand(int i, int mask) {
      if (INT_EXPAND != null) {
         try {
            return (int)INT_EXPAND.invokeExact((int)i, (int)mask);
         } catch (Throwable var11) {
         }
      }

      int maskCount = ~mask << 1;
      int maskPrefix = parallelSuffix(maskCount);
      int maskMove1 = maskPrefix & mask;
      int var17 = mask ^ maskMove1 | maskMove1 >>> 1;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove2 = maskPrefix & var17;
      int var18 = var17 ^ maskMove2 | maskMove2 >>> 2;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove3 = maskPrefix & var18;
      int var19 = var18 ^ maskMove3 | maskMove3 >>> 4;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove4 = maskPrefix & var19;
      int var20 = var19 ^ maskMove4 | maskMove4 >>> 8;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      int maskMove5 = maskPrefix & var20;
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
      if (INT_COMPRESS != null) {
         try {
            return (int)INT_COMPRESS.invokeExact((int)i, (int)mask);
         } catch (Throwable var7) {
         }
      }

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
      if (LONG_EXPAND != null) {
         try {
            return (long)LONG_EXPAND.invokeExact((long)i, (long)mask);
         } catch (Throwable var24) {
         }
      }

      long maskCount = ~mask << 1;
      long maskPrefix = parallelSuffix(maskCount);
      long maskMove1 = maskPrefix & mask;
      long var31 = mask ^ maskMove1 | maskMove1 >>> 1;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove2 = maskPrefix & var31;
      long var32 = var31 ^ maskMove2 | maskMove2 >>> 2;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove3 = maskPrefix & var32;
      long var33 = var32 ^ maskMove3 | maskMove3 >>> 4;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove4 = maskPrefix & var33;
      long var34 = var33 ^ maskMove4 | maskMove4 >>> 8;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove5 = maskPrefix & var34;
      long var35 = var34 ^ maskMove5 | maskMove5 >>> 16;
      maskCount &= ~maskPrefix;
      maskPrefix = parallelSuffix(maskCount);
      long maskMove6 = maskPrefix & var35;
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
      if (LONG_COMPRESS != null) {
         try {
            return (long)LONG_COMPRESS.invokeExact((long)i, (long)mask);
         } catch (Throwable var13) {
         }
      }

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

   public static boolean isJava21() {
      return INT_COMPRESS != null;
   }
}
