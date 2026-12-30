package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.DustModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.phys.Vec3;

final class BlastDust implements SmokeGrid.Source {
   static final double FINES = DustModel.Surface.REFERENCE.debris() / 200.0;
   static final double RISE = 0.05;
   static final double SPREAD = 0.07;
   static final double R0 = 0.5;
   static final int MAX_STREAKS = 256;
   private final ClientNuclear.Active a;
   private final List<BlastDust.Streak> streaks = new ArrayList<>();
   private final float dustR;
   private final float dustG;
   private final float dustB;
   private final double dustK;
   private final double[] parcel = new double[4];
   private int drawn;
   private double tauMax;
   private double massDrawn;
   private boolean gone;

   @Override
   public boolean volume() {
      return true;
   }

   BlastDust(ClientNuclear.Active var1) {
      this.a = var1;
      this.dustR = SmokeGrid.dustAlbedo((float)NukePall.DUST[0]);
      this.dustG = SmokeGrid.dustAlbedo((float)NukePall.DUST[1]);
      this.dustB = SmokeGrid.dustAlbedo((float)NukePall.DUST[2]);
      this.dustK = SmokeGrid.dustK(this.dustR, this.dustG, this.dustB);
   }

   void add(Vec3 var1, double var2, double var4, Vec3 var6) {
      if (!this.gone && !(var2 <= 0.0)) {
         if (this.streaks.size() >= 256) {
            int var7 = -1;
            double var8 = var1.distanceToSqr(var6);

            for (int var10 = 0; var10 < this.streaks.size(); var10++) {
               BlastDust.Streak var11 = this.streaks.get(var10);
               double var12 = var6.distanceToSqr(var11.x, var11.y, var11.z);
               if (var12 > var8) {
                  var8 = var12;
                  var7 = var10;
               }
            }

            if (var7 < 0) {
               return;
            }

            this.streaks.remove(var7);
         }

         Detonation var14 = this.a.d;
         this.streaks
            .add(
               new BlastDust.Streak(
                  var1.x,
                  var1.y,
                  var1.z,
                  BlastGust.at(this.a, var1),
                  var2,
                  Math.max(0.5, var4),
                  var14.metres(Math.hypot(var1.x - var14.burst().x, var1.z - var14.burst().z))
               )
            );
      }
   }

   void end() {
      this.gone = true;
      this.streaks.clear();
   }

   static void parcel(BlastGust var0, double var1, double var3, double[] var5) {
      double var6 = Math.max(var1, var0.arrival);
      double var8 = var0.path(var3) - var0.path(Math.min(var6, var3));
      double var10 = var0.travel(var3) - var0.travel(Math.min(var6, var3));
      var5[0] = var0.ax * var8;
      var5[1] = 0.05 * var10;
      var5[2] = var0.az * var8;
      var5[3] = 0.07 * var10;
   }

   static double apart(double var0, double var2) {
      double var4 = var2 / Math.sqrt(12.0);
      return var0 * var0 / (var0 * var0 + var4 * var4);
   }

   static double layerTop(Detonation var0, double var1, double var3) {
      return var0.blocks(DustModel.waveTop(var1, var0.hobMetres(), var0.yieldKt(), Math.max(0.0, var3) / (20.0 * var0.scale())));
   }

