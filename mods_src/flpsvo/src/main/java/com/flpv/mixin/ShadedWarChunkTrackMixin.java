package com.flpv.mixin;

import com.flpv.compat.FLPVDroneViewFix;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.core.RemoteControlFailsafe"},
   remap = false
)
public abstract class ShadedWarChunkTrackMixin {
   @Inject(
      method = {"forceChunkTracking"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private static void flpv$throttleChunkTracking(ServerPlayer var0, CallbackInfo var1) {
      if (var0 != null && FLPVDroneViewFix.follows(var0)) {
         CompoundTag var2 = var0.getPersistentData();
         if (var2.contains("fullfud_shahed_remote", 10) || var2.contains("fullfud_fpv_remote", 10)) {
            var1.cancel();
         }
      }
   }
}
