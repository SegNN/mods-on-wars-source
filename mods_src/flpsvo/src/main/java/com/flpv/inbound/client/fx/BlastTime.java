package com.flpv.inbound.client.fx;

public final class BlastTime {
   private static long ticks;

   private BlastTime() {
   }

   public static void advance() {
      ticks++;
   }

   public static long ticks() {
      return ticks;
   }

   public static void reset() {
      ticks = 0L;
   }

   public static double seconds(long var0, long var2, double var4) {
      return Math.max(0.0, var0 - var2 + var4) / 20.0;
   }
}
