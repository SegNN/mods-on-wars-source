package com.flpv.mixin;

import java.lang.reflect.Field;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer"},
   remap = false
)
public abstract class EmbeddiumWorldRendererMixin {
   private static Field flpv$renderSectionManagerField;

   @Inject(
      method = {"scheduleRebuildForChunk(IIIZ)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("Embeddium/Sodium compatibility guard for late chunk rebuild packets during world unload.")
   private void flpv$skipLateChunkRebuildAfterRendererUnload(int var1, int var2, int var3, boolean var4, CallbackInfo var5) {
      if (flpv$isRenderSectionManagerUnloaded(this)) {
         var5.cancel();
      }
   }

   private static boolean flpv$isRenderSectionManagerUnloaded(Object var0) {
      try {
         Field var1 = flpv$renderSectionManagerField;
         if (var1 == null) {
            var1 = var0.getClass().getDeclaredField("renderSectionManager");
            var1.setAccessible(true);
            flpv$renderSectionManagerField = var1;
         }

         return var1.get(var0) == null;
      } catch (ReflectiveOperationException var2) {
         return false;
      }
   }
}
