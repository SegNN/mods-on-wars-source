package com.flpv.mixin;

import com.flpv.client.hangar.FLPVHangarClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"dev.lazurite.lattice.impl.client.LatticeClient"},
   remap = false
)
public abstract class LatticeHangarCameraMixin {
   @Redirect(
      method = {"resetViewPointToPlayer"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;m_109818_()V",
         remap = false
      ),
      require = 0,
      remap = false
   )
   private static void flpv$noFullReload(LevelRenderer var0) {
   }

   @Inject(
      method = {"onClientTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private static void flpv$notInTheHangar(ClientTickEvent var0, CallbackInfo var1) {
      if (FLPVHangarClient.active()) {
         var1.cancel();
      }
   }
}
