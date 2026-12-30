package com.flpv.mixin;

import com.flpv.look.LookScale;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Player.class})
public abstract class PlayerLookSizeMixin {
   @Inject(
      method = {"getDimensions", "m_6972_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void flpv$lookSize(Pose var1, CallbackInfoReturnable<EntityDimensions> var2) {
      EntityDimensions var3 = (EntityDimensions)var2.getReturnValue();
      EntityDimensions var4 = LookScale.dimensions((Player)(Object)this, var1, var3);
      if (var4 != var3) {
         var2.setReturnValue(var4);
      }
   }

   @Inject(
      method = {"getStandingEyeHeight", "m_6431_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void flpv$lookEyes(Pose var1, EntityDimensions var2, CallbackInfoReturnable<Float> var3) {
      float var4 = LookScale.of((Player)(Object)this);
      if (var4 != 1.0F) {
         var3.setReturnValue((Float)var3.getReturnValue() * var4);
      }
   }
}
