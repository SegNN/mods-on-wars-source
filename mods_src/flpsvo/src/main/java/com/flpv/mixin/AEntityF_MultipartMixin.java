package com.flpv.mixin;

import com.flpv.FLPV;
import com.flpv.server.perf.GoneVehicles;
import java.util.ArrayList;
import java.util.List;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {AEntityF_Multipart.class},
   remap = false
)
public abstract class AEntityF_MultipartMixin {
   @Unique
   private static final boolean flpv$FORGET = !"false".equals(System.getProperty("flpv.mtsForget"));
   @Shadow
   public List<APart> parts;

   @Inject(method = {"addPartFromStack"}, at = {@At("HEAD")}, cancellable = true, require = 1, remap = false)
   private void field$guard(minecrafttransportsimulator.mcinterface.IWrapperItemStack stack,
           minecrafttransportsimulator.mcinterface.IWrapperPlayer player, int slot, boolean bypass, boolean align,
           org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<APart> ci) {
      if (player != null && ru.front.field.MtsFleet.slotLocked((AEntityF_Multipart<?>)(Object)this, slot, player)) ci.setReturnValue(null);
   }

   @Inject(
      method = {"remove"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRemoveSafe(CallbackInfo var1) {
      var1.cancel();

      try {
         AEntityF_Multipart<?> var2 = (AEntityF_Multipart<?>)(Object)this;
         if (!var2.isValid) {
            return;
         }

         var2.isValid = false;
         if (flpv$FORGET) {
            try {
               var2.world.removeEntity(var2);
            } catch (Throwable var10) {
               FLPV.LOGGER.warn("[FLPV] an entity of MTS stays in the lists of its world", var10);
            }

            if (var2 instanceof EntityVehicleF_Physics && !var2.world.isClient()) {
               GoneVehicles.gone(var2.uniqueUUID);
            }
         }

         if (var2.rider != null) {
            try {
               var2.removeRider();
            } catch (Throwable var9) {
            }
         }

         if (flpv$FORGET && var2.radio != null) {
            try {
               var2.radio.remove();
            } catch (Throwable var8) {
            }
         }

         if (this.parts != null && !this.parts.isEmpty()) {
            for (APart var5 : new ArrayList<>(this.parts)) {
               if (var5 != null && var5.isValid) {
                  try {
                     var5.remove();
                  } catch (Throwable var7) {
                  }
               }
            }
         }
      } catch (Throwable var11) {
      }
   }
}
