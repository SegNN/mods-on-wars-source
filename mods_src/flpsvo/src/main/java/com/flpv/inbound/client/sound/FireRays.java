package com.flpv.inbound.client.sound;

import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.world.phys.Vec3;

final class FireRays {
   static final int PER_TICK = 16;
   static final int SECTORS = 16;
   private static final Comparator<CraterFire> LATEST_FIRST = Comparator.<CraterFire>comparingLong(var0 -> var0.rayAt)
      .thenComparingInt(var0 -> var0.turn)
      .reversed();
   private long tick;

   int tick(List<CraterFire> var1, Vec3 var2, SoundFilters.Path var3, Quarters var4) {
      int var5 = this.cast(var1, var2, var3);
      float[] var6 = known(var1);

      for (CraterFire var8 : var1) {
         var8.mix(var4, var3, var8.rayed() ? var8.open : var6[sector(var8.azimuth)]);
      }

      return var5;
   }

   int cast(List<CraterFire> var1, Vec3 var2, SoundFilters.Path var3) {
      this.tick++;
      int[] var4 = new int[16];
      PriorityQueue<CraterFire> var5 = new PriorityQueue<>(17, LATEST_FIRST);

      for (CraterFire var7 : var1) {
         if (var7.heard) {
            int var8;
            if (var7.rayed()) {
               var8 = 0;
            } else {
               int var9 = sector(var7.azimuth);
               int var10 = var4[var9];
               var8 = var4[var9];
               var4[var9] = var10 + 1;
            }

            var7.turn = var8;
            var5.add(var7);
            if (var5.size() > 16) {
               var5.poll();
            }
         }
      }

      for (CraterFire var12 : var5) {
         var12.ray(var2, var3, this.tick);
      }

      return var5.size();
   }

   static float[] known(List<CraterFire> var0) {
      float[] var1 = new float[16];
      float[] var2 = new float[16];
      int[] var3 = new int[16];

      for (CraterFire var5 : var0) {
         if (var5.heard && var5.rayed()) {
            int var6 = sector(var5.azimuth);
            var1[var6] += var5.open;
            var3[var6]++;
         }
      }

      for (int var8 = 0; var8 < 16; var8++) {
         var2[var8] = Float.NaN;

         for (int var9 = 0; var9 <= 8 && Float.isNaN(var2[var8]); var9++) {
            int var10 = Math.floorMod(var8 - var9, 16);
            int var7 = Math.floorMod(var8 + var9, 16);
            if (var3[var10] + var3[var7] > 0) {
               var2[var8] = (var1[var10] + (var10 != var7 ? var1[var7] : 0.0F)) / (var3[var10] + (var10 != var7 ? var3[var7] : 0));
            }
         }
      }

      return var2;
   }

   static int sector(double var0) {
      return Math.floorMod((int)Math.floor(var0 / (Math.PI * 2) * 16.0), 16);
   }

   static int lag(int var0) {
      return Math.max(1, (var0 + 16 - 1) / 16);
   }
}