   @Override
   public boolean emit(double var1, SmokeGrid.Sink var3) {
      if (this.gone) {
         return false;
      } else {
         Detonation var4 = this.a.d;
         double var5 = this.a.ticks(0.0F) + (var1 - SmokeGrid.seconds(0.0F)) * 20.0;
         this.drawn = 0;
         this.tauMax = this.massDrawn = 0.0;
         this.streaks
            .removeIf(
               var5x -> {
                  BlastGust var6 = var5x.gust;
                  double var7 = var6.x(var5);
                  if (var7 <= 0.0) {
                     return false;
                  } else {
                     double var9 = BlastWall.carriedShare(Math.min(var7, 1.0));
                     double var11 = Math.min(var5, var6.arrival + var6.phase);
                     parcel(var6, var6.arrival, var5, this.parcel);
                     double var13 = this.parcel[0];
                     double var15 = this.parcel[1];
                     double var17 = this.parcel[2];
                     double var19 = this.parcel[3];
                     parcel(var6, var11, var5, this.parcel);
                     double var21 = this.parcel[0];
                     double var23 = this.parcel[1];
                     double var25 = this.parcel[2];
                     double var27 = this.parcel[3];
                     var5x.layer(var4, var5);
                     double var29 = var5x.r0 + 0.5 * (var19 + var27);
                     double var31 = var5x.mass * var9 * var5x.aloft * apart(var29, var5x.top);
                     double var33 = 0.5 * Math.sqrt((var13 - var21) * (var13 - var21) + (var17 - var25) * (var17 - var25) + (var15 - var23) * (var15 - var23));
                     double var35 = DustModel.K_MIX * var31 / ((Math.PI * 2) * var29 * (var29 + 2.0 * var33 / Math.sqrt(Math.PI * 2)));
                     if (var7 >= 1.0 && var35 < 0.02) {
                        return true;
                     } else {
                        this.drawn++;
                        this.tauMax = Math.max(this.tauMax, var35);
                        this.massDrawn += var31;
                        var3.segment(
                           var5x.x + 0.5 * (var13 + var21),
                           var5x.y + 0.5 * (var15 + var23),
                           var5x.z + 0.5 * (var17 + var25),
                           0.5 * (var13 - var21),
                           0.5 * (var15 - var23),
                           0.5 * (var17 - var25),
                           var29,
                           var29,
                           0.0,
                           var31 * DustModel.K_MIX / this.dustK,
                           0.0,
                           this.dustR,
                           this.dustG,
                           this.dustB,
                           288.15,
                           0.0
                        );
                        return false;
                     }
                  }
               }
            );
         return !this.streaks.isEmpty();
      }
   }

   String describe() {
      return String.format(Locale.ROOT, "[%d live, %d drawn, tau max %.2f, %.1f kg]", this.streaks.size(), this.drawn, this.tauMax, this.massDrawn);
   }

   @Override
   public boolean ended() {
      return this.gone || this.streaks.isEmpty();
   }

   @Override
   public long seed() {
      return this.a.d.seed() ^ 53335L;
   }

   @Override
   public double puffGrowth(double var1) {
      if (this.streaks.isEmpty()) {
         return 2.0;
      } else {
         BlastDust.Streak var3 = this.streaks.get(this.streaks.size() - 1);
         double var4 = this.a.ticks(0.0F) + (var1 - SmokeGrid.seconds(0.0F)) * 20.0;
         parcel(var3.gust, var3.gust.arrival, var4, this.parcel);
         return Math.max(1.0, (var3.r0 + this.parcel[3]) / var3.r0);
      }
   }

   private static final class Streak {
      final double x;
      final double y;
      final double z;
      final double mass;
      final double r0;
      final double groundM;
      final BlastGust gust;
      double top;
      double aloft;
      long tick = Long.MIN_VALUE;

      Streak(double var1, double var3, double var5, BlastGust var7, double var8, double var10, double var12) {
         this.x = var1;
         this.y = var3;
         this.z = var5;
         this.gust = var7;
         this.mass = var8;
         this.r0 = var10;
         this.groundM = var12;
      }

      void layer(Detonation var1, double var2) {
         long var4 = (long)Math.floor(var2);
         if (var4 != this.tick) {
            this.tick = var4;
            double var6 = var4 - this.gust.arrival;
            this.top = BlastDust.layerTop(var1, this.groundM, var6);
            this.aloft = DustModel.extinctionAloft(Math.max(0.0, var6) / (20.0 * var1.scale()) / Math.max(1.0, var1.metres(this.top)));
         }
      }
   }
}
