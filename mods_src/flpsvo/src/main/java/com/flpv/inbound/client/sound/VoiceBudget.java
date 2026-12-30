package com.flpv.inbound.client.sound;

import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.IntStream;

final class VoiceBudget {
   static final float AUDIBLE = 0.005F;
   static final int HOLD = 20;
   static final int CAP = 48;
   static final float KEEP = 2.0F;

   private VoiceBudget() {
   }

   static boolean[] select(float[] var0, boolean[] var1, int[] var2, int var3) {
      int var4 = var0.length;
      boolean[] var5 = new boolean[var4];
      int[] var6 = IntStream.range(0, var4).filter(var3x -> var0[var3x] >= 0.005F || var1[var3x] && var2[var3x] < 20).toArray();
      if (var6.length > var3) {
         Integer[] var7 = Arrays.stream(var6).boxed().toArray(Integer[]::new);
         Arrays.sort(var7, Comparator.<Integer>comparingDouble(var2x -> var0[var2x] * (var1[var2x] ? 2.0F : 1.0F)).reversed());
         var6 = Arrays.stream(var7, 0, var3).mapToInt(Integer::intValue).toArray();
      }

      for (int var10 : var6) {
         var5[var10] = true;
      }

      return var5;
   }
}
