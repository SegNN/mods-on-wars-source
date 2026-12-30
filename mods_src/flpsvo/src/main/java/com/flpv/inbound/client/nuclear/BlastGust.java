package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.Fragments;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.FrontProfile;
import java.util.function.DoubleSupplier;
import net.minecraft.world.phys.Vec3;

public final class BlastGust implements Fragments.Wind {
   private final Detonation d;
   private final FrontProfile front;
   private final double slant;
   final double arrival;
   final double phase;
   final double u0;
   final double ax;
   final double az;
   private final DoubleSupplier clock;
   private double peakTicks = Double.NaN;
   private double peakPath;

   private BlastGust(Detonation var1, Vec3 var2, DoubleSupplier var3) {
      this.d = var1;
      this.front = var1.front();
      this.slant = var2.distanceTo(var1.burst());
      double var4 = var2.x - var1.burst().x;
      double var6 = var2.z - var1.burst().z;
      double var8 = Math.sqrt(var4 * var4 + var6 * var6);
      this.ax = var8 < 0.001 ? 1.0 : var4 / var8;
      this.az = var8 < 0.001 ? 0.0 : var6 / var8;
      this.arrival = var1.arrivalTicks(this.slant);
      this.phase = Math.max(var1.positivePhaseTicks(this.slant), 0.001);
      this.u0 = var1.blastWind(var2) / 20.0;
      this.clock = var3;
   }

   static BlastGust at(ClientNuclear.Active var0, Vec3 var1) {
      int var2 = var0.d.id();
      return of(var0.d, var1, () -> ClientNuclear.ticksOf(var2));
   }

   public static BlastGust of(Detonation var0, Vec3 var1, DoubleSupplier var2) {
      return new BlastGust(var0, var1, var2);
   }

   double x(double var1) {
      return Math.max(0.0, var1 - this.arrival) / this.phase;
   }

   double speed(double var1) {
      double var3 = this.x(var1);
      if (var3 <= 0.0) {
         return 0.0;
      } else {
         double var5 = this.u0 * (1.0 - var3) * Math.exp(-var3);
         return Math.min(var5, this.front.radiusAt(var1 + 0.5) - this.front.radiusAt(var1 - 0.5));
      }
   }

   double path(double var1) {
      double var3 = this.x(var1);
      return var3 <= 0.0 ? 0.0 : Math.min(this.u0 * this.phase * var3 * Math.exp(-var3), Math.max(0.0, this.front.radiusAt(var1) - this.slant));
   }

   double travel(double var1) {
      if (Double.isNaN(this.peakTicks)) {
         this.peak();
      }

      return var1 <= this.peakTicks ? this.path(var1) : 2.0 * this.peakPath - this.path(var1);
   }

   private void peak() {
      double var1 = this.arrival;
      double var3 = this.arrival + 3.0 * this.phase;

      for (int var5 = 0; var5 < 60; var5++) {
         double var6 = var1 + (var3 - var1) / 3.0;
         double var8 = var3 - (var3 - var1) / 3.0;
         if (this.path(var6) < this.path(var8)) {
            var1 = var6;
         } else {
            var3 = var8;
         }
      }

      this.peakTicks = 0.5 * (var1 + var3);
      this.peakPath = this.path(this.peakTicks);
   }

   @Override
   public void at(double var1, double var3, double var5, double[] var7) {
      double var8 = this.clock.getAsDouble();
      double var10 = Double.isNaN(var8) ? 0.0 : this.speed(var8);
      double var12 = var1 - this.d.burst().x;
      double var14 = var3 - this.d.burst().y;
      double var16 = var5 - this.d.burst().z;
      double var18 = var10 == 0.0 ? 0.0 : this.front.radiusAt(var8);
      if (var12 * var12 + var14 * var14 + var16 * var16 > var18 * var18) {
         var10 = 0.0;
      }

      var7[0] = this.ax * var10;
      var7[1] = var10;
      var7[2] = this.az * var10;
   }
}
