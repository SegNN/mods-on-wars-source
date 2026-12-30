package com.flpv.mixin;

import com.flpv.kpz.FLPVKpz;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"ivf.forge.vehicle.HumveeEntity", "ivf.forge.vehicle.Bmp2Entity"},
   remap = false
)
public abstract class IvfCuffedSeatMixin {
   @Inject(
      method = {"seatRefusal(Lnet/minecraft/world/entity/player/Player;I)Ljava/lang/String;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$cuffedStays(Player var1, int var2, CallbackInfoReturnable<String> var3) {
      try {
         if (var1 != null && !var1.level().isClientSide && FLPVKpz.isCuffed(var1.getUUID())) {
            var3.setReturnValue("В наручниках пересаживаться нельзя.");
         }
      } catch (Throwable var5) {
      }
   }
}
