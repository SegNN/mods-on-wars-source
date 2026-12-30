package com.flpv.mixin;

import com.flpv.client.view.ScopeLens;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.scope.ScopeLensRenderer"},
   remap = false
)
public abstract class TaczLensMixin {
   @Inject(
      method = {"capture"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$plain(
      float var0, float var1, float var2, int var3, @Coerce Object var4, Consumer<?> var5, Consumer<?> var6, CallbackInfoReturnable<Boolean> var7
   ) {
      if (ScopeLens.plain(var4)) {
         var7.setReturnValue(false);
      }
   }
}
