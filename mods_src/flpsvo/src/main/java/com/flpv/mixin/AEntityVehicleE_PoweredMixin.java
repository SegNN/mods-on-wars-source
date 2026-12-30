package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleDamageSettings;
import com.flpv.vehicledmg.VehicleLifecycle;
import java.util.ArrayList;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.instances.AEntityVehicleE_Powered;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import minecrafttransportsimulator.systems.ConfigSystem;
import minecrafttransportsimulator.systems.LanguageSystem;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {AEntityVehicleE_Powered.class},
   remap = false
)
public abstract class AEntityVehicleE_PoweredMixin {
   private static final int FLPV_DEAD_VEHICLE_DESPAWN_TICKS = 2400;

   @Inject(
      method = {"destroy"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onDestroy(BoundingBox var1, CallbackInfo var2) {
      AEntityVehicleE_Powered var3 = (AEntityVehicleE_Powered)(Object)this;
      if (var3 instanceof EntityVehicleF_Physics var4
         && !var3.world.isClient()
         && VehicleDamageSettings.enabled()
         && VehicleDamageSettings.get().tuning.crashLeavesWreck) {
         try {
            VehicleLifecycle.destroy(var4, null, "столкновение");
            var2.cancel();
            return;
         } catch (Throwable var16) {
         }
      }

      IWrapperEntity var17 = var3.getController();
      Damage var5 = new Damage(10000.0, null, var3, null, LanguageSystem.DEATH_CRASH_NULL).ignoreArmor().ignoreCooldown();
      LanguageEntry var6 = var17 != null ? LanguageSystem.DEATH_CRASH_PLAYER : LanguageSystem.DEATH_CRASH_NULL;
      Damage var7 = new Damage(10000.0, null, var3, var17, var6).ignoreArmor().ignoreCooldown();
      if (var3.rider != null) {
         IWrapperEntity var8 = var3.rider;

         try {
            var3.removeRider();
         } catch (Throwable var15) {
         }

         if (var8 != null) {
            try {
               var8.setVelocity(new Point3D((Math.random() - 0.5) * 1.5, 0.5 + Math.random() * 0.8, (Math.random() - 0.5) * 1.5));
               if (var8.equals(var17)) {
                  var8.attack(var5);
               } else {
                  var8.attack(var7);
               }
            } catch (Throwable var14) {
            }
         }
      }

      if (var3.allParts != null) {
         for (APart var9 : new ArrayList<>(var3.allParts)) {
            if (var9 != null && var9.rider != null) {
               IWrapperEntity var10 = var9.rider;

               try {
                  var9.removeRider();
               } catch (Throwable var13) {
               }

               if (var10 != null) {
                  try {
                     var10.setVelocity(new Point3D((Math.random() - 0.5) * 1.5, 0.5 + Math.random() * 0.8, (Math.random() - 0.5) * 1.5));
                     if (var10.equals(var17)) {
                        var10.attack(var5);
                     } else {
                        var10.attack(var7);
                     }
                  } catch (Throwable var12) {
                  }
               }
            }
         }
      }
   }

   @Inject(
      method = {"update"},
      at = {@At("TAIL")}
   )
   private void onUpdateTail(CallbackInfo var1) {
      AEntityVehicleE_Powered var2 = (AEntityVehicleE_Powered)(Object)this;
      if (var2.outOfHealth && !var2.world.isClient()) {
         if (!VehicleDamageSettings.enabled()) {
            if ((Double)ConfigSystem.settings.general.vehicleDeathDespawnTime.value <= 0.0) {
               var2.ticksOutOfHealth = Math.max(1, var2.ticksOutOfHealth + 1);
            }

            if (var2.ticksOutOfHealth > 2400) {
               var2.remove();
            }
         }
      }
   }
}
