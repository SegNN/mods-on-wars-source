package com.flpv.inbound.client.sound;

import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectrum;
import java.util.Arrays;

public final class FireRoar {
   public static final int QUADRANTS = 4;
   static final int RINGS_PER_OCTAVE = 4;
   static final int RINGS = 65;
   static final double NEAR = 1.0;
   private final double[] power = new double[260];
   private final double[] dist = new double[260];
   private final double[] height = new double[260];
   private final double[] bands = new double[Propagation.BANDS];
   private final double[] ring = new double[Propagation.BANDS];
   private final double[] level = new double[4];
   private final double[] margin = new double[4];
   private final double[] distance = new double[4];

   public void clear() {
      Arrays.fill(this.power, 0.0);
      Arrays.fill(this.dist, 0.0);
      Arrays.fill(this.height, 0.0);
   }

   public void add(double var1, double var3, double var5, double var7) {
      if (var7 > 0.0) {
         double var9 = Math.max(1.0, Math.sqrt(var1 * var1 + var3 * var3 + var5 * var5));
         double var11 = 1.0E-6 * var7 / (var9 * var9);
         int var13 = Math.min(64, (int)Math.floor(4.0 * Math.log(var9) / Math.log(2.0)));
         double var14 = Math.atan2(var5, var1);
         double var16 = Math.PI / 2;
         double var18 = (var14 < 0.0 ? var14 + (Math.PI * 2) : var14) / var16;
         int var20 = (int)Math.floor(var18) % 4;
         int var21 = (var20 + 1) % 4;
         double var22 = var18 - Math.floor(var18);
         double var24 = Math.cos(var22 * Math.PI / 2.0);
         double var26 = Math.sin(var22 * Math.PI / 2.0);
         this.put(var20 * 65 + var13, var11 * var24 * var24, var9, var3);
         this.put(var21 * 65 + var13, var11 * var26 * var26, var9, var3);
      }
   }

   private void put(int var1, double var2, double var4, double var6) {
      this.power[var1] = this.power[var1] + var2;
      this.dist[var1] = this.dist[var1] + var2 * var4;
      this.height[var1] = this.height[var1] + var2 * var6;
   }

   public void finish(Spectrum var1, Propagation.Weather var2) {
      for (int var3 = 0; var3 < 4; var3++) {
         Arrays.fill(this.bands, 0.0);
         double var4 = 0.0;
         double var6 = 0.0;

         for (int var8 = 0; var8 < 65; var8++) {
            int var9 = var3 * 65 + var8;
            if (!(this.power[var9] <= 0.0)) {
               double var10 = this.dist[var9] / this.power[var9];
               double var12 = Math.max(0.0, this.height[var9] / this.power[var9] + 1.7);
               double var14 = Sources.lw(this.power[var9] * var10 * var10);
               Propagation.level(var14, var1, Propagation.Path.over(var10, var12, var2), this.ring);

               for (int var16 = 0; var16 < this.bands.length; var16++) {
                  this.bands[var16] = this.bands[var16] + Math.pow(10.0, this.ring[var16] / 10.0);
               }

               var4 += this.power[var9];
               var6 += this.dist[var9];
            }
         }

         if (var4 <= 0.0) {
            this.level[var3] = Double.NEGATIVE_INFINITY;
            this.margin[var3] = Double.NEGATIVE_INFINITY;
            this.distance[var3] = 0.0;
         } else {
            double var17 = 0.0;

            for (int var18 = 0; var18 < this.bands.length; var18++) {
               var17 += this.bands[var18];
               this.ring[var18] = 10.0 * Math.log10(Math.max(this.bands[var18], 1.0E-30));
            }

            this.level[var3] = 10.0 * Math.log10(Math.max(var17, 1.0E-30));
            this.margin[var3] = Propagation.margin(this.ring, var2);
            this.distance[var3] = var6 / var4;
         }
      }
   }

   public double level(int var1) {
      return this.level[var1];
   }

   public double margin(int var1) {
      return this.margin[var1];
   }

   public double distance(int var1) {
      return this.distance[var1];
   }

   public float volume(int var1, double var2, double var4) {
      return Loudness.volume(Loudness.gain(this.level[var1], this.margin[var1], var4), var2);
   }
}
