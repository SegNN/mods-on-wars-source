package com.fullfud.fullfud.mixin.compat;

import com.fullfud.fullfud.core.QmpManpadCompat;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"minecrafttransportsimulator.entities.instances.PartGun"},
   remap = false
)
public abstract class MtsPartGunMixin {
   @Inject(
      method = {"handleControl"},
      at = {@At("TAIL")},
      require = 1
   )
   private void fullfud$lockShahed(IWrapperEntity controller, CallbackInfo ci) {
      QmpManpadCompat.updateLauncherLock((PartGun)(Object)this, controller);
   }
}
