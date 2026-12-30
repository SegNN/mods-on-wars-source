package com.flpv.mixin;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ItemEntity.class})
public class ItemEntityMixin {
   @Inject(
      method = {"hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void protectFromExplosions(DamageSource var1, float var2, CallbackInfoReturnable<Boolean> var3) {
      this.flpv$protectFromExplosions(var1, var3);
   }

   @Inject(
      method = {"m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("SRG method name is required in production when no refmap is loaded.")
   private void protectFromExplosionsSrg(DamageSource var1, float var2, CallbackInfoReturnable<Boolean> var3) {
      this.flpv$protectFromExplosions(var1, var3);
   }

   private void flpv$protectFromExplosions(DamageSource var1, CallbackInfoReturnable<Boolean> var2) {
      if (var1 != null && var1.is(DamageTypeTags.IS_EXPLOSION)) {
         var2.setReturnValue(false);
      }
   }
}
