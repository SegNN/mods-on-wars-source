package com.flpv.mixin;

import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVKpzVehicles;
import java.util.UUID;
import minecrafttransportsimulator.entities.instances.PartSeat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PartSeat.class},
   remap = false
)
public abstract class PartSeatCuffMixin {
   @Inject(
      method = {"removeRider"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$cuffedStays(CallbackInfo var1) {
      try {
         PartSeat var2 = (PartSeat)(Object)this;
         if (var2.world == null || var2.world.isClient() || var2.rider == null || !var2.isValid || var2.outOfHealth) {
            return;
         }

         if (var2.vehicleOn != null && (!var2.vehicleOn.isValid || var2.vehicleOn.outOfHealth)) {
            return;
         }

         if (FLPVKpzVehicles.allowing()) {
            return;
         }

         MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
         UUID var4 = var2.rider.getID();
         if (var3 == null || var4 == null) {
            return;
         }

         ServerPlayer var5 = var3.getPlayerList().getPlayer(var4);
         if (var5 != null && var5.isAlive() && var5.isPassenger() && !var5.hasDisconnected() && FLPVKpz.isCuffed(var5.getUUID())) {
            var1.cancel();
         }
      } catch (Throwable var6) {
      }
   }
}
