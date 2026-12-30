package com.flpv.mixin;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"dev.isxander.yacl3.gui.image.YACLImageReloadListener"},
   remap = false
)
public abstract class YaclPicturesMixin {
   @Inject(
      method = {"prepare"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$later(CallbackInfoReturnable<CompletableFuture<List<?>>> var1) {
      var1.setReturnValue(CompletableFuture.completedFuture(List.of()));
   }
}
