package com.flpv.mixin;

import com.flpv.FLPV;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVKpzVehicles;
import java.lang.reflect.Method;
import java.util.UUID;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {AEntityB_Existing.class},
   remap = false
)
public abstract class AEntityB_ExistingMixin {
   @Inject(
      method = {"setRider"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onSetRider(IWrapperEntity var1, boolean var2, CallbackInfoReturnable<Boolean> var3) {
      if (var1 != null) {
         boolean var4 = ((AEntityB_Existing)(Object)this).world.isClient();
         boolean var5 = false;
         if (var4) {
            try {
               Class var6 = Class.forName("com.flpv.client.FLPVClientData");
               Method var7 = var6.getMethod("isKnocked", UUID.class);
               var5 = (Boolean)var7.invoke(null, var1.getID());
            } catch (Exception var11) {
            }
         } else {
            try {
               Class var12 = Class.forName("com.flpv.server.FLPVServerEvents");
               Method var14 = var12.getMethod("isPlayerKnocked", UUID.class);
               var5 = (Boolean)var14.invoke(null, var1.getID());
            } catch (Exception var10) {
            }
         }

         if (var5) {
            try {
               String var13 = var4 ? "com.flpv.client.FLPVClientData" : "com.flpv.server.FLPVServerEvents";
               if ((Boolean)Class.forName(var13).getMethod("isOperatorId", UUID.class).invoke(null, var1.getID())) {
                  var5 = false;
               }
            } catch (Exception var9) {
            }
         }

         if (var5) {
            FLPV.LOGGER.info("[FLPV] {} cannot board a vehicle: he is knocked down ({})", var1.getID(), var4 ? "client" : "server");
            var3.setReturnValue(false);
         }

         if (!var4 && !var5) {
            try {
               if (FLPVKpz.isCuffed(var1.getID()) && !FLPVKpzVehicles.allowing()) {
                  var3.setReturnValue(false);
               }
            } catch (Throwable var8) {
            }
         }
      }
   }
}
