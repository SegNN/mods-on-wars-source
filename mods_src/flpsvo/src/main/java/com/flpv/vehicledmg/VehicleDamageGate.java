package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.server.combat.FLPVVehicleTeamFire;
import java.util.UUID;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.APart;

public final class VehicleDamageGate {
   private static boolean warned;

   private VehicleDamageGate() {
   }

   public static boolean attack(Object var0, Damage var1, boolean var2) {
      try {
         if (!(var0 instanceof AEntityE_Interactable var3)) {
            return false;
         } else if (var3.world == null || var3.world.isClient()) {
            return false;
         } else if (VehicleTeamGuard.refuses(var0, var1)) {
            return true;
         } else if (VehicleDamageGuard.active() || !VehicleDamageSettings.enabled()) {
            return false;
         } else {
            return var2 && var0 instanceof APart ? false : VehicleDamageService.legacyAttack((AEntityE_Interactable<?>)var0, var1);
         }
      } catch (Throwable var4) {
         warnOnce(var4);
         return false;
      }
   }

   public static boolean groupDamage(Object var0, BoundingBox var1, double var2) {
      try {
         if (var0 instanceof AEntityE_Interactable && ((AEntityE_Interactable)var0).world != null && !((AEntityE_Interactable)var0).world.isClient()) {
            UUID var4 = FLPVVehicleTeamFire.blastShooter();
            if (var4 != null && var2 > 0.0 && VehicleTeamGuard.refuses(var0, var4)) {
               return true;
            } else {
               return !VehicleDamageGuard.active() && VehicleDamageSettings.enabled()
                  ? VehicleDamageService.legacyGroupDamage((AEntityE_Interactable<?>)var0, var1, var2)
                  : false;
            }
         } else {
            return false;
         }
      } catch (Throwable var5) {
         warnOnce(var5);
         return false;
      }
   }

   private static void warnOnce(Throwable var0) {
      if (!warned) {
         warned = true;
         FLPV.LOGGER.warn("[VehicleDamage] the damage gate failed and fell back to the original behaviour (further errors are not logged)", var0);
      }
   }
}
