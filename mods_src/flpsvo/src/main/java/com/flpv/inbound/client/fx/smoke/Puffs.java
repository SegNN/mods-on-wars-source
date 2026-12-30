package com.flpv.inbound.client.fx.smoke;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class Puffs implements SmokeGrid.Source {
   static final double BIN = Math.sqrt(2.0);
   static final int CACHED = 64;
   private static final Map<String, Thermal> CACHE = new LinkedHashMap<String, Thermal>(16, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<String, Thermal> var1) {
         return this.size() > 64;
      }
   };
   private final CloudModel.Air air;
   private final float dustR;
   private final float dustG;
   private final float dustB;
   private final long seed;
   private final List<Puffs.Puff> puffs = new ArrayList<>();
   private boolean closed;
   private double lastFed = Double.NaN;
   static final double QUIET = 1.0;
   private boolean gone;

   @Override
   public boolean volume() {
      return true;
   }

   public Puffs(CloudModel.Air var1, float var2, float var3, float var4, long var5) {
      this.air = var1;
      this.dustR = SmokeGrid.dustAlbedo(var2);
      this.dustG = SmokeGrid.dustAlbedo(var3);
      this.dustB = SmokeGrid.dustAlbedo(var4);
      this.seed = var5;
   }

   static Thermal thermal(CloudModel.Air var0, double var1, double var3, double var5) {
      long var7 = Math.round(Math.log(Math.max(var1, 1.0)) / Math.log(BIN));
      long var9 = Math.round(Math.log(Math.max(var5, 0.05)) / Math.log(BIN));
      long var11 = Math.round(var3 / 50.0);
      String var13 = var7
         + "/"
         + var9
         + "/"
         + var11
         + "/"
         + Math.round(var0.n() * 1000.0)
         + "/"
         + Math.round(var0.windX() * 2.0)
         + "/"
         + Math.round(var0.windZ() * 2.0)
         + "/"
         + Math.round(var0.shear() * 100.0)
         + "/"
         + var0.spread()
         + "/"
         + var0.site().key();
      return CACHE.computeIfAbsent(
         var13,
         var7x -> new Thermal(Thermal.buoyancy(Math.pow(BIN, var7)), 9.80665 * (1.0 - 288.15 / Math.max(var11 * 50.0, 289.15)), Math.pow(BIN, var9), var0)
      );
   }

   public void add(
      double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17, double var19, double var21
   ) {
      if (!this.closed && !this.gone) {
         this.lastFed = var7;
         Thermal var23 = thermal(this.air, var9, var11, var13);
         double var24 = var17 * var19 / SmokeGrid.dustK(this.dustR, this.dustG, this.dustB);
         double var26 = this.life(var23, var15, var24);
         if (!(var26 <= 0.0)) {
            this.puffs.add(new Puffs.Puff(var1, var3, var5, var7, var21, var23, var15, var24, var26));
         }
      }
   }

   private double life(Thermal var1, double var2, double var4) {
      double var6 = 10000.0 * var2 + SmokeGrid.dustK(this.dustR, this.dustG, this.dustB) * var4;
      if (tau(var1, var6, 0.0) < 0.02) {
         return 0.0;
      } else {
         double var8 = 0.0;
         double var10 = 3600.0;
         if (tau(var1, var6, var10) >= 0.02) {
            return var10;
         } else {
            for (int var12 = 0; var12 < 30; var12++) {
               double var13 = 0.5 * (var8 + var10);
               if (tau(var1, var6, var13) >= 0.02) {
                  var8 = var13;
               } else {
                  var10 = var13;
               }
            }

            return var8;
         }
      }
   }

   private static double tau(Thermal var0, double var1, double var3) {
      return var1 / ((Math.PI * 2) * var0.sigmaH(var3) * var0.sigmaV(var3));
   }

   public void close() {
      this.closed = true;
   }

   public void end() {
      this.gone = true;
      this.puffs.clear();
   }

   public int size() {
      return this.puffs.size();
   }

   @Override
   public boolean emit(double var1, SmokeGrid.Sink var3) {
      if (this.gone) {
         return false;
      } else {
         if (!Double.isNaN(this.lastFed) && var1 - this.lastFed > 1.0) {
            this.closed = true;
         }

         this.puffs.removeIf(var2 -> var1 - var2.born >= var2.life || !Double.isNaN(var2.until) && var1 >= var2.until);

         for (Puffs.Puff var5 : this.puffs) {
            double var6 = Math.max(0.0, var1 - var5.born);
            Thermal var8 = var5.thermal;
            double var9 = var5.life < 3600.0 ? 1.0 : Math.min(1.0, (var5.life - var6) / (0.1 * var5.life));
            var3.blob(
               var5.x + var8.driftX(var6),
               var5.y + var8.height(var6),
               var5.z + var8.driftZ(var6),
               var8.sigmaH(var6),
               var8.sigmaV(var6),
               var5.soot * var9,
               var5.dust * var9,
               0.0,
               this.dustR,
               this.dustG,
               this.dustB,
               var8.kelvin(var6),
               var8.rise(var6)
            );
         }

         return !this.puffs.isEmpty() || !this.closed;
      }
   }

   @Override
   public boolean ended() {
      return this.gone || this.closed && this.puffs.isEmpty();
   }

   @Override
   public long seed() {
      return this.seed;
   }

   @Override
   public double puffGrowth(double var1) {
      if (this.puffs.isEmpty()) {
         return 2.0;
      } else {
         Puffs.Puff var3 = this.puffs.get(this.puffs.size() - 1);
         Thermal var4 = var3.thermal;
         return var4.sigmaH(Math.max(0.0, var1 - var3.born)) / Math.max(var4.sigmaH(0.0), 1.0E-6);
      }
   }

   private record Puff(double x, double y, double z, double born, double until, Thermal thermal, double soot, double dust, double life) {
   }
}
