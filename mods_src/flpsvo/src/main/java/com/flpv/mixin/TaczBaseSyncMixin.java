package com.flpv.mixin;

import com.flpv.diag.DiagShots;
import com.tacz.guns.network.message.ClientMessageSyncBaseTimestamp;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   value = {ClientMessageSyncBaseTimestamp.class},
   remap = false
)
public class TaczBaseSyncMixin {
   @Inject(
      method = {"handle"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$count(ClientMessageSyncBaseTimestamp var0, Supplier<?> var1, CallbackInfo var2) {
      DiagShots.sync();
   }
}
