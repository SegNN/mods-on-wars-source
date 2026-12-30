package com.flpv.mixin;

import com.flpv.data.StructureCollisionWorld;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class StructureNotFlyingMixin {
   @Inject(
      method = {"m_9793_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void flpv$onStructure(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      if (var2.getReturnValueZ()
         && !StructureCollisionWorld.movementShapes(var1.level(), var1.getBoundingBox().inflate(0.0625).expandTowards(0.0, -0.55, 0.0)).isEmpty()) {
         var2.setReturnValue(false);
      }
   }
}
