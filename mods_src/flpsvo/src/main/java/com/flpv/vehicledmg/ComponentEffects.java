package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.vehicledmg.model.AttachmentModel;
import com.flpv.vehicledmg.model.AttachmentSpec;
import com.flpv.vehicledmg.model.ClassProfile;
import com.flpv.vehicledmg.model.HitOutcome;
import com.flpv.vehicledmg.model.TireModel;
import java.util.Locale;
import minecrafttransportsimulator.baseclasses.ComputedVariable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup;
import minecrafttransportsimulator.jsondefs.JSONPart;

public final class ComponentEffects {
   private ComponentEffects() {
   }

   public static void apply(
      EntityVehicleF_Physics var0, VehicleState var1, ClassProfile var2, ZoneResolver.Resolved var3, HitOutcome.ComponentHit var4, HitReport var5
   ) {
      if (var3 != null) {
         try {
            switch (var4.zone) {
               case WHEEL:
                  wheel(var0, var1, var2, var3.part, var4.tireDamage, var4.mountDamage, var5);
                  break;
               case DOOR:
                  door(var1, var2, var3, var4.damage, var5);
                  break;
               case WEAPON:
                  weapon(var1, var2, var3.part, var4.damage, var5);
                  break;
               case ENGINE:
                  engine(var2, var3.part, var4.damage, var5);
            }
         } catch (Throwable var7) {
            FLPV.LOGGER.warn("[VehicleDamage] component effect {} failed", var4.zone, var7);
         }
      }
   }

   public static void wheel(EntityVehicleF_Physics var0, VehicleState var1, ClassProfile var2, APart var3, double var4, double var6, HitReport var8) {
      if (var3 instanceof PartGroundDevice) {
         PartGroundDevice var9 = ZoneResolver.realDevice((PartGroundDevice)var3);
         String var10 = VehicleState.slotKey(var9);
         TireModel.Result var11 = TireModel.apply(var2.tire, var1.tire(var10), var4);
         var1.setTire(var10, var11.accumulated);
         if (var11.becameFlat) {
            try (VehicleDamageGuard.Scope var12 = VehicleDamageGuard.enter()) {
               var9.setFlatState(true);
            }

            line(var8, "шина колеса #" + var10 + " пробита (спущена)");
         } else if (var4 > 0.0) {
            line(var8, String.format(Locale.ROOT, "шина #%s: %.0f/%.0f", var10, var11.accumulated, var2.tire.health));
         }

         AttachmentModel.Result var17 = AttachmentModel.apply(var2.wheelMount, var1.mount(var10), var6);
         var1.setMount(var10, var17.accumulated);
         if (var6 > 0.0) {
            line(
               var8,
               String.format(
                  Locale.ROOT,
                  "крепление колеса #%s: %.1f/%.0f (%s)",
                  var10,
                  var17.accumulated,
                  var2.wheelMount.health * var2.wheelMount.detachFraction,
                  var17.event
               )
            );
         }

         if (var17.detached()) {
            if (!ru.front.field.MtsFleet.detach(var9)) detach(var9);
            line(var8, "колесо #" + var10 + " ОТОРВАНО");
         }
      }
   }

   public static void door(VehicleState var0, ClassProfile var1, ZoneResolver.Resolved var2, double var3, HitReport var5) {
      JSONCollisionGroup var6 = var2.box != null ? var2.box.groupDef : null;
      if (var6 != null && var6.health > 0 && var2.groupIdx > 0) {
         ComputedVariable var7 = var2.owner.getOrCreateVariable("collision_" + var2.groupIdx + "_damage");
         AttachmentSpec var8 = var1.door.copy();
         var8.health = var6.health;
         AttachmentModel.Result var9 = AttachmentModel.apply(var8, var7.currentValue, var3);
         if (var9.applied > 0.0) {
            try (VehicleDamageGuard.Scope var10 = VehicleDamageGuard.enter()) {
               var2.owner.damageCollisionBox(var2.box, var9.applied);
            }
         }

         line(
            var5,
            String.format(
               Locale.ROOT,
               "дверь/люк g%d: +%.1f (%s), накоплено %.0f/%d",
               var2.groupIdx,
               var9.applied,
               var9.event,
               var7.currentValue + var9.applied,
               var6.health
            )
         );
      }
   }

   public static void weapon(VehicleState var0, ClassProfile var1, APart var2, double var3, HitReport var5) {
      if (var2 != null) {
         String var6 = VehicleState.slotKey(var2);
         AttachmentModel.Result var7 = AttachmentModel.apply(var1.weapon, var0.weapon(var6), var3);
         var0.setWeapon(var6, var7.accumulated);
         line(
            var5,
            String.format(
               Locale.ROOT, "крепление вооружения #%s: %.1f/%.0f (%s)", var6, var7.accumulated, var1.weapon.health * var1.weapon.detachFraction, var7.event
            )
         );
         if (var7.event == AttachmentModel.Event.FUNCTION_LOST && var2 instanceof PartGun) {
            var0.setWeaponDisabled(var6, true);
            disableGun((PartGun)var2);
            line(var5, "оружие #" + var6 + " вышло из строя (заклинило)");
         }

         if (var7.detached()) {
            detach(var2);
            line(var5, "установка вооружения #" + var6 + " ОТОРВАНА");
         }
      }
   }

   public static void engine(ClassProfile var0, APart var1, double var2, HitReport var4) {
      if (var1 instanceof PartEngine && !(var2 <= 0.0)) {
         PartEngine var5 = (PartEngine)var1;
         double var6 = ((JSONPart)var5.definition).general.health;
         if (!(var6 <= 0.0)) {
            double var8 = var5.damageVar.currentValue;
            double var10 = Math.min(var2, var6 - var8);
            if (var10 > 0.0) {
               var5.damageVar.adjustBy(var10, true);
               var8 += var10;
            }

            double var12 = 1.0 - var8 / var6;
            line(
               var4, String.format(Locale.ROOT, "двигатель: -%.1f, осталось %.0f%% (мощность %.0f%%)", var10, var12 * 100.0, var0.engine.power(var12) * 100.0)
            );
            if (var12 <= var0.engine.stallBelow && var8 < var6) {
               var5.damageVar.setTo(var6, true);
               line(var4, "двигатель разрушен: запуск невозможен");
            }
         }
      }
   }

   public static void disableGun(PartGun var0) {
      try {
         var0.clearBullets();
      } catch (Throwable var2) {
      }
   }

   public static void detach(APart var0) {
      try (VehicleDamageGuard.Scope var1 = VehicleDamageGuard.enter()) {
         var0.destroy(var0.boundingBox);
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("[VehicleDamage] cannot detach part {}", var0, var6);
      }
   }

   public static double powerFactor(EntityVehicleF_Physics var0, PartEngine var1) {
      double fieldPower=ru.front.field.MtsFleet.powerFactor(var0);
      if (fieldPower<=0) return 0.0;
      try {
         ClassProfile var2 = VehicleProfiles.profile(var0);
         double var3 = ((JSONPart)var1.definition).general.health;
         double var5 = var3 > 0.0 ? 1.0 - var1.damageVar.currentValue / var3 : 1.0;
         double var7 = VehicleLifecycle.healthLeft(var0);
         return fieldPower * var2.engine.power(var5) * var2.stage.stagePower(var2.stage.stage(var7, VehicleState.of(var0).isDestroyed()));
      } catch (Throwable var9) {
         return fieldPower;
      }
   }

   private static void line(HitReport var0, String var1) {
      if (var0 != null) {
         var0.lines.add(var1);
      }
   }
}
