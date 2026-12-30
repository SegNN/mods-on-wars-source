package com.flpv.vehicledmg.model;

import java.util.EnumMap;
import java.util.Map;

public final class AmmoSpec {
   public double penetrationMm = 1.0;
   public double hullEffectiveness = 1.0;
   public double minHullFraction = 0.0;
   public double blockedFactor = 1.0;
   public double tireEffect = 1.0;
   public double mountEffect = 0.1;
   public double doorEffect = 1.0;
   public double weaponEffect = 0.5;
   public double engineEffect = 1.0;
   public double contactBlastRadius = 0.0;

   public AmmoSpec() {
   }

   public AmmoSpec(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17, double var19) {
      this.penetrationMm = var1;
      this.hullEffectiveness = var3;
      this.minHullFraction = var5;
      this.blockedFactor = var7;
      this.tireEffect = var9;
      this.mountEffect = var11;
      this.doorEffect = var13;
      this.weaponEffect = var15;
      this.engineEffect = var17;
      this.contactBlastRadius = var19;
   }

   public AmmoSpec copy() {
      return new AmmoSpec(
         this.penetrationMm,
         this.hullEffectiveness,
         this.minHullFraction,
         this.blockedFactor,
         this.tireEffect,
         this.mountEffect,
         this.doorEffect,
         this.weaponEffect,
         this.engineEffect,
         this.contactBlastRadius
      );
   }

   public static Map<AmmoClass, AmmoSpec> defaults() {
      EnumMap var0 = new EnumMap<>(AmmoClass.class);
      var0.put(AmmoClass.SMALL_ARMS, new AmmoSpec(0.8, 1.0, 0.0, 1.0, 1.0, 0.04, 0.9, 0.4, 0.8, 0.0));
      var0.put(AmmoClass.RIFLE, new AmmoSpec(6.0, 1.0, 0.0, 1.0, 1.0, 0.1, 1.0, 0.5, 1.0, 0.0));
      var0.put(AmmoClass.HEAVY_MG, new AmmoSpec(24.0, 1.0, 0.0, 1.0, 1.6, 0.4, 1.3, 1.0, 1.4, 0.0));
      var0.put(AmmoClass.AUTOCANNON, new AmmoSpec(45.0, 1.1, 0.02, 1.0, 2.0, 1.0, 1.6, 1.6, 1.8, 0.0));
      var0.put(AmmoClass.CANNON_AP, new AmmoSpec(500.0, 1.2, 0.3, 1.0, 3.0, 2.5, 2.5, 3.0, 2.5, 0.0));
      var0.put(AmmoClass.CANNON_HE, new AmmoSpec(90.0, 1.0, 0.2, 1.0, 3.0, 3.0, 3.0, 3.0, 2.0, 4.0));
      var0.put(AmmoClass.ATGM_HEAT, new AmmoSpec(750.0, 1.2, 0.55, 0.5, 3.0, 4.0, 3.5, 4.0, 3.0, 3.0));
      var0.put(AmmoClass.ROCKET_HEAT, new AmmoSpec(330.0, 1.1, 0.4, 0.5, 3.0, 3.5, 3.0, 3.5, 2.5, 3.0));
      var0.put(AmmoClass.GRENADE, new AmmoSpec(0.0, 1.0, 0.0, 1.0, 2.5, 2.0, 2.0, 2.0, 1.0, 0.0));
      var0.put(AmmoClass.SHRAPNEL, new AmmoSpec(3.0, 0.6, 0.0, 1.0, 1.5, 0.1, 0.8, 0.4, 0.5, 0.0));
      var0.put(AmmoClass.BLAST, new AmmoSpec(0.0, 1.0, 0.0, 1.0, 2.5, 2.0, 2.0, 2.0, 1.0, 0.0));
      var0.put(AmmoClass.COLLISION, new AmmoSpec(0.0, 1.0, 0.0, 1.0, 1.0, 0.5, 1.0, 1.0, 1.0, 0.0));
      var0.put(AmmoClass.FIRE, new AmmoSpec(0.0, 1.0, 0.0, 1.0, 0.3, 0.0, 0.3, 0.2, 0.6, 0.0));
      var0.put(AmmoClass.MELEE, new AmmoSpec(0.5, 0.5, 0.0, 1.0, 0.5, 0.02, 0.5, 0.2, 0.3, 0.0));
      var0.put(AmmoClass.UNKNOWN, new AmmoSpec(6.0, 1.0, 0.0, 1.0, 1.0, 0.1, 1.0, 0.5, 1.0, 0.0));
      return var0;
   }
}
