package com.flpv.mixin;

import com.flpv.housing.FLPVHousing;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.tactical.server.ServerKickHandler"},
   remap = false
)
public class LocknarDoorKickMixin {
   @Inject(
      method = {"tryKickDoor"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$housingDoors(ServerPlayer var0, BlockPos var1, CallbackInfo var2) {
      if (FLPVHousing.doorKickRefused(var0, var1)) {
         var2.cancel();
      }
   }
}
