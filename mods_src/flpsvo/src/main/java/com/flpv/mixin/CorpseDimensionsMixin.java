package com.flpv.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public class CorpseDimensionsMixin {
   @Inject(
      method = {"getDimensions", "m_6972_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void onGetDimensions(Pose var1, CallbackInfoReturnable<EntityDimensions> var2) {
      if (this.getClass().getName().equals("com.playercorpses.entity.CorpseEntity")) {
         var2.setReturnValue(EntityDimensions.scalable(1.2F, 0.333F));
      }
   }
}
