package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.AmmoClass;
import com.flpv.vehicledmg.model.AmmoSpec;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONBullet.Bullet;

public final class AmmoInfo {
   public final AmmoClass ammoClass;
   public final AmmoSpec spec;
   public final double baseDamage;
   public final double penetrationMm;
   public final String label;
   public final double blastRadius;
   public final double blastDamage;
   public final boolean explosive;

   public AmmoInfo(AmmoClass var1, AmmoSpec var2, double var3, double var5, String var7, boolean var8, double var9, double var11) {
      this.ammoClass = var1;
      this.spec = var2;
      this.baseDamage = var3;
      this.penetrationMm = var5;
      this.label = var7;
      this.explosive = var8;
      this.blastRadius = var9;
      this.blastDamage = var11;
   }

   public static AmmoInfo of(AmmoClass var0, double var1, String var3) {
      AmmoSpec var4 = VehicleDamageSettings.get().ammo(var0);
      return new AmmoInfo(var0, var4, var1, var4.penetrationMm, var3, false, 0.0, 0.0);
   }

   public static AmmoClass classOfBullet(Bullet var0) {
      if (var0 == null) {
         return AmmoClass.UNKNOWN;
      } else if (var0.isHeat) {
         return var0.guidanceType != null ? AmmoClass.ATGM_HEAT : AmmoClass.ROCKET_HEAT;
      } else if (var0.blastStrength > 0.0F) {
         return var0.diameter >= 40.0F ? AmmoClass.CANNON_HE : AmmoClass.GRENADE;
      } else {
         float var1 = var0.diameter;
         if (var1 >= 60.0F) {
            return AmmoClass.CANNON_AP;
         } else if (var1 >= 20.0F) {
            return AmmoClass.AUTOCANNON;
         } else if (var1 >= 10.5) {
            return AmmoClass.HEAVY_MG;
         } else {
            return var1 >= 5.0F ? AmmoClass.RIFLE : AmmoClass.SMALL_ARMS;
         }
      }
   }

   public static AmmoInfo ofIvGun(PartGun var0, double var1) {
      try {
         if (var0 != null
            && var0.lastLoadedBullet != null
            && var0.lastLoadedBullet.definition != null
            && ((JSONBullet)var0.lastLoadedBullet.definition).bullet != null) {
            Bullet var3 = ((JSONBullet)var0.lastLoadedBullet.definition).bullet;
            AmmoClass var4 = classOfBullet(var3);
            AmmoSpec var5 = VehicleDamageSettings.get().ammo(var4);
            String var6 = ((JSONBullet)var0.lastLoadedBullet.definition).systemName != null
               ? ((JSONBullet)var0.lastLoadedBullet.definition).systemName
               : var4.name();
            return new AmmoInfo(
               var4,
               var5,
               var1,
               var3.armorPenetration > 0.0F ? var3.armorPenetration : var5.penetrationMm,
               var6,
               var3.blastStrength > 0.0F,
               var3.blastStrength,
               0.0
            );
         }
      } catch (Throwable var7) {
      }

      return null;
   }

   public static AmmoInfo ofLegacy(Damage var0) {
      AmmoClass var1;
      if (var0.isExplosion) {
         var1 = AmmoClass.BLAST;
      } else if (var0.isFire) {
         var1 = AmmoClass.FIRE;
      } else if (var0.damgeSource == null && var0.entityResponsible == null) {
         var1 = AmmoClass.COLLISION;
      } else {
         var1 = AmmoClass.UNKNOWN;
      }

      return of(var1, var0.amount, var1.name().toLowerCase());
   }
}
