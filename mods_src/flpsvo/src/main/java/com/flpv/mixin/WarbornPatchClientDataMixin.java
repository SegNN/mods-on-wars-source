package com.flpv.mixin;

import com.flpv.client.patch.FLPVPatchManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.warborn.client.patch.PatchClientData"},
   remap = false
)
public class WarbornPatchClientDataMixin {
   private static final ResourceLocation FALLBACK_PATCH = new ResourceLocation("flpv", "textures/gui/patches/custom_patch_blank.png");

   @Inject(
      method = {"hasTexture"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void flpv$hasTexture(String var0, CallbackInfoReturnable<Boolean> var1) {
      if (var0 != null && !var0.isBlank()) {
         var1.setReturnValue(true);
      }
   }

   @Inject(
      method = {"getTexture"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void flpv$getTexture(String var0, CallbackInfoReturnable<ResourceLocation> var1) {
      if (var0 != null && !var0.isBlank()) {
         var1.setReturnValue(FLPVPatchManager.armorTexture(var0));
      } else {
         var1.setReturnValue(FALLBACK_PATCH);
      }
   }
}
