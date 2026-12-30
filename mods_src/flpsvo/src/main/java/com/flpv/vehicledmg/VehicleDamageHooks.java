package com.flpv.vehicledmg;

import com.flpv.FLPV;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;

public final class VehicleDamageHooks {
   public static volatile ToDoubleFunction<EntityVehicleF_Physics> clientPower;
   private static boolean warned;

   private VehicleDamageHooks() {
   }

   public static void limitEngine(PartEngine var0) {
      try {
         if (var0.vehicleOn == null || var0.definition == null || ((JSONPart)var0.definition).engine == null) {
            return;
         }

         double var1;
         if (var0.world.isClient()) {
            ToDoubleFunction var3 = clientPower;
            if (var3 == null) {
               return;
            }

            var1 = var3.applyAsDouble(var0.vehicleOn);
         } else {
            if (!VehicleDamageSettings.enabled()) {
               return;
            }

            var1 = VehicleState.of(var0.vehicleOn).cachedPower;
         }

         if (var1 >= 0.995) {
            return;
         }

         double var6 = ((JSONPart)var0.definition).engine.maxRPM * Math.max(0.12, var1);
         if (var0.rpm > var6) {
            var0.rpm = var6;
         }
      } catch (Throwable var5) {
         warnOnce(var5);
      }
   }

   public static boolean gunJammed(PartGun var0) {
      try {
         return var0.vehicleOn != null && !var0.world.isClient() && VehicleDamageSettings.enabled()
            ? VehicleState.of(var0.vehicleOn).weaponDisabled(VehicleState.slotKey(var0))
            : false;
      } catch (Throwable var2) {
         warnOnce(var2);
         return false;
      }
   }

   public static double checkBulletReport(AWrapperWorld var0, UUID var1, double var2, AEntityE_Interactable<?> var4) {
      try {
         if (VehicleDamageSettings.enabled() && var0 != null && !var0.isClient()) {
            PartGun var5 = var0.getBulletGun(var1);
            if (var5 == null) {
               return -1.0;
            } else if (var5.lastLoadedBullet != null
               && var5.lastLoadedBullet.definition != null
               && ((JSONBullet)var5.lastLoadedBullet.definition).bullet != null) {
               double var6 = Math.max(1.0, (double)((JSONBullet)var5.lastLoadedBullet.definition).bullet.damage)
                  * VehicleDamageSettings.get().tuning.ivBulletMaxMultiplier;
               if (var2 > var6) {
                  FLPV.LOGGER
                     .warn(
                        "[VehicleDamage] a client reported {} damage from a bullet that deals {}: reduced to {}",
                        new Object[]{var2, ((JSONBullet)var5.lastLoadedBullet.definition).bullet.damage, var6}
                     );
                  return var6;
               } else {
                  return var2;
               }
            } else {
               return var2;
            }
         } else {
            return var2;
         }
      } catch (Throwable var8) {
         warnOnce(var8);
         return var2;
      }
   }

   private static void warnOnce(Throwable var0) {
      if (!warned) {
         warned = true;
         FLPV.LOGGER.warn("[VehicleDamage] a hook failed and was skipped (further errors are not logged)", var0);
      }
   }
}
