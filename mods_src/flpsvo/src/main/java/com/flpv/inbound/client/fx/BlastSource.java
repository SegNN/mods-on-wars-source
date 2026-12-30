package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.model.FuelPool;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.warhead.BunkerCover;
import com.flpv.inbound.warhead.BuriedBlast;
import org.jetbrains.annotations.Nullable;

public record BlastSource(@Nullable WeaponType weapon, double chargeKg, double fuelKg, boolean surface, boolean underground) {
   public FuelPool.Fuel fuel() {
      return !(this.fuelKg <= 0.0) && this.weapon != null ? this.weapon.spec().fuel() : FuelPool.Fuel.NONE;
   }

   public BlastSource.Explosive explosive() {
      return this.weapon == null ? BlastSource.Explosive.TNT : ClientWeaponSpec.of(this.weapon).explosive();
   }

   public static BlastSource of(S2C.Blast var0) {
      if (var0.chargeOverrideKg() > 0) {
         return new BlastSource((WeaponType)null, var0.chargeOverrideKg(), 0.0, true, false);
      } else {
         return var0.kind() == 2 ? buried(var0.pos().y, var0.surfaceY()) : of(var0.weaponType(), false);
      }
   }

   public static BlastSource of(WeaponType var0, boolean var1) {
      WeaponSpec var2 = var0.spec();
      return new BlastSource(var0, var2.charge(), var2.fuelAtImpact(), true, var1);
   }

   public static BlastSource buried(double var0, float var2) {
      BuriedBlast var3 = law(var0, var2);
      return new BlastSource(WeaponType.BUNKER, var3.airCharge(hole()), 0.0, true, !var3.breaches());
   }

   public static BuriedBlast law(double var0, float var2) {
      return new BuriedBlast(WeaponType.BUNKER.spec().warheadTnt(), BunkerCover.depth((int)var2, var0));
   }

   public static double hole() {
      double var0 = WeaponType.BUNKER.spec().striker().article().diameter();
      return Math.PI * var0 * var0 / 4.0;
   }

   public static BlastSource air(double var0) {
      return new BlastSource((WeaponType)null, var0, 0.0, false, false);
   }

   public static enum Explosive {
      TNT(7, 5, 3, 6),
      RDX(3, 6, 6, 6);

      final int c;
      final int h;
      final int n;
      final int o;

      private Explosive(int var3, int var4, int var5, int var6) {
         this.c = var3;
         this.h = var4;
         this.n = var5;
         this.o = var6;
      }

      double molarMass() {
         return 12.011 * this.c + 1.008 * this.h + 14.007 * this.n + 15.999 * this.o;
      }

      public double oxygenBalance() {
         return -1600.0 * (2 * this.c + this.h / 2.0 - this.o) / this.molarMass() / 100.0;
      }

      public double freeCarbon() {
         double var1 = this.o;
         double var3;
         if (this.oxygenBalance() < -0.4) {
            var1 -= Math.min(var1, this.h / 2.0);
            var3 = this.c - Math.min((double)this.c, var1);
         } else {
            var3 = this.c - Math.min((double)this.c, var1);
         }

         return var3 * 12.011 / this.molarMass();
      }
   }
}
