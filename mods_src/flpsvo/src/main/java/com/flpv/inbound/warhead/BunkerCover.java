package com.flpv.inbound.warhead;

import java.util.Arrays;

public final class BunkerCover {
   static final int[][] RING = new int[][]{{-2, -2}, {-2, 0}, {-2, 2}, {0, -2}, {0, 2}, {2, -2}, {2, 0}, {2, 2}};

   private BunkerCover() {
   }

   public static int surface(int[] var0) {
      int[] var1 = (int[])var0.clone();
      Arrays.sort(var1);
      return var1[(var1.length - 1) / 2];
   }

   public static int depth(int var0, double var1) {
      return (int)Math.floor(var0 - var1);
   }
}
