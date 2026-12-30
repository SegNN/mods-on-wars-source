package com.flpv.mixin;

import com.flpv.economy.FLPVShadedWar;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.common.entity.Fp5FlamingoEntity"},
   remap = false
)
public abstract class ShadedWarMissileMixin {
   @Shadow(
      remap = false
   )
   protected abstract int getDetonationHits();

   @Shadow(
      remap = false
   )
   public abstract int getDamageHits();

   @Inject(
      method = {"m_6469_", "hurt"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private void flpv$tankCannotDetonate(DamageSource var1, float var2, CallbackInfoReturnable<Boolean> var3) {
      if (FLPVShadedWar.tankFire(var1) && this.getDamageHits() >= this.getDetonationHits() - 1) {
         var3.setReturnValue(false);
      }
   }
}
