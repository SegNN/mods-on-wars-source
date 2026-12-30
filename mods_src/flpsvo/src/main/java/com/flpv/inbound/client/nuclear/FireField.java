package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.nuclear.Detonation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class FireField {
   static final double RING = 32.0;
   static final double SHARE = 0.6;
   static final int MAX_FIRES = 20000;
   static final double RISE = 400.0;
   static final double TAU = 6000.0;
   private static final double FULL_Q = 20.0;
   private static final double EDGE_FADE = 0.2;
   final Detonation d;
   final double[] lit;
   final double[] keep;
   final double[] fires;
   final double[] ignite;
   final double[] arrival;
   final double total;
   static final double BLOWN_KEEP = 0.5;
   static final double SECONDARY_AFTER = 600.0;
   static final double SECONDARY_TAU = 3600.0;
   static final double SECONDARY_END = 12000.0;

   FireField(Detonation var1) {
      this.d = var1;
      int var2 = (int)Math.ceil(var1.ruinRadius() / 32.0);
      double[] var3 = new double[var2];
      double[] var4 = new double[var2];
      double[] var5 = new double[var2];
      double[] var6 = new double[var2];
      double[] var7 = new double[var2];
      double var8 = 0.0;

      for (int var10 = 0; var10 < var2; var10++) {
         double var11 = radius(var10);
         var7[var10] = var1.arrivalTicks(Math.hypot(var11, var1.burst().y - var1.groundY()));
         var4[var10] = 1.0;
         double var13 = var8 < 20000.0 ? candidates(var1, var10) : 0.0;
         if (!(var13 <= 0.0)) {
            var4[var10] = keepAt(var1, var10);
            var5[var10] = Math.min(20000.0 - var8, var13 * var4[var10]);
            var3[var10] = var5[var10] / var4[var10];
            var6[var10] = var1.flashTicks(var1.fluence(new Vec3(var1.burst().x + var11, var1.groundY() + 1.0, var1.burst().z)), 5.0);
            var8 += var5[var10];
         }
      }

      this.lit = var3;
      this.keep = var4;
      this.fires = var5;
      this.ignite = var6;
      this.arrival = var7;
      this.total = var8;
   }

   static double candidates(Detonation var0, int var1) {
      double var2 = radius(var1);
      double var4 = var0.ruinRadius();
      if (var0.surface() && var2 < var0.fireballRadius() * 0.8) {
         return 0.0;
      } else {
         double var6 = var0.fluence(new Vec3(var0.burst().x + var2, var0.groundY() + 1.0, var0.burst().z)) * edge(var2, var4);
         if (var6 < 5.0) {
            return 0.0;
         } else {
            double var8 = Math.PI * (Math.pow((var1 + 1) * 32.0, 2.0) - Math.pow(var1 * 32.0, 2.0));
            return 0.6 * Math.min(1.0, var6 / 20.0) * var8;
         }
      }
   }

   static double keepAt(Detonation var0, int var1) {
      return var0.psi(new Vec3(var0.burst().x + radius(var1), var0.groundY() + 1.0, var0.burst().z)) >= 2.0 ? 0.5 : 1.0;
   }

   private static double edge(double var0, double var2) {
      double var4 = Math.max(0.0, Math.min(1.0, (1.0 - var0 / var2) / 0.2));
      return var4 * var4 * (3.0 - 2.0 * var4);
   }

   static double radius(int var0) {
      return (var0 + 0.5) * 32.0;
   }

   static double envelope(double var0) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         return var0 < 400.0 ? var0 / 400.0 : Math.exp(-(var0 - 400.0) / 6000.0);
      }
   }

   double burning(int var1, double var2) {
      return this.lit[var1] * envelope(var2 - this.ignite[var1]) * (var2 < this.arrival[var1] ? 1.0 : this.keep[var1]);
   }

   double burning(double var1) {
      double var3 = 0.0;

      for (int var5 = 0; var5 < this.fires.length; var5++) {
         var3 += this.burning(var5, var1);
      }

      return var3;
   }

   double endTicks() {
      return this.lastIgnition() + 400.0 + 6000.0 * Math.log(50.0);
   }

   double lastIgnition() {
      double var1 = 0.0;

      for (int var3 = 0; var3 < this.lit.length; var3++) {
         if (this.lit[var3] > 0.0) {
            var1 = Math.max(var1, this.ignite[var3]);
         }
      }

      return var1;
   }

   List<FireField.Secondary> secondaries() {
      ArrayList<FireField.Secondary> var1 = new ArrayList<>();
      if (this.total < 1.0) {
         return var1;
      } else {
         RandomSource var2 = RandomSource.create(this.d.seed() ^ 99356066L);
         int var3 = (int)Math.round(Math.max(4.0, Math.min(24.0, this.total / 800.0)));

         for (int var4 = 0; var4 < var3; var4++) {
            double var5 = var2.nextDouble() * this.total;
            int var7 = 0;

            while (var7 < this.fires.length - 1 && var5 > this.fires[var7]) {
               var5 -= this.fires[var7++];
            }

            double var8 = (var7 + var2.nextDouble()) * 32.0;
            double var10 = var2.nextDouble() * 2.0 * Math.PI;
            double var12 = this.arrival[var7] + 600.0 - 3600.0 * Math.log(1.0 - var2.nextDouble() * (1.0 - Math.exp(-3.3333333333333335)));
            var1.add(
               new FireField.Secondary(
                  var12,
                  this.d.burst().x + Math.cos(var10) * var8,
                  this.d.burst().z + Math.sin(var10) * var8,
                  var2.nextFloat() < 0.2F,
                  var2.nextLong()
               )
            );
         }

         var1.sort((var0, var1x) -> Double.compare(var0.ticks, var1x.ticks));
         return var1;
      }
   }

   record Secondary(double ticks, double x, double z, boolean big, long seed) {
   }
}
