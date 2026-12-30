package com.flpv.inbound.client.sound;

import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.Spectrum;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public final class Clatter {
   public static final int GLASS = 0;
   public static final int DEBRIS = 1;
   public static final int KINDS = 2;
   static final int QUADRANTS = 4;
   static final int HOLD = 10;
   static final double MAX_TICKS = 1200.0;
   private final Spectrum[] spectra;
   private final List<Clatter.Event> pending = new ArrayList<>();
   private final Clatter.Bin[] bins = new Clatter.Bin[8];
   private final double[] scratch = new double[Propagation.BANDS];
   static final double G = 9.81;
   static final double FALL_MIN = 0.5;

   public static double seconds(double var0) {
      return Math.sqrt(2.0 * Math.max(0.5, var0) / 9.81);
   }

   public static double watts(double var0, double var2, double var4) {
      double var6 = Math.max(0.5, var4);
      return 1.0E-4 * var0 * (var2 * var2 / 2.0 + 9.81 * var6) / seconds(var6);
   }

   public Clatter(Spectrum[] var1) {
      if (var1.length != 2) {
         throw new IllegalArgumentException("each kind needs a spectrum");
      } else {
         this.spectra = var1;

         for (int var2 = 0; var2 < this.bins.length; var2++) {
            this.bins[var2] = new Clatter.Bin();
         }
      }
   }

   public void add(Clatter.Event var1) {
      if (var1.lw > Double.NEGATIVE_INFINITY) {
         this.pending.add(var1);
      }
   }

   public int pending() {
      return this.pending.size();
   }

   public void clear() {
      this.pending.clear();

      for (Clatter.Bin var4 : this.bins) {
         var4.clear();
         var4.since = Double.NaN;
      }
   }

   public void tick(double var1, double var3, double var5, double var7, Propagation.Weather var9, List<Clatter.Play> var10) {
      Iterator var11 = this.pending.iterator();

      while (var11.hasNext()) {
         Clatter.Event var12 = (Clatter.Event)var11.next();
         if (var1 - var12.startTick > 1200.0) {
            var11.remove();
         } else {
            double var13 = var12.x - var3;
            double var15 = var12.y - var5;
            double var17 = var12.z - var7;
            double var19 = Math.sqrt(var13 * var13 + var15 * var15 + var17 * var17);
            if (!(var1 < var12.startTick + 20.0 * var19 / 343.0)) {
               var11.remove();
               Clatter.Bin var21 = this.bins[var12.kind * 4 + quadrant(var13, var17)];
               Propagation.level(var12.lw, this.spectra[var12.kind], Propagation.Path.over(var19, Math.max(0.0, var12.y - var5 + 1.7), var9), this.scratch);
               double var22 = Double.isNaN(var21.since) ? 0.05 : 0.5;
               double var24 = Math.min(1.0, var12.seconds / var22);
               double var26 = 0.0;

               for (int var28 = 0; var28 < this.scratch.length; var28++) {
                  double var29 = Math.pow(10.0, this.scratch[var28] / 10.0) * var24;
                  var21.bands[var28] = var21.bands[var28] + var29;
                  var26 += var29;
               }

               double var38 = Math.max(var19, 1.0E-6);
               var21.weight += var26;
               var21.dx += var26 * var13 / var38;
               var21.dy += var26 * var15 / var38;
               var21.dz += var26 * var17 / var38;
               var21.dist += var26 * var19;
               var21.events++;
            }
         }
      }

      for (int var31 = 0; var31 < this.bins.length; var31++) {
         Clatter.Bin var32 = this.bins[var31];
         boolean var14 = Double.isNaN(var32.since);
         if ((!var14 || !var32.empty()) && (var14 || !(var1 - var32.since < 10.0))) {
            if (var32.empty()) {
               var32.since = Double.NaN;
            } else {
               double var33 = 0.0;

               for (int var34 = 0; var34 < var32.bands.length; var34++) {
                  var33 += var32.bands[var34];
                  this.scratch[var34] = 10.0 * Math.log10(Math.max(var32.bands[var34], 1.0E-30));
               }

               double var35 = Propagation.margin(this.scratch, var9);
               if (var35 > 0.0) {
                  double var36 = Math.sqrt(var32.dx * var32.dx + var32.dy * var32.dy + var32.dz * var32.dz);
                  double var37 = var32.dist / var32.weight;
                  double var23 = var36 > 1.0E-9 ? var32.dx / var36 : 1.0;
                  double var25 = var36 > 1.0E-9 ? var32.dy / var36 : 0.0;
                  double var27 = var36 > 1.0E-9 ? var32.dz / var36 : 0.0;
                  var10.add(
                     new Clatter.Play(
                        var31 / 4, var3 + var23 * var37, var5 + var25 * var37, var7 + var27 * var37, 10.0 * Math.log10(var33), var35, var32.events
                     )
                  );
               }

               var32.clear();
               var32.since = var1;
            }
         }
      }
   }

   static int quadrant(double var0, double var2) {
      double var4 = Math.atan2(var2, var0) + (Math.PI / 4);
      int var6 = (int)Math.floor(var4 / (Math.PI / 2));
      return Math.floorMod(var6, 4);
   }

   public static float volume(Clatter.Play var0, double var1, double var3) {
      return Loudness.volume(Loudness.gain(var0.level, var0.margin, var3), var1);
   }

   private static final class Bin {
      final double[] bands = new double[Propagation.BANDS];
      double weight;
      double dx;
      double dy;
      double dz;
      double dist;
      int events;
      double since = Double.NaN;

      boolean empty() {
         return this.events == 0;
      }

      void clear() {
         Arrays.fill(this.bands, 0.0);
         this.weight = this.dx = this.dy = this.dz = this.dist = 0.0;
         this.events = 0;
      }
   }

   public record Event(double x, double y, double z, double startTick, double lw, double seconds, int kind) {
   }

   public record Play(int kind, double x, double y, double z, double level, double margin, int events) {
   }
}
